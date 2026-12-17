package app.service;

import app.config.PaymentSettings;
import app.integration.RazorpayGateway;
import app.model.RefundJob;
import app.repository.RefundRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;

@Component
public class RefundWorker {

  private final RefundRepository repository;
  private final RazorpayGateway gateway;
  private final PaymentSettings settings;
  private final TransactionTemplate tx;
  private final Notifications notices;

  public RefundWorker(
    RefundRepository repository,
    RazorpayGateway gateway,
    PaymentSettings settings,
    TransactionTemplate tx,
    Notifications notices
  ) {
    this.repository = repository;
    this.gateway = gateway;
    this.settings = settings;
    this.tx = tx;
    this.notices = notices;
  }

  // The rejection commits before any gateway call. A crash retries the same refund key.
  @Scheduled(
    fixedDelayString = "${payments.refund-delay-ms:5000}",
    initialDelayString = "${payments.refund-delay-ms:5000}"
  )
  public void poll() {
    if (!settings.enabled()) return;
    tx.executeWithoutResult(transaction -> {
      var jobs = repository.lockNext();
      if (!jobs.isEmpty()) process(jobs.getFirst());
    });
  }

  private void process(RefundJob job) {
    JsonNode data;
    try {
      data = gateway.refund(job.payment(), job.amount(), job.refund());
    } catch (RestClientException e) {
      if (job.attempts() >= 4) review(job);
      else repository.retryLater(job.id());
      return;
    }
    if (
      data == null ||
      !job.payment().equals(data.path("payment_id").asText()) ||
      !data.path("id").asText().matches("rfnd_[A-Za-z0-9]+") ||
      (job.refund() != null &&
        !job.refund().equals(data.path("id").asText())) ||
      !"INR".equals(data.path("currency").asText()) ||
      !data.path("amount").isIntegralNumber() ||
      data.path("amount").asLong() != job.amount()
    ) {
      review(job);
      return;
    }
    String reference = data.get("id").asText();
    repository.saveReference(reference, job.id());
    switch (data.path("status").asText()) {
      case "pending" -> repository.scheduleCheck(job.id());
      case "processed" -> {
        repository.complete(job.id());
        notices.send(
          job.patient(),
          "Full test refund processed for appointment #" + job.id()
        );
      }
      default -> review(job);
    }
  }

  private void review(RefundJob job) {
    repository.flagReview(job.id());
    repository.queueReview(job.payment(), job.id());
    notices.send(
      job.patient(),
      "Refund requires review for appointment #" +
        job.id() +
        ". Contact support."
    );
  }
}
