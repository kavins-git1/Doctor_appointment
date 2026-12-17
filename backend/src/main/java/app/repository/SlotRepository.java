package app.repository;

import app.model.Slot;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SlotRepository {

  private final JdbcTemplate db;

  public SlotRepository(JdbcTemplate db) {
    this.db = db;
  }

  public Map<String, Object> schedule(long id) {
    return db.queryForMap(
      "select d.weekdays,d.opens,d.closes,d.pause,d.resume_at,d.duration,d.holidays,d.fee" +
        DoctorDirectory.LIVE +
        "and d.id=?",
      id
    );
  }

  public List<Slot> reserved(long id, LocalDateTime now, long skip) {
    return db.query(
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
  }
}
