package app.service;

import app.repository.PaymentRepository;
import java.time.LocalDateTime;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class PaymentHolds {

  private final PaymentRepository repository;

  public PaymentHolds(PaymentRepository repository) {
    this.repository = repository;
  }

  // Changing status releases the existing generated reserved column and its unique key.
  @Scheduled(fixedDelay = 15000)
  public void expire() {
    repository.expireUnpaid(LocalDateTime.now());
  }
}
