package app.payments;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class PaymentHolds {

  private final JdbcTemplate db;

  public PaymentHolds(JdbcTemplate db) {
    this.db = db;
  }

  // Changing status releases the existing generated reserved column and its unique key.
  @Scheduled(fixedDelay = 15000)
  public void expire() {
    db.update(
      "update appointments set status='EXPIRED',payment_status='EXPIRED' where status='PENDING' and payment_id is null and hold_until<=?",
      LocalDateTime.now()
    );
  }
}
