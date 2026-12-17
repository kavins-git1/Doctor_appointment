package app.scheduling;

import app.doctors.DoctorDirectory;
import app.payments.PaymentHolds;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class SlotService {

  private final JdbcTemplate db;

  private final PaymentHolds holds;

  public SlotService(JdbcTemplate db, PaymentHolds holds) {
    this.db = db;
    this.holds = holds;
  }

  List<Slot> available(long id, long skip) {
    var d = db.queryForMap(
      "select d.weekdays,d.opens,d.closes,d.pause,d.resume_at,d.duration,d.holidays,d.fee" +
        DoctorDirectory.LIVE +
        "and d.id=?",
      id
    );
    var now = LocalDateTime.now();
    var taken = db.query(
      "select begins,ends,fee from appointments where doctor=? and ends>? and reserved is not null and id<>?",
      (rs, i) ->
        new Slot(
          rs.getObject(1, LocalDateTime.class),
          rs.getObject(2, LocalDateTime.class),
          rs.getInt(3)
        ),
      id,
      now,
      skip
    );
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
