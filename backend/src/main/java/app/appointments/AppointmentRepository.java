package app.appointments;

import app.scheduling.Slot;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AppointmentRepository {

  private final JdbcTemplate db;

  public AppointmentRepository(JdbcTemplate db) {
    this.db = db;
  }

  // Always take these locks in the same order before checking availability.
  void lockParticipants(long doctor, long patient) {
    db.queryForObject(
      "select id from doctors where id=? for update",
      Long.class,
      doctor
    );
    db.queryForObject(
      "select id from users where id=? for update",
      Long.class,
      patient
    );
  }

  boolean cancelForReschedule(long id, long doctor, long patient) {
    return (
      db.update(
        "update appointments set status='CANCELLED' where id=? and doctor=? and patient=? and reserved is not null and begins>?",
        id,
        doctor,
        patient,
        LocalDateTime.now()
      ) == 1
    );
  }

  boolean overlaps(long patient, Slot slot) {
    return (
      db.queryForObject(
        "select count(*) from appointments where patient=? and reserved is not null and begins<? and ends>?",
        Integer.class,
        patient,
        slot.end(),
        slot.start()
      ) > 0
    );
  }

  long insert(long patient, long doctor, Slot slot, LocalDateTime deadline) {
    db.update(
      "insert into appointments(patient,doctor,begins,ends,fee,payment_status,hold_until,amount_paise,checkout_patient) values(?,?,?,?,?,?,?,?,?)",
      patient,
      doctor,
      slot.start(),
      slot.end(),
      slot.fee(),
      deadline == null ? "CLINIC" : "PENDING",
      deadline,
      deadline == null ? null : Math.multiplyExact((long) slot.fee(), 100),
      deadline == null ? null : patient
    );
    return db.queryForObject("select last_insert_id()", Long.class);
  }

  record Visit(
    long doctor,
    long patient,
    LocalDateTime begins,
    String status,
    boolean reserved,
    boolean paid,
    String paymentStatus
  ) {}

  Visit lockVisit(long id) {
    return db.queryForObject(
      "select doctor,patient,begins,status,reserved,paid,payment_status from appointments where id=? for update",
      (rs, row) ->
        new Visit(
          rs.getLong("doctor"),
          rs.getLong("patient"),
          rs.getObject("begins", LocalDateTime.class),
          rs.getString("status"),
          rs.getObject("reserved") != null,
          rs.getBoolean("paid"),
          rs.getString("payment_status")
        ),
      id
    );
  }

  void saveAction(long id, String action) {
    if (action.equals("REJECTED")) {
      db.update(
        "update appointments set payment_status='REFUND_PENDING',refund_due=now() where id=? and payment_status='CAPTURED'",
        id
      );
    }
    if (action.equals("CANCELLED")) {
      db.update(
        "insert into payment_reviews(payment_id,appointment_id,reason) select payment_id,id,'Paid appointment cancelled' from appointments where id=? and payment_status='CAPTURED'",
        id
      );
      db.update(
        "update appointments set payment_status=if(payment_status='CAPTURED','REVIEW','CANCELLED') where id=? and hold_until is not null",
        id
      );
    }
    if (action.equals("PAID")) db.update(
      "update appointments set paid=true where id=?",
      id
    );
    else db.update("update appointments set status=? where id=?", action, id);
  }
}
