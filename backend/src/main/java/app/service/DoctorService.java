package app.service;

import app.config.PaymentSettings;
import app.repository.DoctorRepository;
import app.security.CurrentUser;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class DoctorService {

  private final DoctorRepository repository;
  private final CurrentUser currentUser;

  private final PaymentSettings payments;

  public DoctorService(
    DoctorRepository repository,
    CurrentUser currentUser,
    PaymentSettings payments
  ) {
    this.payments = payments;
    this.repository = repository;
    this.currentUser = currentUser;
  }

  public Object catalog() {
    return Map.of(
      "onlinePayments",
      payments.enabled(),
      "holdMinutes",
      payments.minutes,
      "specialties",
      repository.specialties(),
      "doctors",
      repository.listApproved()
    );
  }

  public ResponseEntity<byte[]> photo(long id) {
    byte[] pic = repository.photo(id);
    return ResponseEntity.ok()
      .contentType(pic[0] == -1 ? MediaType.IMAGE_JPEG : MediaType.IMAGE_PNG)
      .body(pic);
  }

  public ResponseEntity<byte[]> certificate(long id) {
    currentUser.require("ADMIN");
    return ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=certificate.pdf")
      .contentType(MediaType.APPLICATION_OCTET_STREAM)
      .body(repository.certificate(id));
  }
}
