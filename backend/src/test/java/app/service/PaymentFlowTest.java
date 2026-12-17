package app.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import app.integration.RazorpayGateway;
import com.fasterxml.jackson.databind.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
  properties = {
    "spring.datasource.url=${PAYMENT_TEST_DB_URL}",
    "RAZORPAY_KEY_ID=rzp_test_example",
    "RAZORPAY_KEY_SECRET=test-only-secret",
    "RAZORPAY_WEBHOOK_SECRET=test-only-webhook",
    "PAYMENT_HOLD_MINUTES=7",
    "payments.refund-delay-ms=3600000",
  }
)
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(
  named = "PAYMENT_TEST_DB_URL",
  matches = "jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/prescripto_payment_test([?].*)?"
)
class PaymentFlowTest {

  @Autowired
  JdbcTemplate db;

  @Autowired
  MockMvc mvc;

  @Autowired
  ObjectMapper json;

  @MockitoBean
  RazorpayGateway gateway;

  @Autowired
  RefundWorker refunds;

  @Autowired
  PaymentHolds holds;

  long doctor;
  String patient, other, doctorToken, order, payment, slot;
  final String suffix = UUID.randomUUID().toString().replace("-", "");
  String hash;

  @BeforeEach
  void setup() throws Exception {
    assertEquals(
      "prescripto_payment_test",
      db.queryForObject("select database()", String.class)
    );
    hash = new BCryptPasswordEncoder(4).encode("example-password");
    patient = account("p", "PATIENT");
    other = account("q", "PATIENT");
    doctorToken = account("d", "DOCTOR");
    doctor = db.queryForObject(
      "select id from users where email=?",
      Long.class,
      "d" + suffix + "@example.test"
    );
    db.update(
      "insert into doctors(id,specialty,fee,approval,weekdays) values(?,'Dermatologist',500,'APPROVED','1234567')",
      doctor
    );
    slot = LocalDate.now().plusDays(2) + "T09:00:00";
    order = "order_" + suffix;
    payment = "pay_" + suffix;
    when(gateway.create(50000)).thenReturn(order);
  }

  @Test
  void dashboardScopesBookingsToThePatientAndDoctor() throws Exception {
    long id = reserve();
    for (String token : List.of(patient, doctorToken, other)) {
      var bookings = ok(
        mvc
          .perform(get("/api/me").header("Authorization", "Bearer " + token))
          .andReturn()
          .getResponse()
      ).get("bookings");
      if (token.equals(other)) assertTrue(bookings.isEmpty());
      else {
        assertEquals(1, bookings.size());
        assertEquals(id, bookings.get(0).get("id").asLong());
      }
    }
  }

  @Test
  void publicHealthAndCatalogAreAvailable() throws Exception {
    var health = ok(
      mvc.perform(get("/api/public/health")).andReturn().getResponse()
    );
    assertEquals(1, health.path("ready").asInt());
    var catalog = ok(
      mvc.perform(get("/api/public/catalog")).andReturn().getResponse()
    );
    assertTrue(catalog.path("onlinePayments").asBoolean());
    assertFalse(catalog.path("doctors").isEmpty());
  }

  String account(String prefix, String kind) throws Exception {
    var email = prefix + suffix + "@example.test";
    db.update(
      "insert into users(name,email,hash,kind) values('QA',?,?,?)",
      email,
      hash,
      kind
    );
    return ok(
      request(
        "/public/login",
        null,
        Map.of("email", email, "password", "example-password")
      )
    )
      .get("token")
      .asText();
  }

  MockHttpServletResponse request(
    String path,
    String token,
    Object data
  ) throws Exception {
    var req = post("/api" + path)
      .contentType("application/json")
      .content(json.writeValueAsBytes(data));
    if (token != null) req.header("Authorization", "Bearer " + token);
    return mvc.perform(req).andReturn().getResponse();
  }

  JsonNode ok(MockHttpServletResponse r) throws Exception {
    assertEquals(200, r.getStatus(), r.getContentAsString());
    return json.readTree(r.getContentAsByteArray());
  }

  MockHttpServletResponse book(String token) throws Exception {
    return request(
      "/book",
      token,
      Map.of("doctor", doctor, "start", slot, "amount", 1, "method", "RAZORPAY")
    );
  }

  long reserve() throws Exception {
    long id = ok(book(patient)).get("id").asLong();
    var checkout = ok(request("/payments/" + id + "/order", patient, Map.of()));
    assertEquals(50000, checkout.get("amount").asLong());
    assertEquals(order, checkout.get("orderId").asText());
    assertTrue(
      LocalDateTime.parse(checkout.get("expiresAt").asText()).isAfter(
        LocalDateTime.now().plusMinutes(6)
      )
    );
    return id;
  }

  String sign(String secret, byte[] raw) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(
      new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")
    );
    return HexFormat.of().formatHex(mac.doFinal(raw));
  }

  MockHttpServletResponse callback(long id, String token) throws Exception {
    return request(
      "/payments/" + id + "/verify",
      token,
      Map.of(
        "razorpay_order_id",
        order,
        "razorpay_payment_id",
        payment,
        "razorpay_signature",
        sign(
          "test-only-secret",
          (order + "|" + payment).getBytes(StandardCharsets.UTF_8)
        )
      )
    );
  }

  void response(String status) {
    when(gateway.fetch(payment)).thenReturn(
      json.valueToTree(
        Map.of(
          "id",
          payment,
          "order_id",
          order,
          "status",
          status,
          "amount",
          50000,
          "currency",
          "INR",
          "captured",
          status.equals("captured")
        )
      )
    );
  }

  MockHttpServletResponse webhook(
    String event,
    boolean valid
  ) throws Exception {
    var raw = json.writeValueAsBytes(
      Map.of(
        "event",
        event,
        "payload",
        Map.of(
          "payment",
          Map.of("entity", Map.of("id", payment, "order_id", order))
        )
      )
    );
    return mvc
      .perform(
        post("/api/public/razorpay/webhook")
          .contentType("application/json")
          .content(raw)
          .header("X-Razorpay-Event-Id", suffix + event.replace(".", "_"))
          .header(
            "X-Razorpay-Signature",
            sign(valid ? "test-only-webhook" : "wrong", raw)
          )
      )
      .andReturn()
      .getResponse();
  }

  void state(long id, String expected) {
    assertEquals(
      expected,
      db.queryForObject(
        "select concat(status,'/',payment_status) from appointments where id=?",
        String.class,
        id
      )
    );
  }

  @Test
  void captureAndDuplicateDelivery() throws Exception {
    long id = reserve();
    assertEquals(
      400,
      request(
        "/appointments/" + id + "/CONFIRMED",
        doctorToken,
        Map.of()
      ).getStatus()
    );
    response("authorized");
    ok(callback(id, patient));
    state(id, "PENDING/AUTHORIZED");
    response("captured");
    ok(callback(id, patient));
    ok(callback(id, patient));
    ok(webhook("payment.captured", true));
    ok(webhook("payment.captured", true));
    state(id, "PENDING/CAPTURED");
    db.update(
      "update appointments set hold_until=now()-interval 1 minute where id=?",
      id
    );
    holds.expire();
    state(id, "PENDING/CAPTURED");
    ok(request("/appointments/" + id + "/CONFIRMED", doctorToken, Map.of()));
    state(id, "CONFIRMED/CAPTURED");
    assertEquals(
      2,
      db.queryForObject(
        "select count(*) from notices where message=?",
        Integer.class,
        "Appointment #" + id + " paid. Awaiting doctor approval."
      )
    );
    ok(request("/appointments/" + id + "/CANCELLED", patient, Map.of()));
    state(id, "CANCELLED/REVIEW");
    ok(callback(id, patient));
    state(id, "CANCELLED/REVIEW");
  }

  @Test
  void closedThenFailedThenRetry() throws Exception {
    long id = reserve();
    // Dismissal sends no success callback.
    state(id, "PENDING/PENDING");
    response("failed");
    ok(webhook("payment.failed", true));
    state(id, "PENDING/FAILED");
    db.update("update doctors set fee=700 where id=?", doctor);
    var retry = ok(request("/payments/" + id + "/order", patient, Map.of()));
    assertEquals(order, retry.get("orderId").asText());
    assertEquals(50000, retry.get("amount").asInt());
    verify(gateway, times(1)).create(50000);
    payment += "retry";
    response("captured");
    ok(webhook("payment.captured", true));
    ok(callback(id, patient));
    state(id, "PENDING/CAPTURED");
  }

  @Test
  void rejectionRefund() throws Exception {
    long id = reserve();
    response("captured");
    ok(callback(id, patient));
    String path = "/appointments/" + id + "/REJECTED";
    assertEquals(400, request(path, patient, Map.of()).getStatus());
    ok(request(path, doctorToken, Map.of()));
    state(id, "REJECTED/REFUND_PENDING");
    assertEquals(400, request(path, doctorToken, Map.of()).getStatus());
    var refund = json
      .createObjectNode()
      .put("id", "rfnd_" + suffix)
      .put("payment_id", payment)
      .put("amount", 50000)
      .put("currency", "INR")
      .put("status", "pending");
    when(gateway.refund(payment, 50000, null)).thenReturn(refund);
    refunds.poll();
    state(id, "REJECTED/REFUND_PENDING");
    db.update("update appointments set refund_due=now() where id=?", id);
    when(gateway.refund(payment, 50000, "rfnd_" + suffix)).thenReturn(
      refund.put("status", "processed")
    );
    refunds.poll();
    refunds.poll();
    ok(callback(id, patient));
    state(id, "REJECTED/REFUNDED");
    verify(gateway, times(1)).refund(payment, 50000, null);
  }

  @Test
  void failedRefundNeedsReview() throws Exception {
    long id = reserve();
    response("captured");
    ok(callback(id, patient));
    ok(request("/appointments/" + id + "/REJECTED", doctorToken, Map.of()));
    when(gateway.refund(payment, 50000, null)).thenReturn(
      json
        .createObjectNode()
        .put("id", "rfnd_" + suffix)
        .put("payment_id", payment)
        .put("amount", 50000)
        .put("currency", "INR")
        .put("status", "failed")
    );
    refunds.poll();
    state(id, "REJECTED/REVIEW");
  }

  @Test
  void expiryAndReassignment() throws Exception {
    long id = reserve();
    db.update(
      "update appointments set hold_until=? where id=?",
      LocalDateTime.now().minusMinutes(1),
      id
    );
    assertEquals(
      400,
      request("/payments/" + id + "/order", patient, Map.of()).getStatus()
    );
    long next = ok(book(other)).get("id").asLong();
    state(id, "EXPIRED/EXPIRED");
    response("captured");
    ok(webhook("payment.captured", true));
    ok(callback(id, patient));
    state(id, "EXPIRED/REVIEW");
    state(next, "PENDING/PENDING");
    assertEquals(
      1,
      db.queryForObject(
        "select count(*) from payment_reviews where appointment_id=?",
        Integer.class,
        id
      )
    );
  }

  @Test
  void concurrentReservation() throws Exception {
    var start = new CountDownLatch(1);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var first = pool.submit(() -> {
        start.await();
        return book(patient).getStatus();
      });
      var second = pool.submit(() -> {
        start.await();
        return book(other).getStatus();
      });
      start.countDown();
      var codes = new ArrayList<>(List.of(first.get(), second.get()));
      Collections.sort(codes);
      assertEquals(List.of(200, 400), codes);
    }
  }

  @Test
  void rejectsUntrustedRequests() throws Exception {
    long id = reserve();
    assertEquals(400, callback(id, other).getStatus());
    assertEquals(400, webhook("payment.captured", false).getStatus());
    assertEquals(
      400,
      request(
        "/payments/" + id + "/verify",
        patient,
        Map.of(
          "razorpay_order_id",
          order,
          "razorpay_payment_id",
          payment,
          "razorpay_signature",
          "wrong"
        )
      ).getStatus()
    );
    verify(gateway, never()).fetch(anyString());
    for (String field : List.of(
      "id",
      "order_id",
      "amount",
      "currency",
      "captured"
    )) {
      var data = json
        .createObjectNode()
        .put("id", payment)
        .put("order_id", order)
        .put("amount", 50000)
        .put("currency", "INR")
        .put("status", "captured")
        .put("captured", true);
      data.put(field, "wrong");
      when(gateway.fetch(payment)).thenReturn(data);
      assertEquals(400, callback(id, patient).getStatus());
    }
    state(id, "PENDING/PENDING");
  }
}
