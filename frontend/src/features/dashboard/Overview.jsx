import React from "react";
import { money, date } from "../../utils/format.js";

export default function Overview({ me: account, catalog, patients, requests }) {
  const admin = account.kind === "ADMIN";
  const bookings = account.bookings;
  const total = bookings
    .filter((x) => x.paid && ["CLINIC", "CAPTURED"].includes(x.paymentStatus))
    .reduce((v, x) => v + x.fee, 0);
  const accounts = account.accounts || [];
  return (
    <>
      <div className="stats">
        {Object.entries({
          "Payments received": money(total),
          Patients: admin
            ? accounts.filter((u) => u.kind === "PATIENT").length
            : patients.length,
          Appointments: bookings.length,
          Pending: bookings.filter((a) => a.status === "PENDING").length,
          ...(admin
            ? {
                "Approved doctors": catalog.doctors.length,
                "Doctor requests": requests.length,
              }
            : {
                Today: bookings.filter(
                  (a) => date(a.begins, false) === date(Date.now(), false),
                ).length,
              }),
        }).map(([k, v]) => (
          <article key={k}>
            {k}
            <h2>{v}</h2>
          </article>
        ))}
      </div>
      <h3>Upcoming appointments</h3>
    </>
  );
}
