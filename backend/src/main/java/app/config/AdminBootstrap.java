package app.config;

import app.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class AdminBootstrap {

  @Bean
  ApplicationRunner bootstrap(
    AdminRepository repository,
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
      if (repository.countAdmins() == 0) repository.createAdmin(
        email,
        bcrypt.encode(pass)
      );
    };
  }
}
