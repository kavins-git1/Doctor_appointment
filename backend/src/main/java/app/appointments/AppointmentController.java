package app.appointments;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AppointmentController {

  private final AppointmentService service;

  public AppointmentController(AppointmentService service) {
    this.service = service;
  }

  @PostMapping("/book")
  public AppointmentService.Booking book(@RequestBody Map<String, String> m) {
    return service.book(m);
  }

  @PostMapping("/appointments/{id}/{action}")
  public void transition(@PathVariable long id, @PathVariable String action) {
    service.transition(id, action);
  }
}
