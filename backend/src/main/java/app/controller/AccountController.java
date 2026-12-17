package app.controller;

import app.service.AccountService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AccountController {

  private final AccountService service;

  public AccountController(AccountService service) {
    this.service = service;
  }

  @GetMapping("/me")
  public Object me() {
    return service.me();
  }

  @PostMapping("/profile")
  public void profile(@RequestBody Map<String, String> m) {
    service.profile(m);
  }
}
