package app.dto;

import java.time.LocalDateTime;

public record CheckoutOrder(
  String key,
  String orderId,
  long amount,
  String currency,
  LocalDateTime expiresAt
) {}
