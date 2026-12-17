package app.controller;

import app.service.AuthService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {

  private final AuthService service;

  public AuthController(AuthService service) {
    this.service = service;
  }

  @PostMapping("/public/login")
  public Object login(@RequestBody Map<String, String> m) {
    return service.login(m);
  }

  @PostMapping("/logout")
  public void logout() {
    service.logout();
  }
}
