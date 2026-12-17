package app.model;

public record RefundJob(
  long id,
  long patient,
  String payment,
  long amount,
  String refund,
  int attempts
) {}
