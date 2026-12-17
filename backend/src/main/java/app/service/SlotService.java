package app.service;

import app.model.Slot;
import app.repository.SlotRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class SlotService {

  private final SlotRepository repository;

  private final PaymentHolds holds;

  public SlotService(SlotRepository repository, PaymentHolds holds) {
    this.repository = repository;
    this.holds = holds;
  }

  List<Slot> available(long id, long skip) {
    var d = repository.schedule(id);
    var now = LocalDateTime.now();
    var taken = repository.reserved(id, now, skip);
    List<Slot> out = new ArrayList<>();
    int duration = (int) d.get("duration"),
      pause = (int) d.get("pause"),
      resume = (int) d.get("resume_at");
    for (int i = 0; i < 14; i++) {
      var day = now.toLocalDate().plusDays(i);
      if (
        !d
          .get("weekdays")
          .toString()
          .contains("" + day.getDayOfWeek().getValue()) ||
        String.valueOf(d.get("holidays")).contains(day.toString())
      ) continue;
      for (
        int t = (int) d.get("opens");
        t + duration <= (int) d.get("closes");
        t += duration
      ) {
        var start = day.atStartOfDay().plusMinutes(t);
        var end = start.plusMinutes(duration);
        if (
          !start.isAfter(now) ||
          (resume > pause && t < resume && t + duration > pause)
        ) continue;
        if (
          taken
            .stream()
            .noneMatch(s -> start.isBefore(s.end()) && end.isAfter(s.start()))
        ) out.add(new Slot(start, end, (int) d.get("fee")));
      }
    }
    return out;
  }

  public List<Slot> slots(long id) {
    holds.expire();
    return available(id, 0);
  }
}
