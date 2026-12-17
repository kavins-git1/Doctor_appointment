package app.service;

import static app.util.Validation.*;

import app.exception.Problem;
import app.repository.AdminRepository;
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
public class AdminService {

  private final AdminRepository repository;
  private final CurrentUser currentUser;
  private final Notifications notifications;

  public AdminService(
    AdminRepository repository,
    CurrentUser currentUser,
    Notifications notifications
  ) {
    this.repository = repository;
    this.currentUser = currentUser;
    this.notifications = notifications;
  }

  public void specialty(Map<String, String> m) {
    currentUser.require("ADMIN");
    repository.addSpecialty(field(m, "title"));
  }

  public void admin(long id, String action, Map<String, String> m) {
    currentUser.require("ADMIN");
    switch (action) {
      case "APPROVED", "REJECTED" -> {
        String reason = action.equals("REJECTED") ? field(m, "reason") : "";
        check(
          repository.reviewApplication(action, reason, id) == 1,
          "Application already reviewed"
        );
        notifications.send(id, "Application " + action + " " + reason);
      }
      case "suspend", "activate" -> {
        check(
          repository.setActive(action.equals("activate"), id) == 1,
          "Invalid account"
        );
        notifications.send(id, "Account status updated by administrator");
      }
      default -> throw new Problem("Invalid action");
    }
  }
}
