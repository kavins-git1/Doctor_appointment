package app.config;

import static app.util.Validation.check;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentSettings {

  public final String keyId;
  private final String keySecret, webhookSecret;

  public String keySecret() {
    return keySecret;
  }

  public String webhookSecret() {
    return webhookSecret;
  }

  public final int minutes;

  public PaymentSettings(
    @Value("${RAZORPAY_KEY_ID:}") String keyId,
    @Value("${RAZORPAY_KEY_SECRET:}") String keySecret,
    @Value("${RAZORPAY_WEBHOOK_SECRET:}") String webhookSecret,
    @Value("${PAYMENT_HOLD_MINUTES:10}") int minutes
  ) {
    this.keyId = keyId.trim();
    this.keySecret = keySecret.trim();
    this.webhookSecret = webhookSecret.trim();
    this.minutes = minutes;
  }

  public boolean enabled() {
    return (
      keyId.matches("rzp_test_[A-Za-z0-9]+") &&
      !keySecret.isBlank() &&
      !webhookSecret.isBlank() &&
      minutes > 0 &&
      minutes <= 60
    );
  }

  public void requireEnabled() {
    check(
      enabled(),
      "Razorpay Test Mode is unavailable. Check payment settings."
    );
  }
}
