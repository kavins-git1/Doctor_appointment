package app.payments;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PaymentController {

  private final PaymentService payments;

  public PaymentController(PaymentService payments) {
    this.payments = payments;
  }

  @PostMapping("/payments/{id}/order")
  public PaymentService.Order order(@PathVariable long id) {
    return payments.order(id);
  }

  @PostMapping("/payments/{id}/verify")
  public Map<String, String> verify(
    @PathVariable long id,
    @RequestBody Map<String, String> response
  ) {
    return Map.of("status", payments.verify(id, response));
  }

  @PostMapping("/public/razorpay/webhook")
  public void webhook(
    @RequestBody byte[] body,
    @RequestHeader("X-Razorpay-Signature") String signature,
    @RequestHeader("X-Razorpay-Event-Id") String eventId
  ) {
    payments.webhook(body, signature, eventId);
  }
}
