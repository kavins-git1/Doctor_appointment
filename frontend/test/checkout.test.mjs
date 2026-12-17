import test from "node:test";
import assert from "node:assert/strict";
import { api } from "../src/api/client.js";
import { payForVisit } from "../src/api/razorpay.js";

for (const mode of ["closed", "failed", "success", "invalid-key", "expired"]) {
  test("Checkout: " + mode, async (t) => {
    let opened = 0,
      verified = 0,
      refreshed = 0,
      message;
    const result = {
      razorpay_order_id: "order_1",
      razorpay_payment_id: "pay_1",
      razorpay_signature: "test",
    };
    global.window = {
      Razorpay: class {
        constructor(options) {
          this.options = options;
        }
        on(event, cb) {
          assert.equal(event, "payment.failed");
          this.fail = cb;
        }
        open() {
          opened++;
          if (mode === "closed") this.options.modal.ondismiss();
          if (mode === "failed") this.fail();
          if (mode === "success") this.options.handler(result);
        }
      },
    };
    t.after(() => {
      delete global.window;
    });
    t.mock.method(api, "post", async (path, body) => {
      if (path === "/payments/42/order")
        return {
          data: {
            key: mode === "invalid-key" ? "rzp_live_invalid" : "rzp_test_demo",
            orderId: "order_1",
            amount: 50000,
            currency: "INR",
            expiresAt:
              mode === "expired"
                ? "2000-01-01T09:00:00"
                : "2099-01-01T09:00:00",
          },
        };
      assert.equal(path, "/payments/42/verify");
      assert.deepEqual(body, result);
      verified++;
      return { data: { status: "CAPTURED" } };
    });
    await payForVisit(42, {
      refresh: async () => refreshed++,
      toast: (text) => (message = text),
    });
    assert.equal(opened, ["invalid-key", "expired"].includes(mode) ? 0 : 1);
    assert.equal(verified, mode === "success" ? 1 : 0);
    assert.equal(refreshed, 1);
    assert.match(
      message,
      {
        closed: /closed/,
        failed: /failed/,
        success: /Awaiting doctor approval/,
        expired: /expired/,
        "invalid-key": /unavailable/,
      }[mode],
    );
  });
}
