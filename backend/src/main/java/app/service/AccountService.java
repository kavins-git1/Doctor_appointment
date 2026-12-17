package app.service;

import static app.util.Validation.*;

import app.repository.AccountRepository;
import app.security.CurrentUser;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class AccountService {

  private final AccountRepository repository;
  private final CurrentUser currentUser;

  private final PaymentHolds holds;

  public AccountService(
    AccountRepository repository,
    CurrentUser currentUser,
    PaymentHolds holds
  ) {
    this.holds = holds;
    this.repository = repository;
    this.currentUser = currentUser;
  }

  public Object me() {
    long id = currentUser.require();
    holds.expire();
    var u = repository.profile(id);
    String kind = (String) u.get("kind");
    if (kind.equals("DOCTOR")) u.putAll(repository.doctorProfile(id));
    if (kind.equals("ADMIN")) {
      u.put("paymentReviews", repository.paymentReviews());
      u.put("accounts", repository.accounts());
      u.put("applications", repository.applications());
    }
    u.put("notices", repository.notices(id));

    u.put("bookings", repository.bookings(kind, id));
    return u;
  }

  public void profile(Map<String, String> m) {
    long id = currentUser.require();
    repository.updateProfile(
      field(m, "name"),
      field(m, "phone"),
      m.get("address"),
      id
    );
    repository.updateDoctorContact(field(m, "phone"), m.get("address"), id);
    if (m.containsKey("fee")) repository.updatePractice(
      field(m, "about"),
      number(m, "fee", 1, 100000),
      id
    );
  }
}
