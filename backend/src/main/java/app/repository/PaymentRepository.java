package app.repository;

import app.model.Reservation;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentRepository {

  private final JdbcTemplate db;

  public PaymentRepository(JdbcTemplate db) {
    this.db = db;
  }

  public int expireUnpaid(LocalDateTime now) {
    return db.update(
      "update appointments set status='EXPIRED',payment_status='EXPIRED' where status='PENDING' and payment_id is null and hold_until<=?",
      now
    );
  }

  public Reservation lock(long id) {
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

  public int saveOrder(String orderId, long id) {
    return db.update(
      "update appointments set order_id=? where id=?",
      orderId,
      id
    );
  }

  public List<Long> findByOrder(String orderId) {
    return db.queryForList(
      "select id from appointments where order_id=?",
      Long.class,
      orderId
    );
  }

  public int recordEvent(String eventId) {
    return db.update(
      "insert ignore into razorpay_events(event_id) values(?)",
      eventId
    );
  }

  public int captureHeld(String paymentId, long id, LocalDateTime now) {
    return db.update(
      """
      update appointments set payment_status='CAPTURED',payment_id=?,paid=true
      where id=? and status='PENDING' and reserved is not null and hold_until>? and payment_id is null
      """,
      paymentId,
      id,
      now
    );
  }

  public int flagLateCapture(String paymentId, long id) {
    return db.update(
      "update appointments set status=if(status='PENDING','EXPIRED',status),payment_id=?,payment_status='REVIEW' where id=?",
      paymentId,
      id
    );
  }

  public int setStatus(String status, long id) {
    return db.update(
      "update appointments set payment_status=? where id=?",
      status,
      id
    );
  }

  public int queueReview(String paymentId, long id, String reason) {
    return db.update(
      "insert ignore into payment_reviews(payment_id,appointment_id,reason) values(?,?,?)",
      paymentId,
      id,
      reason
    );
  }
}
