package app.repository;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

  private final JdbcTemplate db;

  public AccountRepository(JdbcTemplate db) {
    this.db = db;
  }

  private static final String PROFILE =
    "select id,name,email,kind,phone,dob,gender,address,active from users ";
  private static final String DOC =
    "select id,specialty,qualification,experience,registration,fee,about,approval,reason,weekdays,opens,closes,pause,resume_at,duration,holidays from doctors ";
  private static final String BOOKINGS =
    "select a.id,a.patient,a.doctor,a.begins,a.ends,a.status,a.fee,a.paid,a.payment_status paymentStatus,a.hold_until holdUntil,p.name patientName,d.name doctorName,p.phone patientPhone,d.address clinic from appointments a join users p on p.id=a.patient join users d on d.id=a.doctor ";

  public Map<String, Object> profile(long id) {
    return db.queryForMap(PROFILE + "where id=?", id);
  }

  public Map<String, Object> doctorProfile(long id) {
    return db.queryForMap(DOC + "where id=?", id);
  }

  public List<Map<String, Object>> paymentReviews() {
    return db.queryForList(
      "select appointment_id, payment_id, reason, created from payment_reviews order by created desc"
    );
  }

  public List<Map<String, Object>> accounts() {
    return db.queryForList(PROFILE + "where kind<>'ADMIN' order by id desc");
  }

  public List<Map<String, Object>> applications() {
    return db.queryForList(DOC + "order by id desc");
  }

  public List<Map<String, Object>> notices(long id) {
    return db.queryForList(
      "select message,created from notices where owner=? order by id desc limit 50",
      id
    );
  }

  public List<Map<String, Object>> bookings(String kind, long id) {
    return switch (kind) {
      case "PATIENT" -> db.queryForList(
        BOOKINGS + "where patient=? order by begins desc",
        id
      );
      case "DOCTOR" -> db.queryForList(
        BOOKINGS + "where doctor=? order by begins desc",
        id
      );
      case "ADMIN" -> db.queryForList(BOOKINGS + "order by begins desc");
      default -> throw new IllegalArgumentException("Unknown role");
    };
  }

  public int updateProfile(String name, String phone, String address, long id) {
    return db.update(
      "update users set name=?,phone=?,address=? where id=? and kind<>'DOCTOR'",
      name,
      phone,
      address,
      id
    );
  }

  public int updateDoctorContact(String phone, String address, long id) {
    return db.update(
      "update users set phone=?,address=? where id=? and kind='DOCTOR'",
      phone,
      address,
      id
    );
  }

  public int updatePractice(String about, int fee, long id) {
    return db.update(
      "update doctors set about=?,fee=? where id=?",
      about,
      fee,
      id
    );
  }
}
