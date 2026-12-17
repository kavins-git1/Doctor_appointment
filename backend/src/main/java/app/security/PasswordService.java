package app.security;

import static app.shared.Validation.*;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordService {

  private final BCryptPasswordEncoder bcrypt;

  public PasswordService(BCryptPasswordEncoder bcrypt) {
    this.bcrypt = bcrypt;
  }

  public String encode(String pass) {
    check(
      pass.length() >= 10 && pass.getBytes().length <= 72,
      "Use at least 10 characters and at most 72 bytes."
    );
    return bcrypt.encode(pass);
  }
}
