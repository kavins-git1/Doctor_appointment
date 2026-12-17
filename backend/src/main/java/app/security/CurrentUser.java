package app.security;

import static app.shared.Validation.*;

import java.util.Arrays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

  private final JdbcTemplate db;

  public CurrentUser(JdbcTemplate db) {
    this.db = db;
  }

  public long require(String... roles) {
    Jwt jwt = (Jwt) SecurityContextHolder.getContext()
      .getAuthentication()
      .getPrincipal();
    long id = Long.parseLong(jwt.getSubject());
    var u = db.queryForMap(
      "select kind,active,revision from users where id=?",
      id
    );
    check(
      Boolean.TRUE.equals(u.get("active")) &&
        jwt.getClaim("rev").toString().equals(u.get("revision").toString()),
      "Session expired. Sign in again."
    );
    check(
      roles.length == 0 || Arrays.asList(roles).contains(u.get("kind")),
      "Access denied"
    );
    return id;
  }
}
