package app.appointments;

import static app.shared.Validation.*;

import app.payments.PaymentSettings;
import app.scheduling.SlotService;
import app.security.CurrentUser;
import app.shared.Notifications;
import app.shared.Problem;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class AppointmentService {

  private final AppointmentRepository appointments;
  private final CurrentUser currentUser;
  private final Notifications notifications;
  private final SlotService slotService;
  private final PaymentSettings payments;

  public AppointmentService(
    AppointmentRepository appointments,
    CurrentUser currentUser,
    Notifications notifications,
    SlotService slotService,
    PaymentSettings payments
  ) {
    this.appointments = appointments;
    this.currentUser = currentUser;
    this.notifications = notifications;
    this.slotService = slotService;
    this.payments = payments;
  }

  public record Booking(long id, boolean online) {}

  public Booking book(Map<String, String> m) {
    long patient = currentUser.require("PATIENT"),
      doctor = Long.parseLong(field(m, "doctor")),
      old = Long.parseLong(m.getOrDefault("old", "0"));
    appointments.lockParticipants(doctor, patient);
    boolean online = old == 0 && payments.enabled();
    if ("RAZORPAY".equals(m.get("method"))) payments.requireEnabled();
    if (old != 0) {
      check(
        appointments.lockVisit(old).paymentStatus().equals("CLINIC"),
        "Cancel the online appointment before booking another time."
      );
      check(
        appointments.cancelForReschedule(old, doctor, patient),
        "Cannot reschedule"
      );
    }
    var start = LocalDateTime.parse(field(m, "start"));
    var slot = slotService
      .slots(doctor)
      .stream()
      .filter(s -> s.start().equals(start))
      .findFirst()
      .orElseThrow(() ->
        new Problem("Slot unavailable. Refresh and try another time.")
      );
    check(
      !appointments.overlaps(patient, slot),
      "You already have an appointment at this time."
    );
    LocalDateTime deadline = null;
    if (online) {
      var now = LocalDateTime.now();
      var limit = now.plusMinutes(payments.minutes);
      deadline = limit.isBefore(start) ? limit : start;
      check(deadline.isAfter(now), "Slot has already started.");
    }
    long id = appointments.insert(patient, doctor, slot, deadline);
    String msg =
      (old == 0 ? "New request" : "Rescheduled request") +
      " for " +
      start.toString().replace('T', ' ');
    if (!online) notifications.send(doctor, msg);
    notifications.send(
      patient,
      online ? "Payment pending for appointment #" + id : msg
    );
    return new Booking(id, online);
  }

  public void transition(long id, String action) {
    long uid = currentUser.require();
    var visit = appointments.lockVisit(id);
    boolean doctor = visit.doctor() == uid,
      patient = visit.patient() == uid;
    String status = visit.status();
    boolean future = visit.begins().isAfter(LocalDateTime.now());
    boolean ready = visit.paymentStatus().equals("CLINIC") ||
      (visit.paymentStatus().equals("CAPTURED") && visit.paid());
    boolean allowed = switch (action) {
      case "CANCELLED" -> {
        if (!doctor && !patient) currentUser.require("ADMIN");
        yield visit.reserved() && (future || !patient);
      }
      case "CONFIRMED" -> ready &&
        doctor &&
        future &&
        status.equals("PENDING");
      case "REJECTED" -> ready &&
        doctor &&
        status.equals("PENDING");
      case "COMPLETED", "NO_SHOW" -> doctor &&
        !future &&
        status.equals("CONFIRMED");
      case "PAID" -> visit.paymentStatus().equals("CLINIC") &&
        doctor &&
        status.equals("COMPLETED") &&
        !visit.paid();
      default -> false;
    };
    check(allowed, "This change is unavailable. Refresh the dashboard.");
    appointments.saveAction(id, action);
    String msg = "Appointment #" + id + " · " + action;
    notifications.send(visit.patient(), msg);
    notifications.send(visit.doctor(), msg);
  }
}
