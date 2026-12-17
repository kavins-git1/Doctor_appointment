package app.repository;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DoctorRepository {

  private final JdbcTemplate db;

  public DoctorRepository(JdbcTemplate db) {
    this.db = db;
  }

  public List<String> specialties() {
    return db.queryForList(
      "select title from specialties order by title",
      String.class
    );
  }

  public List<Map<String, Object>> listApproved() {
    return db.queryForList(
      "select d.id,u.name,u.address,d.specialty,d.qualification,d.experience,d.fee,d.about,d.weekdays,d.photo is not null as portrait" +
        DoctorDirectory.LIVE +
        "order by d.id"
    );
  }

  public byte[] photo(long id) {
    return db.queryForObject(
      "select d.photo" +
        DoctorDirectory.LIVE +
        "and d.id=? and d.photo is not null",
      byte[].class,
      id
    );
  }

  public byte[] certificate(long id) {
    return db.queryForObject(
      "select certificate from doctors where id=?",
      byte[].class,
      id
    );
  }
}
