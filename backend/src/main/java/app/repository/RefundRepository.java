package app.repository;

import app.model.RefundJob;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RefundRepository {

  private final JdbcTemplate db;

  public RefundRepository(JdbcTemplate db) {
    this.db = db;
  }

  public List<RefundJob> lockNext() {
    return db.query(
      """
      select id,patient,payment_id,amount_paise,refund_id,refund_attempts from appointments
      where refund_due<=now() and status='REJECTED' and payment_status='REFUND_PENDING'
      order by refund_due limit 1 for update skip locked
      """,
      (rs, i) ->
        new RefundJob(
          rs.getLong(1),
          rs.getLong(2),
          rs.getString(3),
          rs.getLong(4),
          rs.getString(5),
          rs.getInt(6)
        )
    );
  }

  public int retryLater(long id) {
    return db.update(
      "update appointments set refund_attempts=refund_attempts+1,refund_due=now()+interval 1 minute where id=?",
      id
    );
  }

  public int saveReference(String reference, long id) {
    return db.update(
      "update appointments set refund_id=?,refund_attempts=0 where id=?",
      reference,
      id
    );
  }

  public int scheduleCheck(long id) {
    return db.update(
      "update appointments set refund_due=now()+interval 1 minute where id=?",
      id
    );
  }

  public int complete(long id) {
    return db.update(
      "update appointments set payment_status='REFUNDED',paid=false,refund_due=null where id=?",
      id
    );
  }

  public int flagReview(long id) {
    return db.update(
      "update appointments set payment_status='REVIEW',refund_due=null where id=?",
      id
    );
  }

  public int queueReview(String paymentId, long id) {
    return db.update(
      "insert ignore into payment_reviews(payment_id,appointment_id,reason) values(?,?,'Check rejection refund in Razorpay before retrying')",
      paymentId,
      id
    );
  }
}
