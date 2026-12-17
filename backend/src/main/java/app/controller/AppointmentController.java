package app.controller;

import app.dto.BookingResponse;
import app.service.AppointmentService;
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
  public BookingResponse book(@RequestBody Map<String, String> m) {
    return service.book(m);
  }

  @PostMapping("/appointments/{id}/{action}")
  public void transition(@PathVariable long id, @PathVariable String action) {
    service.transition(id, action);
  }
}
