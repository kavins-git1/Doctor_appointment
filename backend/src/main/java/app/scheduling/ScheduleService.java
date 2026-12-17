package app.scheduling;

import static app.shared.Validation.*;

import app.security.CurrentUser;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(
  isolation = Isolation.READ_COMMITTED,
  rollbackFor = Exception.class
)
public class ScheduleService {

  private final JdbcTemplate db;
  private final CurrentUser currentUser;

  public ScheduleService(JdbcTemplate db, CurrentUser currentUser) {
    this.db = db;
    this.currentUser = currentUser;
  }

  public void schedule(Map<String, String> m) {
    long id = currentUser.require("DOCTOR");
    int start = number(m, "opens", 0, 1439),
      end = number(m, "closes", 1, 1440),
      pause = number(m, "pause", 0, 1439),
      resume = number(m, "resume_at", 0, 1440);
    String days = m.getOrDefault("weekdays", ""),
      holidays = m.getOrDefault("holidays", "").replace(" ", "");
    check(
      start < end && pause <= resume && days.matches("[1-7]*"),
      "Check hours and weekdays"
    );
    if (!holidays.isEmpty()) for (String date : holidays.split(","))
      LocalDate.parse(date);
    check(
      db.update(
        "update doctors set opens=?,closes=?,pause=?,resume_at=?,duration=?,weekdays=?,holidays=? where id=? and approval='APPROVED'",
        start,
        end,
        pause,
        resume,
        number(m, "duration", 10, 180),
        days,
        holidays,
        id
      ) == 1,
      "Approval required"
    );
  }
}
