package app.model;

import java.time.LocalDateTime;

public record Reservation(
  long id,
  long patient,
  long doctor,
  String status,
  String paymentStatus,
  LocalDateTime deadline,
  long amount,
  String orderId,
  String paymentId
) {
  public boolean open() {
    return status.equals("PENDING") && deadline.isAfter(LocalDateTime.now());
  }
}
