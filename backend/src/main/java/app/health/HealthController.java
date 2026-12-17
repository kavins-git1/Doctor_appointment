package app.health;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class HealthController {

  private final JdbcTemplate db;

  public HealthController(JdbcTemplate db) {
    this.db = db;
  }

  @GetMapping("/public/health")
  public Object health() {
    var ready = db.queryForObject(
      "select count(*) from users where kind='ADMIN' and active",
      Integer.class
    );
    if (
      ready == null || ready == 0
    ) throw new org.springframework.web.server.ResponseStatusException(
      HttpStatus.SERVICE_UNAVAILABLE
    );
    return Map.of("ready", 1);
  }
}
