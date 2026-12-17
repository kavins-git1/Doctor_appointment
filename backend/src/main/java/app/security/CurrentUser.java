package app.security;

import static app.util.Validation.*;

import app.repository.AuthRepository;
import java.util.Arrays;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

  private final AuthRepository repository;

  public CurrentUser(AuthRepository repository) {
    this.repository = repository;
  }

  public long require(String... roles) {
    Jwt jwt = (Jwt) SecurityContextHolder.getContext()
      .getAuthentication()
      .getPrincipal();
    long id = Long.parseLong(jwt.getSubject());
    var u = repository.session(id);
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
