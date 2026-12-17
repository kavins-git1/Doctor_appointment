package app.shared;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class Notifications {

  private final JdbcTemplate db;

  public Notifications(JdbcTemplate db) {
    this.db = db;
  }

  public void send(Object id, String message) {
    db.update("insert into notices(owner,message) values(?,?)", id, message);
  }
}
