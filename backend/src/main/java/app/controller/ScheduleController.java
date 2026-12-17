package app.controller;

import app.service.ScheduleService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ScheduleController {

  private final ScheduleService service;

  public ScheduleController(ScheduleService service) {
    this.service = service;
  }

  @PostMapping("/schedule")
  public void schedule(@RequestBody Map<String, String> m) {
    service.schedule(m);
  }
}
