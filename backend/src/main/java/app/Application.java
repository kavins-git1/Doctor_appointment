package app;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@SpringBootApplication
public class Application {

  public static void main(String[] args) {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    SpringApplication.run(Application.class, args);
  }

  @Bean
  BCryptPasswordEncoder passwords() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecretKeySpec key(@Value("${JWT_SECRET}") String secret) {
    if (secret.length() < 32) throw new IllegalArgumentException(
      "JWT_SECRET requires 32+ random characters"
    );
    return new SecretKeySpec(
      secret.getBytes(java.nio.charset.StandardCharsets.UTF_8),
      "HmacSHA256"
    );
  }

  @Bean
  JwtEncoder encoder(SecretKeySpec key) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
  }

  @Bean
  JwtDecoder decoder(SecretKeySpec key) {
    return NimbusJwtDecoder.withSecretKey(key).build();
  }

  @Bean
  SecurityFilterChain security(HttpSecurity http) throws Exception {
    return http
      .csrf(c -> c.disable())
      .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives(
        "default-src 'self'; img-src 'self' data: blob:; object-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'"
      )))
      .sessionManagement(s ->
        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/", "/index.html", "/assets/**", "/api/public/**", "/error")
          .permitAll()
          .anyRequest()
          .authenticated()
      )
      .oauth2ResourceServer(o -> o.jwt(j -> {}))
      .build();
  }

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
