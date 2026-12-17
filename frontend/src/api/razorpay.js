import { api } from "./client.js";

let loading;
function loadCheckout() {
  if (window.Razorpay) return Promise.resolve();
  if (!loading)
    loading = new Promise((resolve, reject) => {
      const script = document.createElement("script");
      function fail() {
        clearTimeout(timer);
        script.remove();
        reject(new Error("Checkout unavailable"));
      }
      const timer = setTimeout(fail, 15000);
      script.src = "https://checkout.razorpay.com/v1/checkout.js";
      script.async = true;
      script.onload = () => {
        clearTimeout(timer);
        if (window.Razorpay) resolve();
        else fail();
      };
      script.onerror = fail;
      document.head.append(script);
    }).catch((error) => {
      loading = undefined;
      throw error;
    });
  return loading;
}

export function openCheckout(order) {
  return new Promise((resolve) => {
    let failed = false;
    const checkout = new window.Razorpay({
      key: order.key,
      amount: order.amount,
      currency: order.currency,
      order_id: order.orderId,
      name: "Prescripto",
      description: "Test payment",
      theme: { color: "#5f6fff" },
      retry: { enabled: false },
      handler: (response) => resolve({ response }),
      modal: { ondismiss: () => resolve({ failed }) },
    });
    checkout.on("payment.failed", () => {
      failed = true;
      resolve({ failed: true });
    });
    checkout.open();
  });
}

export async function payForVisit(id, { refresh, toast }) {
  let message;
  let verifying = false;
  try {
    const { data: order } = await api.post("/payments/" + id + "/order");
    if (!order.key.startsWith("rzp_test_")) throw new Error("Test mode only");
    await loadCheckout();
    if (Date.now() >= Date.parse(order.expiresAt + "+05:30")) {
      message = "Hold expired. Select a new slot.";
    } else {
      const result = await openCheckout(order);
      if (result.response) {
        verifying = true;
        const { data } = await api.post(
          "/payments/" + id + "/verify",
          result.response,
        );
        message =
          {
            CAPTURED: "Payment received. Awaiting doctor approval.",
            REFUND_PENDING: "Full test refund pending.",
            REFUNDED: "Full test refund processed.",
            REVIEW: "Payment requires refund review. Contact support.",
            EXPIRED: "Hold expired.",
            FAILED: "Payment failed. Retry before the hold ends.",
          }[data.status] ||
          "Waiting for payment capture. Check My appointments.";
      } else
        message = result.failed
          ? "Payment failed. Retry before the hold ends."
          : "Checkout closed. Resume payment from My appointments.";
    }
  } catch (error) {
    message =
      error.response?.data?.message ||
      (verifying
        ? "Verification incomplete. Check My appointments before retrying."
        : "Checkout unavailable. Retry from My appointments before the hold ends.");
  }
  await refresh();
  toast(message);
}
