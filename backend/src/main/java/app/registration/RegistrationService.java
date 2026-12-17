package app.registration;

import static app.shared.Validation.*;

import app.security.CurrentUser;
import app.security.PasswordService;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class RegistrationService {

  private final JdbcTemplate db;
  private final CurrentUser currentUser;
  private final PasswordService passwords;

  public RegistrationService(
    JdbcTemplate db,
    CurrentUser currentUser,
    PasswordService passwords
  ) {
    this.db = db;
    this.currentUser = currentUser;
    this.passwords = passwords;
  }

  void apply(
    long id,
    Map<String, String> m,
    MultipartFile photo,
    MultipartFile certificate
  ) throws IOException {
    check(
      photo != null &&
        certificate != null &&
        !photo.isEmpty() &&
        !certificate.isEmpty(),
      "Upload a photo and certificate"
    );
    byte[] pic = photo.getBytes(),
      pdf = certificate.getBytes();
    check(
      pic.length > 8 &&
        ((pic[0] == -1 && pic[1] == -40 && pic[2] == -1) ||
          (pic[0] == -119 && pic[1] == 80 && pic[2] == 78 && pic[3] == 71)) &&
        pdf.length > 5 &&
        new String(pdf, 0, 5).equals("%PDF-"),
      "Use PNG or JPEG and a PDF certificate"
    );
    field(m, "address");
    db.update(
      "insert into doctors(id,specialty,qualification,experience,registration,fee,about,photo,certificate) values(?,?,?,?,?,?,?,?,?)",
      id,
      field(m, "specialty"),
      field(m, "qualification"),
      number(m, "experience", 0, 80),
      field(m, "registration"),
      number(m, "fee", 1, 100000),
      field(m, "about"),
      pic,
      pdf
    );
    db.update(
      "insert into notices(owner,message) select id,'New doctor application' from users where kind='ADMIN'"
    );
  }

  public void register(
    Map<String, String> m,
    MultipartFile photo,
    MultipartFile certificate
  ) throws IOException {
    String kind = field(m, "kind"),
      email = field(m, "email");
    check(
      Set.of("PATIENT", "DOCTOR").contains(kind) &&
        email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"),
      "Invalid account details"
    );
    db.update(
      "insert into users(name,email,hash,kind,phone,dob,gender,address) values(?,?,?,?,?,?,?,?)",
      field(m, "name"),
      email,
      passwords.encode(field(m, "password")),
      kind,
      field(m, "phone"),
      kind.equals("PATIENT") ? LocalDate.parse(field(m, "dob")) : null,
      m.get("gender"),
      m.get("address")
    );
    if (kind.equals("DOCTOR")) apply(
      db.queryForObject(
        "select id from users where email=?",
        Long.class,
        email
      ),
      m,
      photo,
      certificate
    );
  }

  public void reapply(
    Map<String, String> m,
    MultipartFile photo,
    MultipartFile certificate
  ) throws IOException {
    long id = currentUser.require("DOCTOR");
    check(
      db.update("delete from doctors where id=? and approval='REJECTED'", id) ==
        1,
      "Only rejected applications can be resubmitted"
    );
    db.update(
      "update users set name=?,phone=?,address=? where id=?",
      field(m, "name"),
      field(m, "phone"),
      field(m, "address"),
      id
    );
    apply(id, m, photo, certificate);
  }
}
