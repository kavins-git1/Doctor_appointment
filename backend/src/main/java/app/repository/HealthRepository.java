package app.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class HealthRepository {

  private final JdbcTemplate db;

  public HealthRepository(JdbcTemplate db) {
    this.db = db;
  }

  public Integer activeAdminCount() {
    return db.queryForObject(
      "select count(*) from users where kind='ADMIN' and active",
      Integer.class
    );
  }
}
