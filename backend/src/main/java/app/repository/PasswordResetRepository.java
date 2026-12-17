package app.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PasswordResetRepository {

  private final JdbcTemplate db;

  public PasswordResetRepository(JdbcTemplate db) {
    this.db = db;
  }

  public List<Map<String, Object>> activeAccounts(String email) {
    return db.queryForList(
      "select id,email from users where email=? and active",
      email
    );
  }

  public int saveToken(String digest, Object owner, LocalDateTime expires) {
    return db.update(
      "replace into resets values(?,?,?)",
      digest,
      owner,
      expires
    );
  }

  public Long lockOwner(String digest, LocalDateTime now) {
    return db.queryForObject(
      "select owner from resets where token=? and expires>? for update",
      Long.class,
      digest,
      now
    );
  }

  public int setPassword(String hash, long id) {
    return db.update(
      "update users set hash=?,revision=revision+1 where id=?",
      hash,
      id
    );
  }

  public int deleteTokens(long id) {
    return db.update("delete from resets where owner=?", id);
  }
}
