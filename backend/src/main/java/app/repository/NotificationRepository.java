package app.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

  private final JdbcTemplate db;

  public NotificationRepository(JdbcTemplate db) {
    this.db = db;
  }

  public int send(Object owner, String message) {
    return db.update(
      "insert into notices(owner,message) values(?,?)",
      owner,
      message
    );
  }
}
