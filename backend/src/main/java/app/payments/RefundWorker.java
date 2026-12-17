package app.payments;

import app.shared.Notifications;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;

@Component
public class RefundWorker {
  private final JdbcTemplate db;
  private final RazorpayGateway gateway;
  private final PaymentSettings settings;
  private final TransactionTemplate tx;
  private final Notifications notices;

  public RefundWorker(JdbcTemplate db, RazorpayGateway gateway, PaymentSettings settings,
                      TransactionTemplate tx, Notifications notices) {
    this.db = db;
    this.gateway = gateway;
    this.settings = settings;
    this.tx = tx;
    this.notices = notices;
  }

  // The rejection commits before any gateway call. A crash retries the same refund key.
  @Scheduled(fixedDelayString = "${payments.refund-delay-ms:5000}", initialDelayString = "${payments.refund-delay-ms:5000}")
  public void poll() {
    if (!settings.enabled()) return;
    tx.executeWithoutResult(transaction -> {
      var jobs = db.query("""
        select id,patient,payment_id,amount_paise,refund_id,refund_attempts from appointments
        where refund_due<=now() and status='REJECTED' and payment_status='REFUND_PENDING'
        order by refund_due limit 1 for update skip locked
        """, (rs, i) -> new Job(rs.getLong(1),rs.getLong(2),rs.getString(3),
          rs.getLong(4),rs.getString(5),rs.getInt(6)));
      if (!jobs.isEmpty()) process(jobs.getFirst());
    });
  }

  private record Job(long id,long patient,String payment,long amount,String refund,int attempts) {}

  private void process(Job job) {
    JsonNode data;
    try {
      data = gateway.refund(job.payment, job.amount, job.refund);
    } catch (RestClientException e) {
      if (job.attempts >= 4) review(job);
      else db.update("update appointments set refund_attempts=refund_attempts+1,refund_due=now()+interval 1 minute where id=?",job.id);
      return;
    }
    if (data == null || !job.payment.equals(data.path("payment_id").asText())
        || !data.path("id").asText().matches("rfnd_[A-Za-z0-9]+")
        || (job.refund != null && !job.refund.equals(data.path("id").asText()))
        || !"INR".equals(data.path("currency").asText())
        || !data.path("amount").isIntegralNumber() || data.path("amount").asLong()!=job.amount) {
      review(job);
      return;
    }
    String reference = data.get("id").asText();
    db.update("update appointments set refund_id=?,refund_attempts=0 where id=?",reference,job.id);
    switch (data.path("status").asText()) {
      case "pending" -> db.update("update appointments set refund_due=now()+interval 1 minute where id=?",job.id);
      case "processed" -> {
        db.update("update appointments set payment_status='REFUNDED',paid=false,refund_due=null where id=?",job.id);
        notices.send(job.patient,"Full test refund processed for appointment #"+job.id);
      }
      default -> review(job);
    }
  }

  private void review(Job job) {
    db.update("update appointments set payment_status='REVIEW',refund_due=null where id=?",job.id);
    db.update("insert ignore into payment_reviews(payment_id,appointment_id,reason) values(?,?,'Check rejection refund in Razorpay before retrying')",job.payment,job.id);
    notices.send(job.patient,"Refund requires review for appointment #"+job.id+". Contact support.");
  }
}
