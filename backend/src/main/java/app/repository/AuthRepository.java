package app.repository;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuthRepository {

  private final JdbcTemplate db;

  public AuthRepository(JdbcTemplate db) {
    this.db = db;
  }

  public List<Map<String, Object>> activeUsersByEmail(String email) {
    return db.queryForList(
      "select * from users where email=? and active",
      email
    );
  }

  public int revokeSessions(long id) {
    return db.update("update users set revision=revision+1 where id=?", id);
  }

  public Map<String, Object> session(long id) {
    return db.queryForMap(
      "select kind,active,revision from users where id=?",
      id
    );
  }
}
