package app.controller;

import app.service.RegistrationService;
import java.io.IOException;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class RegistrationController {

  private final RegistrationService service;

  public RegistrationController(RegistrationService service) {
    this.service = service;
  }

  @PostMapping("/public/register")
  public void register(
    @RequestParam Map<String, String> m,
    @RequestParam(required = false) MultipartFile photo,
    @RequestParam(required = false) MultipartFile certificate
  ) throws IOException {
    service.register(m, photo, certificate);
  }

  @PostMapping("/reapply")
  public void reapply(
    @RequestParam Map<String, String> m,
    @RequestParam MultipartFile photo,
    @RequestParam MultipartFile certificate
  ) throws IOException {
    service.reapply(m, photo, certificate);
  }
}
