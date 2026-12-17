package app.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import app.config.PaymentSettings;
import app.exception.Problem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RazorpayGatewayTest {

  @Test
  void sendsOnlyCheckoutFields() {
    var builder = RestClient.builder();
    var mock = MockRestServiceServer.bindTo(builder).build();
    var gateway = new RazorpayGateway(
      new PaymentSettings("rzp_test_example", "fake", "hook", 10),
      builder
    );
    mock
      .expect(requestTo("https://api.razorpay.com/v1/orders"))
      .andExpect(method(HttpMethod.POST))
      .andExpect(req -> {
        var body = new ObjectMapper().readTree(
          ((MockClientHttpRequest) req).getBodyAsBytes()
        );
        assertEquals(3, body.size());
        assertEquals(50000, body.path("amount").asInt());
        assertEquals("INR", body.path("currency").asText());
        java.util.UUID.fromString(body.path("receipt").asText());
      })
      .andRespond(
        withSuccess(
          """
          {"id":"order_1","amount":50000,"currency":"INR","status":"created"}
          """,
          MediaType.APPLICATION_JSON
        )
      );
    mock
      .expect(requestTo("https://api.razorpay.com/v1/payments/pay_1"))
      .andExpect(method(HttpMethod.GET))
      .andRespond(
        withSuccess("{\"id\":\"pay_1\"}", MediaType.APPLICATION_JSON)
      );
    assertEquals("order_1", gateway.create(50000));
    assertEquals("pay_1", gateway.fetch("pay_1").path("id").asText());
    mock.verify();
  }

  @Test
  void disabledWithoutTestCredentials() {
    for (var settings : java.util.List.of(
      new PaymentSettings("rzp_live_example", "fake", "hook", 10),
      new PaymentSettings("rzp_test_example", "", "hook", 10),
      new PaymentSettings("rzp_test_example", "fake", "", 10),
      new PaymentSettings("", "", "", 10)
    )) {
      assertFalse(settings.enabled());
      assertThrows(Problem.class, settings::requireEnabled);
    }
  }
}
