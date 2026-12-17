package app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class AdminBootstrap {

  @Bean
  ApplicationRunner bootstrap(
    JdbcTemplate db,
    BCryptPasswordEncoder bcrypt,
    @Value("${ADMIN_EMAIL}") String email,
    @Value("${ADMIN_PASSWORD}") String pass
  ) {
    return args -> {
      if (
        pass.length() < 14 || pass.getBytes().length > 72
      ) throw new IllegalArgumentException(
        "Use 14-72 bytes for admin password"
      );
      if (
        db.queryForObject(
          "select count(*) from users where kind='ADMIN'",
          Integer.class
        ) == 0
      ) db.update(
        "insert into users(name,email,hash,kind) values('Administrator',?,?,'ADMIN')",
        email,
        bcrypt.encode(pass)
      );
    };
  }
}
