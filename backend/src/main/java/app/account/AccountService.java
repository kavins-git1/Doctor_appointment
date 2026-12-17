package app.account;

import static app.shared.Validation.*;

import app.payments.PaymentHolds;
import app.security.CurrentUser;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class AccountService {

  private final JdbcTemplate db;
  private final CurrentUser currentUser;

  private final PaymentHolds holds;

  public AccountService(
    JdbcTemplate db,
    CurrentUser currentUser,
    PaymentHolds holds
  ) {
    this.holds = holds;
    this.db = db;
    this.currentUser = currentUser;
  }

  static final String PROFILE =
    "select id,name,email,kind,phone,dob,gender,address,active from users ";
  static final String DOC =
    "select id,specialty,qualification,experience,registration,fee,about,approval,reason,weekdays,opens,closes,pause,resume_at,duration,holidays from doctors ";

  public Object me() {
    long id = currentUser.require();
    holds.expire();
    var u = db.queryForMap(PROFILE + "where id=?", id);
    String kind = (String) u.get("kind");
    if (kind.equals("DOCTOR")) u.putAll(db.queryForMap(DOC + "where id=?", id));
    if (kind.equals("ADMIN")) {
      u.put(
        "paymentReviews",
        db.queryForList(
          "select appointment_id, payment_id, reason, created from payment_reviews order by created desc"
        )
      );
      u.put(
        "accounts",
        db.queryForList(PROFILE + "where kind<>'ADMIN' order by id desc")
      );
      u.put("applications", db.queryForList(DOC + "order by id desc"));
    }
    u.put(
      "notices",
      db.queryForList(
        "select message,created from notices where owner=? order by id desc limit 50",
        id
      )
    );
    String sql =
      "select a.id,a.patient,a.doctor,a.begins,a.ends,a.status,a.fee,a.paid,a.payment_status paymentStatus,a.hold_until holdUntil,p.name patientName,d.name doctorName,p.phone patientPhone,d.address clinic from appointments a join users p on p.id=a.patient join users d on d.id=a.doctor ";
    u.put(
      "bookings",
      db.queryForList(
        sql +
          switch (kind) {
            case "PATIENT" -> "where patient=" + id;
            case "DOCTOR" -> "where doctor=" + id;
            default -> "";
          } +
          " order by begins desc"
      )
    );
    return u;
  }

  public void profile(Map<String, String> m) {
    long id = currentUser.require();
    db.update(
      "update users set name=?,phone=?,address=? where id=? and kind<>'DOCTOR'",
      field(m, "name"),
      field(m, "phone"),
      m.get("address"),
      id
    );
    db.update(
      "update users set phone=?,address=? where id=? and kind='DOCTOR'",
      field(m, "phone"),
      m.get("address"),
      id
    );
    if (m.containsKey("fee")) db.update(
      "update doctors set about=?,fee=? where id=?",
      field(m, "about"),
      number(m, "fee", 1, 100000),
      id
    );
  }
}
