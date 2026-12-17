package app.controller;

import app.service.AdminService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AdminController {

  private final AdminService service;

  public AdminController(AdminService service) {
    this.service = service;
  }

  @PostMapping("/admin/specialties")
  public void specialty(@RequestBody Map<String, String> m) {
    service.specialty(m);
  }

  @PostMapping("/admin/{id}/{action}")
  public void admin(
    @PathVariable long id,
    @PathVariable String action,
    @RequestBody Map<String, String> m
  ) {
    service.admin(id, action, m);
  }
}
