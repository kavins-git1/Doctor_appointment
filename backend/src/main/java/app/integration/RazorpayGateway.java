package app.integration;

import static app.util.Validation.check;

import app.config.PaymentSettings;
import app.exception.Problem;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayGateway {

  private final RestClient client;
  private final PaymentSettings settings;

  @org.springframework.beans.factory.annotation.Autowired
  public RazorpayGateway(PaymentSettings settings) {
    this(settings, httpBuilder());
  }

  private static RestClient.Builder httpBuilder() {
    var http = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(4))
      .build();
    var factory = new JdkClientHttpRequestFactory(http);
    factory.setReadTimeout(Duration.ofSeconds(8));
    return RestClient.builder().requestFactory(factory);
  }

  RazorpayGateway(PaymentSettings settings, RestClient.Builder builder) {
    this.settings = settings;
    client = builder
      .baseUrl("https://api.razorpay.com/v1")
      .defaultHeaders(h -> {
        if (settings.enabled()) h.setBasicAuth(
          settings.keyId,
          settings.keySecret()
        );
      })
      .build();
  }

  public String create(long amount) {
    settings.requireEnabled();
    try {
      var data = client
        .post()
        .uri("/orders")
        .body(
          Map.of(
            "amount",
            amount,
            "currency",
            "INR",
            "receipt",
            UUID.randomUUID().toString()
          )
        )
        .retrieve()
        .body(JsonNode.class);
      check(
        data != null &&
          data.path("id").asText().matches("order_[a-zA-Z0-9]+") &&
          data.path("amount").asLong() == amount &&
          "INR".equals(data.path("currency").asText()) &&
          "created".equals(data.path("status").asText()),
        "Invalid Razorpay order response."
      );
      return data.get("id").asText();
    } catch (RestClientException e) {
      throw new Problem(
        "Could not create the test order. Retry from My appointments before the hold expires."
      );
    }
  }

  public JsonNode refund(String payment, long amount, String refundId) {
    settings.requireEnabled();
    check(payment.matches("pay_[A-Za-z0-9]+"), "Invalid payment reference.");
    if (refundId != null) {
      check(refundId.matches("rfnd_[A-Za-z0-9]+"), "Invalid refund reference.");
      return client
        .get()
        .uri("/refunds/{id}", refundId)
        .retrieve()
        .body(JsonNode.class);
    }
    return client
      .post()
      .uri("/payments/{id}/refund", payment)
      .header(
        "X-Refund-Idempotency",
        UUID.nameUUIDFromBytes(
          ("reject-" + payment).getBytes(
            java.nio.charset.StandardCharsets.UTF_8
          )
        ).toString()
      )
      .body(Map.of("amount", amount, "speed", "normal"))
      .retrieve()
      .body(JsonNode.class);
  }

  public JsonNode fetch(String id) {
    settings.requireEnabled();
    check(id.matches("pay_[A-Za-z0-9]+"), "Invalid payment reference.");
    try {
      return client
        .get()
        .uri("/payments/{id}", id)
        .retrieve()
        .body(JsonNode.class);
    } catch (RestClientException e) {
      throw new org.springframework.web.server.ResponseStatusException(
        org.springframework.http.HttpStatus.BAD_GATEWAY,
        "Payment verification unavailable"
      );
    }
  }
}
