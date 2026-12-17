package app.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminRepository {

  private final JdbcTemplate db;

  public AdminRepository(JdbcTemplate db) {
    this.db = db;
  }

  public int addSpecialty(String title) {
    return db.update("insert into specialties values(?)", title);
  }

  public int reviewApplication(String decision, String reason, long id) {
    return db.update(
      "update doctors set approval=?,reason=? where id=? and approval='PENDING'",
      decision,
      reason,
      id
    );
  }

  public int setActive(boolean active, long id) {
    return db.update(
      "update users set active=?,revision=revision+1 where id=? and kind<>'ADMIN'",
      active,
      id
    );
  }

  public Integer countAdmins() {
    return db.queryForObject(
      "select count(*) from users where kind='ADMIN'",
      Integer.class
    );
  }

  public int createAdmin(String email, String hash) {
    return db.update(
      "insert into users(name,email,hash,kind) values('Administrator',?,?,'ADMIN')",
      email,
      hash
    );
  }
}
