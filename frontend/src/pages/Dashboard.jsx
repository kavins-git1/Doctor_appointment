import React from "react";
import Accounts from "../features/admin/Accounts.jsx";
import Visits from "../features/appointments/Visits.jsx";
import Schedule from "../features/doctor/Schedule.jsx";
import ApplicationStatus from "../features/doctor/ApplicationStatus.jsx";
import Specialties from "../features/admin/Specialties.jsx";
import Profile from "../features/account/Profile.jsx";
import Notifications from "../features/account/Notifications.jsx";
import Overview from "../features/dashboard/Overview.jsx";

export default function Dashboard(ctx) {
  const { me: account, arg, run, refresh } = ctx;
  const admin = account.kind === "ADMIN",
    doctor = account.kind === "DOCTOR",
    patient = account.kind === "PATIENT";
  const bookings = account.bookings;
  const tabs = {
    ...(!patient && { overview: "Dashboard" }),
    visits: patient ? "My appointments" : "Appointments",
    ...(admin && {
      requests: "Doctor requests",
      doctors: "Doctors",
      patients: "Patients",
      specialties: "Specialities",
    }),
    ...(doctor && { patients: "My patients", schedule: "Availability" }),
    ...(!patient && { payments: "Payments" }),
    notifications: "Notifications",
    profile: "My profile",
  };
  const tab = arg || (patient ? "visits" : "overview");
  const paid = bookings.filter((x) => x.paid || x.paymentStatus === "REVIEW");
  const patients = [...new Map(bookings.map((a) => [a.patient, a])).values()];
  const requests =
    account.applications?.filter((d) => d.approval === "PENDING") || [];
  if (doctor && account.approval !== "APPROVED")
    return <ApplicationStatus {...ctx} />;
  return (
    <>
      <div className="row justify-between">
        <h2>{account.name}</h2>
        <button className="outline" onClick={() => run(refresh)}>
          Refresh
        </button>
      </div>
      <div className="split">
        <aside>
          {Object.entries(tabs).map(([k, s]) => (
            <a
              key={k}
              className={tab === k ? "active" : ""}
              href={"#panel/" + k}
            >
              {s}
            </a>
          ))}
        </aside>
        <section>
          <h2>{tabs[tab]}</h2>
          {tab === "payments" &&
            admin &&
            account.paymentReviews?.map((item) => (
              <article key={item.payment_id}>
                Refund review · #{item.appointment_id} · {item.reason} ·{" "}
                {item.payment_id}
              </article>
            ))}
          {tab === "overview" && (
            <Overview {...ctx} patients={patients} requests={requests} />
          )}
          {["overview", "visits", "payments"].includes(tab) && (
            <Visits
              {...ctx}
              tab={tab}
              list={
                tab === "payments"
                  ? paid
                  : tab === "overview"
                    ? bookings
                        .filter(
                          (a) =>
                            ["PENDING", "CONFIRMED"].includes(a.status) &&
                            new Date(a.begins + "+05:30") > new Date(),
                        )
                        .reverse()
                        .slice(0, 6)
                    : bookings
              }
            />
          )}
          {tab === "patients" &&
            doctor &&
            patients.map((a) => (
              <article key={a.patient}>
                {a.patientName} · {a.patientPhone}
              </article>
            ))}
          {admin && ["requests", "doctors", "patients"].includes(tab) && (
            <Accounts {...ctx} tab={tab} requests={requests} />
          )}
          {tab === "schedule" && doctor && <Schedule {...ctx} />}
          {tab === "specialties" && admin && <Specialties {...ctx} />}
          {tab === "notifications" && (
            <Notifications notices={account.notices} />
          )}
          {tab === "profile" && <Profile {...ctx} doctor={doctor} />}
        </section>
      </div>
    </>
  );
}
