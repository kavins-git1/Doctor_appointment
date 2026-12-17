package app.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ScheduleRepository {

  private final JdbcTemplate db;

  public ScheduleRepository(JdbcTemplate db) {
    this.db = db;
  }

  public int updateHours(
    int opens,
    int closes,
    int pause,
    int resume,
    int duration,
    String days,
    String holidays,
    long id
  ) {
    return db.update(
      "update doctors set opens=?,closes=?,pause=?,resume_at=?,duration=?,weekdays=?,holidays=? where id=? and approval='APPROVED'",
      opens,
      closes,
      pause,
      resume,
      duration,
      days,
      holidays,
      id
    );
  }
}
