package app.payments;

import static app.shared.Validation.*;

import app.security.CurrentUser;
import app.shared.Notifications;
import app.shared.Problem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PaymentService {

  private final JdbcTemplate db;
  private final CurrentUser user;
  private final PaymentSettings settings;
  private final RazorpayGateway gateway;
  private final Notifications notifications;
  private final ObjectMapper json;

  public PaymentService(
    JdbcTemplate db,
    CurrentUser user,
    PaymentSettings settings,
    RazorpayGateway gateway,
    Notifications notifications,
    ObjectMapper json
  ) {
    this.db = db;
    this.user = user;
    this.settings = settings;
    this.gateway = gateway;
    this.notifications = notifications;
    this.json = json;
  }

  public record Order(
    String key,
    String orderId,
    long amount,
    String currency,
    LocalDateTime expiresAt
  ) {}

  private record Reservation(
    long id,
    long patient,
    long doctor,
    String status,
    String paymentStatus,
    LocalDateTime deadline,
    long amount,
    String orderId,
    String paymentId
  ) {
    boolean open() {
      return status.equals("PENDING") && deadline.isAfter(LocalDateTime.now());
    }
  }

  // All payment paths serialize on the same appointment row, including cancellation and expiry.
  private Reservation lock(long id) {
    return db.queryForObject(
      """
      select id,patient,doctor,status,payment_status,hold_until,amount_paise,order_id,payment_id
      from appointments where id=? and hold_until is not null and patient=checkout_patient
      and amount_paise=fee*100 for update
      """,
      (rs, n) ->
        new Reservation(
          id,
          rs.getLong("patient"),
          rs.getLong("doctor"),
          rs.getString("status"),
          rs.getString("payment_status"),
          rs.getObject("hold_until", LocalDateTime.class),
          rs.getLong("amount_paise"),
          rs.getString("order_id"),
          rs.getString("payment_id")
        ),
      id
    );
  }

  private Reservation owned(long id) {
    settings.requireEnabled();
    long patient = user.require("PATIENT");
    var r = lock(id);
    check(r.patient == patient, "Access denied");
    return r;
  }

  public Order order(long id) {
    var r = owned(id);
    check(r.open(), "This hold has expired or is no longer available.");
    check(
      Set.of("PENDING", "FAILED").contains(r.paymentStatus),
      "Payment already in progress. Refresh your appointments."
    );
    String order = r.orderId;
    if (order == null) {
      order = gateway.create(r.amount);
      check(r.open(), "Hold expired. Choose a new slot.");
      db.update("update appointments set order_id=? where id=?", order, id);
    }
    return new Order(settings.keyId, order, r.amount, "INR", r.deadline);
  }

  static boolean validSignature(byte[] bytes, String signature, String secret) {
    if (
      signature == null || !signature.matches("[a-fA-F0-9]{64}")
    ) return false;
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(
        new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")
      );
      return MessageDigest.isEqual(
        mac.doFinal(bytes),
        HexFormat.of().parseHex(signature)
      );
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  public String verify(long id, Map<String, String> input) {
    var r = owned(id);
    String payment = field(input, "razorpay_payment_id");
    check(
      r.orderId != null && r.orderId.equals(field(input, "razorpay_order_id")),
      "Order mismatch."
    );
    check(
      validSignature(
        (r.orderId + "|" + payment).getBytes(StandardCharsets.UTF_8),
        field(input, "razorpay_signature"),
        settings.keySecret
      ),
      "Invalid checkout signature."
    );
    if (payment.equals(r.paymentId)) return r.paymentStatus;
    return apply(r, payment, gateway.fetch(payment));
  }

  public void webhook(byte[] body, String signature, String eventId) {
    settings.requireEnabled();
    check(
      validSignature(body, signature, settings.webhookSecret),
      "Invalid webhook signature."
    );
    check(eventId.matches("[a-zA-Z0-9_-]{1,128}"), "Invalid event ID.");
    JsonNode event;
    try {
      event = json.readTree(body);
    } catch (IOException ex) {
      throw new Problem("Invalid webhook.");
    }
    check(event != null, "Empty webhook.");
    if (
      !Set.of(
        "payment.captured",
        "payment.failed",
        "payment.authorized",
        "order.paid"
      ).contains(event.path("event").asText())
    ) return;
    var entity = event.path("payload").path("payment").path("entity");
    String order = entity.path("order_id").asText("");
    if (order.isBlank()) return;
    var ids = db.queryForList(
      "select id from appointments where order_id=?",
      Long.class,
      order
    );
    if (ids.isEmpty()) return; // Shared Razorpay test account, unrelated order.
    if (
      db.update(
        "insert ignore into razorpay_events(event_id) values(?)",
        eventId
      ) == 0
    ) return;
    var r = lock(ids.getFirst());
    String payment = entity.path("id").asText("");
    check(payment.matches("pay_[a-zA-Z0-9]+"), "Invalid payment ID.");
    if (payment.equals(r.paymentId)) return;
    // Fetch current state even for a failed or out-of-order notification.
    apply(r, payment, gateway.fetch(payment));
  }

  private String apply(Reservation r, String id, JsonNode p) {
    check(
      p != null &&
        id.equals(p.path("id").asText()) &&
        r.orderId.equals(p.path("order_id").asText()) &&
        p.path("amount").isIntegralNumber() &&
        p.path("amount").asLong() == r.amount &&
        "INR".equals(p.path("currency").asText()),
      "Payment details do not match this appointment."
    );
    if (id.equals(r.paymentId)) return r.paymentStatus;
    String state = p.path("status").asText();
    if (!"captured".equals(state)) {
      if (!r.open() || r.paymentId != null) return r.paymentStatus;
      if ("authorized".equals(state)) return mark(r.id, "AUTHORIZED");
      if (
        "failed".equals(state) && !"AUTHORIZED".equals(r.paymentStatus)
      ) return mark(r.id, "FAILED");
      return r.paymentStatus;
    }
    check(
      p.path("captured").isBoolean() && p.path("captured").booleanValue(),
      "Capture not verified."
    );
    if (r.paymentId != null) {
      review(r.id, id, "Additional capture for an existing payment");
      return "REVIEW";
    }
    // A still-reserved row holds the unique doctor/start key. Never revive a released reservation.
    int confirmed = db.update(
      """
      update appointments set payment_status='CAPTURED',payment_id=?,paid=true
      where id=? and status='PENDING' and reserved is not null and hold_until>? and payment_id is null
      """,
      id,
      r.id,
      LocalDateTime.now()
    );
    if (confirmed == 0) {
      db.update(
        "update appointments set status=if(status='PENDING','EXPIRED',status),payment_id=?,payment_status='REVIEW' where id=?",
        id,
        r.id
      );
      review(r.id, id, "Captured after hold release or cancellation");
      notifications.send(
        r.patient,
        "Payment received after release of appointment #" +
          r.id +
          ". Contact support for refund review."
      );
      return "REVIEW";
    }
    String message =
      "Appointment #" + r.id + " paid. Awaiting doctor approval.";
    notifications.send(r.patient, message);
    notifications.send(r.doctor, message);
    return "CAPTURED";
  }

  private String mark(long id, String status) {
    db.update(
      "update appointments set payment_status=? where id=?",
      status,
      id
    );
    return status;
  }

  private void review(long appointment, String payment, String reason) {
    db.update(
      "insert ignore into payment_reviews(payment_id,appointment_id,reason) values(?,?,?)",
      payment,
      appointment,
      reason
    );
  }
}
