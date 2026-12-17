package app.repository;

import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RegistrationRepository {

  private final JdbcTemplate db;

  public RegistrationRepository(JdbcTemplate db) {
    this.db = db;
  }

  public int apply(
    long id,
    String specialty,
    String qualification,
    int experience,
    String registration,
    int fee,
    String about,
    byte[] photo,
    byte[] certificate
  ) {
    return db.update(
      "insert into doctors(id,specialty,qualification,experience,registration,fee,about,photo,certificate) values(?,?,?,?,?,?,?,?,?)",
      id,
      specialty,
      qualification,
      experience,
      registration,
      fee,
      about,
      photo,
      certificate
    );
  }

  public int notifyAdmins() {
    return db.update(
      "insert into notices(owner,message) select id,'New doctor application' from users where kind='ADMIN'"
    );
  }

  public int createUser(
    String name,
    String email,
    String hash,
    String kind,
    String phone,
    LocalDate dob,
    String gender,
    String address
  ) {
    return db.update(
      "insert into users(name,email,hash,kind,phone,dob,gender,address) values(?,?,?,?,?,?,?,?)",
      name,
      email,
      hash,
      kind,
      phone,
      dob,
      gender,
      address
    );
  }

  public Long userId(String email) {
    return db.queryForObject(
      "select id from users where email=?",
      Long.class,
      email
    );
  }

  public int removeRejected(long id) {
    return db.update(
      "delete from doctors where id=? and approval='REJECTED'",
      id
    );
  }

  public int updateApplicant(
    String name,
    String phone,
    String address,
    long id
  ) {
    return db.update(
      "update users set name=?,phone=?,address=? where id=?",
      name,
      phone,
      address,
      id
    );
  }
}
