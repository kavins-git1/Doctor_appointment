package app.controller;

import app.service.HealthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class HealthController {

  private final HealthService service;

  public HealthController(HealthService service) {
    this.service = service;
  }

  @GetMapping("/public/health")
  public Object health() {
    return service.health();
  }
}
