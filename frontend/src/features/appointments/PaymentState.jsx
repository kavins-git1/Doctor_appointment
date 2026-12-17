import React, { useEffect, useState } from "react";
import { payForVisit } from "../../api/razorpay.js";

export default function PaymentState({
  visit,
  patient,
  catalog,
  run,
  refresh,
  toast,
}) {
  const { id, paymentStatus: status, holdUntil } = visit;
  const deadline = Date.parse(holdUntil + "+05:30");
  const [now, setNow] = useState(Date.now);
  const pending = visit.status === "PENDING";
  useEffect(() => {
    if (!pending || status === "CAPTURED") return;
    const interval = setInterval(() => {
      const time = Date.now();
      setNow(time);
      if (time >= deadline) clearInterval(interval);
    }, 1000);
    return () => clearInterval(interval);
  }, [deadline, pending, status]);
  if (status === "REFUND_PENDING") return <p role="status">Full test refund pending</p>;
  if (status === "REFUNDED") return <p role="status">Full test refund processed</p>;
  if (status === "REVIEW")
    return <p role="status">Payment received · Refund review required</p>;
  if (status === "CAPTURED") return (
    <p>Test payment captured{pending && " · Awaiting doctor approval"}</p>
  );
  if (status === "CANCELLED") return <p>Payment cancelled</p>;
  const seconds = Math.max(0, Math.ceil((deadline - now) / 1000));
  if (status === "EXPIRED" || seconds === 0)
    return (
      <p>
        Payment hold expired.{" "}
        {patient && <a href={"#doctor/" + visit.doctor}>Choose another slot</a>}
      </p>
    );
  const label =
    status === "FAILED"
      ? "Payment failed"
      : status === "AUTHORIZED"
        ? "Awaiting capture"
        : "Pending payment";
  return (
    <div>
      <p>
        {label} · Hold ends in {Math.floor(seconds / 60)}:
        {String(seconds % 60).padStart(2, "0")}
      </p>
      {patient &&
        pending &&
        status !== "AUTHORIZED" &&
        (catalog.onlinePayments ? (
          <button
            onClick={() => run(() => payForVisit(id, { refresh, toast }))}
          >
            Retry test payment
          </button>
        ) : (
          <p>Razorpay Test Mode is unavailable. Contact support.</p>
        ))}
    </div>
  );
}
