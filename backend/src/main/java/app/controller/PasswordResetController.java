package app.controller;

import app.service.PasswordResetService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PasswordResetController {

  private final PasswordResetService service;

  public PasswordResetController(PasswordResetService service) {
    this.service = service;
  }

  @PostMapping("/public/forgot")
  public void forgot(@RequestBody Map<String, String> m) throws Exception {
    service.forgot(m);
  }

  @PostMapping("/public/reset")
  public void reset(@RequestBody Map<String, String> m) throws Exception {
    service.reset(m);
  }
}
