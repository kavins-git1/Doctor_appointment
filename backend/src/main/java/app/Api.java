package app;

import java.io.IOException;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Transactional(
  isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED
)
public class Api {

  final JdbcTemplate db;
  final BCryptPasswordEncoder bcrypt;
  final JwtEncoder encoder;
  final JavaMailSender mail;

  @Value("${SMTP_USER:}")
  String sender;

  Api(
    JdbcTemplate db,
    BCryptPasswordEncoder bcrypt,
    JwtEncoder encoder,
    JavaMailSender mail
  ) {
    this.db = db;
    this.bcrypt = bcrypt;
    this.encoder = encoder;
    this.mail = mail;
  }

  static class Problem extends RuntimeException {

    Problem(String s) {
      super(s);
    }
  }

  void check(boolean ok, String msg) {
    if (!ok) throw new Problem(msg);
  }

  @ExceptionHandler(Problem.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> problem(Problem p) {
    return Map.of("message", p.getMessage());
  }

  @ExceptionHandler({
    DataAccessException.class,
    IllegalArgumentException.class,
    DateTimeException.class,
  })
  @ResponseStatus(HttpStatus.CONFLICT)
  Map<String, String> conflict() {
    return Map.of(
      "message",
      "Check fields, duplicate email or registration number, and refresh availability."
    );
  }

  String field(Map<String, String> m, String k) {
    String s = m.getOrDefault(k, "").trim();
    check(!s.isBlank(), "Missing " + k);
    return s;
  }

  int number(Map<String, String> m, String k, int min, int max) {
    int n = Integer.parseInt(field(m, k));
    check(n >= min && n <= max, "Invalid " + k);
    return n;
  }

  String password(String pass) {
    check(
      pass.length() >= 10 && pass.getBytes().length <= 72,
      "Use at least 10 characters and at most 72 bytes."
    );
    return bcrypt.encode(pass);
  }

  void notifyUser(Object id, String message) {
    db.update("insert into notices(owner,message) values(?,?)", id, message);
  }

  long user(String... roles) {
    Jwt jwt = (Jwt) SecurityContextHolder.getContext()
      .getAuthentication()
      .getPrincipal();
    long id = Long.parseLong(jwt.getSubject());
    var u = db.queryForMap(
      "select kind,active,revision from users where id=?",
      id
    );
    check(
      Boolean.TRUE.equals(u.get("active")) &&
        jwt.getClaim("rev").toString().equals(u.get("revision").toString()),
      "Session expired. Sign in again."
    );
    check(
      roles.length == 0 || Arrays.asList(roles).contains(u.get("kind")),
      "Access denied"
    );
    return id;
  }

  @GetMapping("/public/health")
  public Object health() {
    var ready = db.queryForObject(
      "select count(*) from users where kind='ADMIN' and active", Integer.class
    );
    if (ready == null || ready == 0) throw new org.springframework.web.server.ResponseStatusException(
      HttpStatus.SERVICE_UNAVAILABLE
    );
    return Map.of("ready", 1);
  }

  @PostMapping("/public/login")
  public Object login(@RequestBody Map<String, String> m) {
    var rows = db.queryForList(
      "select * from users where email=? and active",
      field(m, "email")
    );
    check(
      !rows.isEmpty() &&
        bcrypt.matches(
          field(m, "password"),
          (String) rows.getFirst().get("hash")
        ),
      "Invalid credentials or inactive account"
    );
    var u = rows.getFirst();
    Instant now = Instant.now();
    var claims = JwtClaimsSet.builder()
      .subject(u.get("id").toString())
      .claim("rev", u.get("revision"))
      .issuedAt(now)
      .expiresAt(now.plusSeconds(3600))
      .build();
    return Map.of(
      "token",
      encoder
        .encode(
          JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(),
            claims
          )
        )
        .getTokenValue(),
      "kind",
      u.get("kind")
    );
  }

  @PostMapping("/logout")
  public void logout() {
    db.update("update users set revision=revision+1 where id=?", user());
  }

  String digest(String token) throws Exception {
    return HexFormat.of().formatHex(
      MessageDigest.getInstance("SHA-256").digest(token.getBytes())
    );
  }

  @PostMapping("/public/forgot")
  public void forgot(@RequestBody Map<String, String> m) throws Exception {
    check(
      !sender.isBlank(),
      "Email recovery is not configured. Contact the administrator."
    );
    var rows = db.queryForList(
      "select id,email from users where email=? and active",
      field(m, "email")
    );
    if (rows.isEmpty()) return;
    var u = rows.getFirst();
    String code = UUID.randomUUID().toString();
    db.update(
      "replace into resets values(?,?,?)",
      digest(code),
      u.get("id"),
      LocalDateTime.now().plusMinutes(15)
    );
    var msg = new SimpleMailMessage();
    msg.setFrom(sender);
    msg.setTo((String) u.get("email"));
    msg.setSubject("Prescripto password reset");
    msg.setText("Your reset code expires in 15 minutes: " + code);
    mail.send(msg);
  }

  @PostMapping("/public/reset")
  public void reset(@RequestBody Map<String, String> m) throws Exception {
    var id = db.queryForObject(
      "select owner from resets where token=? and expires>? for update",
      Long.class,
      digest(field(m, "code")),
      LocalDateTime.now()
    );
    db.update(
      "update users set hash=?,revision=revision+1 where id=?",
      password(field(m, "password")),
      id
    );
    db.update("delete from resets where owner=?", id);
  }

  @PostMapping("/public/register")
  public void register(
    @RequestParam Map<String, String> m,
    @RequestParam(required = false) MultipartFile photo,
    @RequestParam(required = false) MultipartFile certificate
  ) throws IOException {
    String kind = field(m, "kind"),
      email = field(m, "email");
    check(
      Set.of("PATIENT", "DOCTOR").contains(kind) &&
        email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"),
      "Invalid account details"
    );
    db.update(
      "insert into users(name,email,hash,kind,phone,dob,gender,address) values(?,?,?,?,?,?,?,?)",
      field(m, "name"),
      email,
      password(field(m, "password")),
      kind,
      field(m, "phone"),
      kind.equals("PATIENT") ? LocalDate.parse(field(m, "dob")) : null,
      m.get("gender"),
      m.get("address")
    );
    if (kind.equals("DOCTOR")) apply(
      db.queryForObject(
        "select id from users where email=?",
        Long.class,
        email
      ),
      m,
      photo,
      certificate
    );
  }

  void apply(
    long id,
    Map<String, String> m,
    MultipartFile photo,
    MultipartFile certificate
  ) throws IOException {
    check(
      photo != null &&
        certificate != null &&
        !photo.isEmpty() &&
        !certificate.isEmpty(),
      "Upload a photo and certificate"
    );
    byte[] pic = photo.getBytes(),
      pdf = certificate.getBytes();
    check(
      pic.length > 8 &&
        ((pic[0] == -1 && pic[1] == -40 && pic[2] == -1) ||
          (pic[0] == -119 && pic[1] == 80 && pic[2] == 78 && pic[3] == 71)) &&
        pdf.length > 5 &&
        new String(pdf, 0, 5).equals("%PDF-"),
      "Use PNG or JPEG and a PDF certificate"
    );
    field(m, "address");
    db.update(
      "insert into doctors(id,specialty,qualification,experience,registration,fee,about,photo,certificate) values(?,?,?,?,?,?,?,?,?)",
      id,
      field(m, "specialty"),
      field(m, "qualification"),
      number(m, "experience", 0, 80),
      field(m, "registration"),
      number(m, "fee", 1, 100000),
      field(m, "about"),
      pic,
      pdf
    );
    db.update(
      "insert into notices(owner,message) select id,'New doctor application' from users where kind='ADMIN'"
    );
  }

  @PostMapping("/reapply")
  public void reapply(
    @RequestParam Map<String, String> m,
    @RequestParam MultipartFile photo,
    @RequestParam MultipartFile certificate
  ) throws IOException {
    long id = user("DOCTOR");
    check(
      db.update("delete from doctors where id=? and approval='REJECTED'", id) ==
        1,
      "Only rejected applications can be resubmitted"
    );
    db.update(
      "update users set name=?,phone=?,address=? where id=?",
      field(m, "name"),
      field(m, "phone"),
      field(m, "address"),
      id
    );
    apply(id, m, photo, certificate);
  }

  static final String PROFILE =
    "select id,name,email,kind,phone,dob,gender,address,active from users ";
  static final String DOC =
    "select id,specialty,qualification,experience,registration,fee,about,approval,reason,weekdays,opens,closes,pause,resume_at,duration,holidays from doctors ";
  static final String LIVE =
    " from doctors d join users u on d.id=u.id where u.active and d.approval='APPROVED' ";

  @GetMapping("/public/catalog")
  public Object catalog() {
    return Map.of(
      "specialties",
      db.queryForList(
        "select title from specialties order by title",
        String.class
      ),
      "doctors",
      db.queryForList(
        "select d.id,u.name,u.address,d.specialty,d.qualification,d.experience,d.fee,d.about,d.weekdays,d.photo is not null as portrait" +
          LIVE +
          "order by d.id"
      )
    );
  }

  @GetMapping("/public/photo/{id}")
  public ResponseEntity<byte[]> photo(@PathVariable long id) {
    byte[] pic = db.queryForObject(
      "select d.photo" + LIVE + "and d.id=? and d.photo is not null",
      byte[].class,
      id
    );
    return ResponseEntity.ok()
      .contentType(pic[0] == -1 ? MediaType.IMAGE_JPEG : MediaType.IMAGE_PNG)
      .body(pic);
  }

  @GetMapping("/certificate/{id}")
  public ResponseEntity<byte[]> certificate(@PathVariable long id) {
    user("ADMIN");
    return ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=certificate.pdf")
      .contentType(MediaType.APPLICATION_OCTET_STREAM)
      .body(
        db.queryForObject(
          "select certificate from doctors where id=?",
          byte[].class,
          id
        )
      );
  }

  @GetMapping("/me")
  public Object me() {
    long id = user();
    var u = db.queryForMap(PROFILE + "where id=?", id);
    String kind = (String) u.get("kind");
    if (kind.equals("DOCTOR")) u.putAll(db.queryForMap(DOC + "where id=?", id));
    if (kind.equals("ADMIN")) {
      u.put(
        "accounts",
        db.queryForList(PROFILE + "where kind<>'ADMIN' order by id desc")
      );
      u.put("applications", db.queryForList(DOC + "order by id desc"));
    }
    u.put(
      "notices",
      db.queryForList(
        "select message,created from notices where owner=? order by id desc limit 50",
        id
      )
    );
    String sql =
      "select a.id,a.patient,a.doctor,a.begins,a.ends,a.status,a.fee,a.paid,p.name patientName,d.name doctorName,p.phone patientPhone,d.address clinic from appointments a join users p on p.id=a.patient join users d on d.id=a.doctor ";
    u.put(
      "bookings",
      db.queryForList(
        sql +
          switch (kind) {
            case "PATIENT" -> "where patient=" + id;
            case "DOCTOR" -> "where doctor=" + id;
            default -> "";
          } +
          " order by begins desc"
      )
    );
    return u;
  }

  @PostMapping("/profile")
  public void profile(@RequestBody Map<String, String> m) {
    long id = user();
    db.update(
      "update users set name=?,phone=?,address=? where id=? and kind<>'DOCTOR'",
      field(m, "name"),
      field(m, "phone"),
      m.get("address"),
      id
    );
    db.update(
      "update users set phone=?,address=? where id=? and kind='DOCTOR'",
      field(m, "phone"),
      m.get("address"),
      id
    );
    if (m.containsKey("fee")) db.update(
      "update doctors set about=?,fee=? where id=?",
      field(m, "about"),
      number(m, "fee", 1, 100000),
      id
    );
  }

  @PostMapping("/admin/specialties")
  public void specialty(@RequestBody Map<String, String> m) {
    user("ADMIN");
    db.update("insert into specialties values(?)", field(m, "title"));
  }

  @PostMapping("/admin/{id}/{action}")
  public void admin(
    @PathVariable long id,
    @PathVariable String action,
    @RequestBody Map<String, String> m
  ) {
    user("ADMIN");
    switch (action) {
      case "APPROVED", "REJECTED" -> {
        String reason = action.equals("REJECTED") ? field(m, "reason") : "";
        check(
          db.update(
            "update doctors set approval=?,reason=? where id=? and approval='PENDING'",
            action,
            reason,
            id
          ) == 1,
          "Application already reviewed"
        );
        notifyUser(id, "Application " + action + " " + reason);
      }
      case "suspend", "activate" -> {
        check(
          db.update(
            "update users set active=?,revision=revision+1 where id=? and kind<>'ADMIN'",
            action.equals("activate"),
            id
          ) == 1,
          "Invalid account"
        );
        notifyUser(id, "Account status updated by administrator");
      }
      default -> throw new Problem("Invalid action");
    }
  }

  @PostMapping("/schedule")
  public void schedule(@RequestBody Map<String, String> m) {
    long id = user("DOCTOR");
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

  record Slot(LocalDateTime start, LocalDateTime end, int fee) {}

  @GetMapping("/public/slots/{id}")
  public List<Slot> slots(@PathVariable long id) {
    return available(id, 0);
  }

  List<Slot> available(long id, long skip) {
    var d = db.queryForMap("select d.weekdays,d.opens,d.closes,d.pause,d.resume_at,d.duration,d.holidays,d.fee" + LIVE + "and d.id=?", id);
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
            .noneMatch(s -> start.isBefore(s.end) && end.isAfter(s.start))
        ) out.add(new Slot(start, end, (int) d.get("fee")));
      }
    }
    return out;
  }

  @PostMapping("/book")
  public void book(@RequestBody Map<String, String> m) {
    long patient = user("PATIENT"),
      doctor = Long.parseLong(field(m, "doctor")),
      old = Long.parseLong(m.getOrDefault("old", "0"));
    db.queryForObject(
      "select id from doctors where id=? for update",
      Long.class,
      doctor
    );
    db.queryForObject(
      "select id from users where id=? for update",
      Long.class,
      patient
    );
    if (old != 0) check(
      db.update(
        "update appointments set status='CANCELLED' where id=? and doctor=? and patient=? and reserved is not null and begins>?",
        old,
        doctor,
        patient,
        LocalDateTime.now()
      ) == 1,
      "Cannot reschedule"
    );
    var start = LocalDateTime.parse(field(m, "start"));
    var slot = available(doctor, 0)
      .stream()
      .filter(s -> s.start.equals(start))
      .findFirst()
      .orElseThrow(() ->
        new Problem("Slot unavailable. Refresh and try another time.")
      );
    check(
      db.queryForObject(
        "select count(*) from appointments where patient=? and reserved is not null and begins<? and ends>?",
        Integer.class,
        patient,
        slot.end,
        start
      ) == 0,
      "You already have an appointment at this time."
    );
    db.update(
      "insert into appointments(patient,doctor,begins,ends,fee) values(?,?,?,?,?)",
      patient,
      doctor,
      start,
      slot.end,
      slot.fee
    );
    String msg =
      (old == 0 ? "New request" : "Rescheduled request") +
      " for " +
      start.toString().replace('T', ' ');
    notifyUser(doctor, msg);
    notifyUser(patient, msg);
  }

  @PostMapping("/appointments/{id}/{action}")
  public void transition(@PathVariable long id, @PathVariable String action) {
    long uid = user();
    var a = db.queryForMap(
      "select * from appointments where id=? for update",
      id
    );
    boolean doctor = Objects.equals(a.get("doctor"), uid),
      patient = Objects.equals(a.get("patient"), uid);
    String status = (String) a.get("status");
    boolean future = db
      .queryForObject(
        "select begins from appointments where id=?",
        LocalDateTime.class,
        id
      )
      .isAfter(LocalDateTime.now());
    boolean allowed = switch (action) {
      case "CANCELLED" -> {
        if (!doctor && !patient) user("ADMIN");
        yield a.get("reserved") != null && (future || !patient);
      }
      case "CONFIRMED" -> doctor && future && status.equals("PENDING");
      case "REJECTED" -> doctor && status.equals("PENDING");
      case "COMPLETED", "NO_SHOW" -> doctor &&
        !future &&
        status.equals("CONFIRMED");
      case "PAID" -> doctor &&
        status.equals("COMPLETED") &&
        !Boolean.TRUE.equals(a.get("paid"));
      default -> false;
    };
    check(allowed, "This change is unavailable. Refresh the dashboard.");
    if (action.equals("PAID")) db.update(
      "update appointments set paid=true where id=?",
      id
    );
    else db.update("update appointments set status=? where id=?", action, id);
    String msg = "Appointment #" + id + " · " + action;
    notifyUser(a.get("patient"), msg);
    notifyUser(a.get("doctor"), msg);
  }
}
