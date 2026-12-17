package app.doctors;

import app.payments.PaymentSettings;
import app.security.CurrentUser;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class DoctorService {

  private final JdbcTemplate db;
  private final CurrentUser currentUser;

  private final PaymentSettings payments;

  public DoctorService(
    JdbcTemplate db,
    CurrentUser currentUser,
    PaymentSettings payments
  ) {
    this.payments = payments;
    this.db = db;
    this.currentUser = currentUser;
  }

  public Object catalog() {
    return Map.of(
      "onlinePayments",
      payments.enabled(),
      "holdMinutes",
      payments.minutes,
      "specialties",
      db.queryForList(
        "select title from specialties order by title",
        String.class
      ),
      "doctors",
      db.queryForList(
        "select d.id,u.name,u.address,d.specialty,d.qualification,d.experience,d.fee,d.about,d.weekdays,d.photo is not null as portrait" +
          DoctorDirectory.LIVE +
          "order by d.id"
      )
    );
  }

  public ResponseEntity<byte[]> photo(long id) {
    byte[] pic = db.queryForObject(
      "select d.photo" +
        DoctorDirectory.LIVE +
        "and d.id=? and d.photo is not null",
      byte[].class,
      id
    );
    return ResponseEntity.ok()
      .contentType(pic[0] == -1 ? MediaType.IMAGE_JPEG : MediaType.IMAGE_PNG)
      .body(pic);
  }

  public ResponseEntity<byte[]> certificate(long id) {
    currentUser.require("ADMIN");
    return ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=certificate.pdf")
      .contentType(MediaType.APPLICATION_OCTET_STREAM)
      .body(
        db.queryForObject(
          "select certificate from doctors where id=?",
          byte[].class,
          id
        )
      );
  }
}
