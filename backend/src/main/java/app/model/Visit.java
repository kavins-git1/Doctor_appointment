package app.model;

import java.time.LocalDateTime;

public record Visit(
  long doctor,
  long patient,
  LocalDateTime begins,
  String status,
  boolean reserved,
  boolean paid,
  String paymentStatus
) {}
