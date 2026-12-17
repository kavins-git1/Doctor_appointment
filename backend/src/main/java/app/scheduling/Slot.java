package app.scheduling;

import java.time.LocalDateTime;

public record Slot(LocalDateTime start, LocalDateTime end, int fee) {}
