package app.controller;

import app.model.Slot;
import app.service.SlotService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SlotController {

  private final SlotService service;

  public SlotController(SlotService service) {
    this.service = service;
  }

  @GetMapping("/public/slots/{id}")
  public List<Slot> slots(@PathVariable long id) {
    return service.slots(id);
  }
}
