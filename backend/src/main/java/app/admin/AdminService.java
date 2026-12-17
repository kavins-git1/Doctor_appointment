package app.admin;

import static app.shared.Validation.*;

import app.security.CurrentUser;
import app.shared.Notifications;
import app.shared.Problem;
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
public class AdminService {

  private final JdbcTemplate db;
  private final CurrentUser currentUser;
  private final Notifications notifications;

  public AdminService(
    JdbcTemplate db,
    CurrentUser currentUser,
    Notifications notifications
  ) {
    this.db = db;
    this.currentUser = currentUser;
    this.notifications = notifications;
  }

  public void specialty(Map<String, String> m) {
    currentUser.require("ADMIN");
    db.update("insert into specialties values(?)", field(m, "title"));
  }

  public void admin(long id, String action, Map<String, String> m) {
    currentUser.require("ADMIN");
    switch (action) {
      case "APPROVED", "REJECTED" -> {
        String reason = action.equals("REJECTED") ? field(m, "reason") : "";
        check(
          db.update(
            "update doctors set approval=?,reason=? where id=? and approval='PENDING'",
            action,
            reason,
            id
          ) == 1,
          "Application already reviewed"
        );
        notifications.send(id, "Application " + action + " " + reason);
      }
      case "suspend", "activate" -> {
        check(
          db.update(
            "update users set active=?,revision=revision+1 where id=? and kind<>'ADMIN'",
            action.equals("activate"),
            id
          ) == 1,
          "Invalid account"
        );
        notifications.send(id, "Account status updated by administrator");
      }
      default -> throw new Problem("Invalid action");
    }
  }
}
