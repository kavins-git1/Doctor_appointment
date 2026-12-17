import React, { useState } from "react";
import { money, date } from "../../utils/format.js";
import PaymentState from "./PaymentState.jsx";

export default function Visits({
  me,
  list,
  tab,
  run,
  post,
  catalog,
  toast,
  refresh,
}) {
  const [filter, set] = useState("");
  const doctor = me.kind === "DOCTOR",
    patient = me.kind === "PATIENT";
  const rows = list.filter((a) => !filter || a.status === filter);
  return (
    <>
      {tab === "visits" && (
        <select
          aria-label="Filter appointments"
          onChange={(e) => set(e.target.value)}
        >
          <option value="">All statuses</option>
          {[
            "PENDING",
            "CONFIRMED",
            "REJECTED",
            "CANCELLED",
            "EXPIRED",
            "NO_SHOW",
            "COMPLETED",
          ].map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      )}
      {!rows.length && <p>No appointments to show.</p>}
      {rows.map((a) => {
        const online = Boolean(a.holdUntil);
        const pending = a.status === "PENDING",
          confirmed = a.status === "CONFIRMED",
          future = new Date(a.begins + "+05:30") > new Date();
        function action(s, label) {
          return (
            <button
              className={
                ["CANCELLED", "REJECTED", "NO_SHOW"].includes(s)
                  ? "outline"
                  : ""
              }
              onClick={() =>
                confirm(label + " for appointment #" + a.id + "?") &&
                run(() => post("/appointments/" + a.id + "/" + s))
              }
            >
              {label}
            </button>
          );
        }
        return (
          <article key={a.id}>
            <small>
              #{a.id} · {a.status}
              {online
                ? " · RAZORPAY TEST"
                : a.paid
                  ? " · PAID"
                  : ["PENDING", "CONFIRMED", "COMPLETED"].includes(a.status)
                    ? " · PAY AT CLINIC"
                    : ""}
            </small>
            <h3>
              {!patient && a.patientName}
              {me.kind === "ADMIN" ? " → " : ""}
              {!doctor && a.doctorName}
            </h3>
            <p>
              {date(a.begins + "+05:30")} IST · {money(a.fee)} ·{" "}
              {doctor ? a.patientPhone : a.clinic}
            </p>
            {online && (
              <PaymentState
                visit={a}
                {...{ patient, catalog, run, refresh, toast }}
              />
            )}
            <div className="row">
              {doctor && pending && (!online || a.paymentStatus === "CAPTURED") && (
                <>
                  {future && action("CONFIRMED", "Accept")}
                  {action("REJECTED", online ? "Reject and refund" : "Reject")}
                </>
              )}
              {doctor && confirmed && !future && (
                <>
                  {action("COMPLETED", "Complete")}
                  {action("NO_SHOW", "No show")}
                </>
              )}
              {doctor &&
                a.status === "COMPLETED" &&
                !a.paid &&
                action("PAID", "Record payment")}
              {!online && (pending || confirmed) && future && patient && (
                <a className="pill" href={"#doctor/" + a.doctor + "/" + a.id}>
                  Reschedule
                </a>
              )}
              {(pending || confirmed) &&
                !(doctor && pending && online) &&
                (future || !patient) &&
                action(
                  "CANCELLED",
                  a.paymentStatus === "CAPTURED"
                    ? "Cancel and request refund review"
                    : "Cancel",
                )}
            </div>
          </article>
        );
      })}
    </>
  );
}
