package app.controller;

import app.service.DoctorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DoctorController {

  private final DoctorService service;

  public DoctorController(DoctorService service) {
    this.service = service;
  }

  @GetMapping("/public/catalog")
  public Object catalog() {
    return service.catalog();
  }

  @GetMapping("/public/photo/{id}")
  public ResponseEntity<byte[]> photo(@PathVariable long id) {
    return service.photo(id);
  }

  @GetMapping("/certificate/{id}")
  public ResponseEntity<byte[]> certificate(@PathVariable long id) {
    return service.certificate(id);
  }
}
