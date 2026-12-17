package app.auth;

import static app.shared.Validation.*;

import app.security.CurrentUser;
import java.time.Instant;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class AuthService {

  private final JdbcTemplate db;
  private final JwtEncoder encoder;
  private final CurrentUser currentUser;
  private final BCryptPasswordEncoder bcrypt;

  public AuthService(
    JwtEncoder encoder,
    JdbcTemplate db,
    CurrentUser currentUser,
    BCryptPasswordEncoder bcrypt
  ) {
    this.encoder = encoder;
    this.db = db;
    this.currentUser = currentUser;
    this.bcrypt = bcrypt;
  }

  public Object login(Map<String, String> m) {
    var rows = db.queryForList(
      "select * from users where email=? and active",
      field(m, "email")
    );
    check(
      !rows.isEmpty() &&
        bcrypt.matches(
          field(m, "password"),
          (String) rows.getFirst().get("hash")
        ),
      "Invalid credentials or inactive account"
    );
    var u = rows.getFirst();
    Instant now = Instant.now();
    var claims = JwtClaimsSet.builder()
      .subject(u.get("id").toString())
      .claim("rev", u.get("revision"))
      .issuedAt(now)
      .expiresAt(now.plusSeconds(3600))
      .build();
    return Map.of(
      "token",
      encoder
        .encode(
          JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(),
            claims
          )
        )
        .getTokenValue(),
      "kind",
      u.get("kind")
    );
  }

  public void logout() {
    db.update(
      "update users set revision=revision+1 where id=?",
      currentUser.require()
    );
  }
}
