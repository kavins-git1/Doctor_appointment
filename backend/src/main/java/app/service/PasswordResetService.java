package app.service;

import static app.util.Validation.*;

import app.repository.PasswordResetRepository;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class PasswordResetService {

  private final PasswordResetRepository repository;
  private final PasswordService passwords;
  private final JavaMailSender mail;

  public PasswordResetService(
    PasswordResetRepository repository,
    PasswordService passwords,
    JavaMailSender mail
  ) {
    this.repository = repository;
    this.passwords = passwords;
    this.mail = mail;
  }

  @Value("${SMTP_USER:}")
  String sender;

  String digest(String token) throws Exception {
    return HexFormat.of().formatHex(
      MessageDigest.getInstance("SHA-256").digest(token.getBytes())
    );
  }

  public void forgot(Map<String, String> m) throws Exception {
    check(
      !sender.isBlank(),
      "Email recovery is not configured. Contact the administrator."
    );
    var rows = repository.activeAccounts(field(m, "email"));
    if (rows.isEmpty()) return;
    var u = rows.getFirst();
    String code = UUID.randomUUID().toString();
    repository.saveToken(
      digest(code),
      u.get("id"),
      LocalDateTime.now().plusMinutes(15)
    );
    var msg = new SimpleMailMessage();
    msg.setFrom(sender);
    msg.setTo((String) u.get("email"));
    msg.setSubject("Prescripto password reset");
    msg.setText("Your reset code expires in 15 minutes: " + code);
    mail.send(msg);
  }

  public void reset(Map<String, String> m) throws Exception {
    var id = repository.lockOwner(
      digest(field(m, "code")),
      LocalDateTime.now()
    );
    repository.setPassword(passwords.encode(field(m, "password")), id);
    repository.deleteTokens(id);
  }
}
