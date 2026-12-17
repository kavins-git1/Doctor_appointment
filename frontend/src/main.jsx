import React, { useState as state, useEffect } from "react";
import { createRoot } from "react-dom/client";
import axios from "axios";
import {
  assets as img,
  doctors as samples,
  specialityData as types,
} from "../assets/assets_frontend/assets.js";
import "@fontsource/outfit/400.css";
import "@fontsource/outfit/500.css";
import "@fontsource/outfit/600.css";
import "./style.css";
const api = axios.create({ baseURL: "/api" });
api.interceptors.request.use((c) => {
  if (sessionStorage.token && !c.url.startsWith("/public/"))
    c.headers.Authorization = "Bearer " + sessionStorage.token;
  return c;
});
const go = (p) => (location.hash = "#" + p);
const page = () => location.hash.slice(1) || "home";
const fm = (e) => {
  e.preventDefault();
  return new FormData(e.currentTarget);
};
const obj = (e) => Object.fromEntries(fm(e));
const money = (n) => "₹" + Number(n).toLocaleString("en-IN");
const date = (s, time = true) =>
  new Date(s).toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    ...(time ? { hour: "numeric", minute: "2-digit" } : {}),
    timeZone: "Asia/Kolkata",
  });
const clock = (s) =>
  new Date(s).toLocaleTimeString("en-IN", {
    hour: "numeric",
    minute: "2-digit",
  });
const title = (s) => s.replaceAll("_", " ").toLowerCase();
let timer;
function App() {
  const [route, setRoute] = state(page),
    [me, setMe] = state(null),
    [catalog, setCatalog] = state({ doctors: [], specialties: [] }),
    [note, setNote] = state(""),
    [busy, setBusy] = state(false),
    [menu, setMenu] = state(false);
  const [view, arg, old] = route.split("/");
  function toast(s) {
    setNote(s);
    clearTimeout(timer);
    timer = setTimeout(() => setNote(""), 5000);
  }
  function clear() {
    delete sessionStorage.token;
    delete sessionStorage.next;
    setMe(null);
    go("login");
  }
  function error(e) {
    if (
      e.response?.status === 401 ||
      e.response?.data?.message?.includes("Session expired")
    )
      clear();
    toast(
      e.response?.data?.message ||
        "Request failed. Check your connection or file size.",
    );
  }
  async function refresh() {
    const token = sessionStorage.token;
    const [c, u] = await Promise.all([
      api.get("/public/catalog"),
      token ? api.get("/me") : null,
    ]);
    if (token === sessionStorage.token) {
      setCatalog(c.data);
      setMe(u?.data || null);
    }
  }
  async function run(fn) {
    if (busy) return;
    setBusy(true);
    try {
      await fn();
    } catch (e) {
      error(e);
    } finally {
      setBusy(false);
    }
  }
  async function post(url, data = {}, dest, msg = "Changes saved") {
    await api.post(url, data);
    await refresh();
    if (dest) go(dest);
    toast(msg);
  }
  useEffect(() => {
    const change = () => {
      setRoute(page());
      setMenu(false);
      window.scrollTo(0, 0);
    };
    window.addEventListener("hashchange", change);
    refresh().catch(error);
    const id = setInterval(() => {
      if (!document.hidden && sessionStorage.token) refresh().catch(error);
    }, 30000);
    return () => {
      clearInterval(id);
      window.removeEventListener("hashchange", change);
    };
  }, []);
  const ctx = { me, catalog, run, post, error, toast, refresh, view, arg, old };
  return (
    <>
      <div className="wrap">
        <header>
          <a href="#home">
            <img className="logo" src={img.logo} alt="Prescripto" />
          </a>
          <nav className={menu ? "open" : ""}>
            {Object.entries({
              home: "Home",
              doctors: "All doctors",
              about: "About",
              contact: "Contact",
            }).map(([p, t]) => (
              <a key={p} className={p === view ? "current" : ""} href={"#" + p}>
                {t}
              </a>
            ))}
          </nav>
          <div className="flex items-center gap-3">
            {me ? (
              <>
                <a className="pill" href="#panel">
                  {me.kind === "PATIENT" ? "My appointments" : "Dashboard"}
                </a>
                <button
                  className="plain"
                  onClick={() =>
                    run(async () => {
                      try {
                        await api.post("/logout");
                      } finally {
                        clear();
                      }
                    })
                  }
                >
                  Sign out
                </button>
              </>
            ) : (
              <>
                <a className="signin" href="#login">
                  Sign in
                </a>
                <a className="pill" href="#register">
                  Create account
                </a>
              </>
            )}
            <button
              className="hamb plain"
              aria-label="Menu"
              onClick={() => setMenu(!menu)}
            >
              ☰
            </button>
          </div>
        </header>
        {note && (
          <div role="status" className="toast">
            {note}
          </div>
        )}
        <main key={route}>
          <fieldset disabled={busy}>
            {view === "home" ? (
              <Home {...ctx} />
            ) : view === "doctors" ? (
              <Directory {...ctx} />
            ) : view === "doctor" ? (
              <Booking {...ctx} />
            ) : ["about", "contact"].includes(view) ? (
              <Info about={view === "about"} />
            ) : view === "panel" && me ? (
              <Panel {...ctx} />
            ) : (
              <Auth {...ctx} />
            )}
          </fieldset>
        </main>
        <footer>
          <div>
            <img src={img.logo} alt="Prescripto" className="logo" />
            <p>
              Find a doctor, request a time and manage your visits in one place.
            </p>
          </div>
          <div>
            <b>Explore</b>
            <a href="#doctors">All doctors</a>
            <a href="#about">About us</a>
            <a href="#contact">Contact us</a>
          </div>
          <div>
            <b>Accounts</b>
            <a href="#login">Sign in</a>
            <a href="#register/doctor">Join as a doctor</a>
            <a href="#admin">Admin login</a>
          </div>
        </footer>
      </div>
    </>
  );
}
function Home({ catalog }) {
  return (
    <>
      <section className="hero">
        <div>
          <h1>
            Book Appointment
            <br />
            With Trusted Doctors
          </h1>
          <div className="flex gap-4 items-center my-6">
            <img width="112" src={img.group_profiles} alt="" />
            <span>
              Browse our doctors and find a time
              <br /> that works for you.
            </span>
          </div>
          <a href="#doctors" className="pill white">
            Book appointment　→
          </a>
        </div>
        <img src={img.header_img} alt="Medical team" />
      </section>
      <section className="center">
        <h2>Find by Speciality</h2>
        <p>Choose a speciality to explore doctors and available times.</p>
        <div className="types">
          {types.map((t) => (
            <a
              key={t.speciality}
              href={"#doctors/" + encodeURIComponent(t.speciality)}
            >
              <img src={t.image} alt="" />
              {t.speciality}
            </a>
          ))}
        </div>
      </section>
      <section className="center">
        <h2>Top Doctors to Book</h2>
        <p>Explore our approved doctors.</p>
        <Cards list={catalog.doctors.slice(0, 10)} />
        <a className="pill soft" href="#doctors">
          View all doctors
        </a>
      </section>
      <section className="hero bottom">
        <div>
          <h2>Ready for your next visit?</h2>
          <a className="pill white" href="#doctors">
            Find a doctor →
          </a>
        </div>
        <img src={img.appointment_img} alt="Doctor" />
      </section>
    </>
  );
}
function photo(d) {
  return d.portrait
    ? "/api/public/photo/" + d.id
    : samples.find((s) => s.name === d.name)?.image || img.profile_pic;
}
function Cards({ list }) {
  return list.length ? (
    <div className="cards">
      {list.map((d) => (
        <a key={d.id} href={"#doctor/" + d.id} className="card">
          <img src={photo(d)} alt={d.name} />
          <div>
            <small>
              {d.weekdays ? "● Schedule published" : "Schedule pending"}
            </small>
            <h3>{d.name}</h3>
            {d.specialty} · {money(d.fee)}
          </div>
        </a>
      ))}
    </div>
  ) : (
    <p className="empty">
      No matching doctors yet. Try another speciality or check back later.
    </p>
  );
}
function Directory({ arg, catalog }) {
  const [q, set] = state(""),
    filter = decodeURIComponent(arg || "");
  return (
    <>
      <h2>All doctors</h2>
      <input
        type="search"
        placeholder="Search by name, speciality or location"
        aria-label="Search doctors"
        value={q}
        onChange={(e) => set(e.target.value)}
      />
      <div className="split">
        <aside>
          {["", ...catalog.specialties].map((s) => (
            <a
              className={filter === s ? "active" : ""}
              key={s}
              href={"#doctors/" + encodeURIComponent(s)}
            >
              {s || "All specialities"}
            </a>
          ))}
        </aside>
        <Cards
          list={catalog.doctors.filter(
            (d) =>
              (!filter || d.specialty === filter) &&
              [d.name, d.specialty, d.address]
                .join(" ")
                .toLowerCase()
                .includes(q.toLowerCase()),
          )}
        />
      </div>
    </>
  );
}
function Booking({ catalog, arg, old, me, run, post, error }) {
  const [slots, set] = state(null),
    [day, choose] = state(""),
    [time, pick] = state("");
  const d = catalog.doctors.find((x) => x.id == arg);
  function load() {
    api
      .get("/public/slots/" + arg)
      .then((r) => {
        set(r.data);
        choose(r.data[0]?.start.slice(0, 10));
        pick("");
      })
      .catch(error);
  }
  useEffect(load, [arg]);
  if (!d)
    return (
      <p>
        Doctor unavailable. <a href="#doctors">Browse doctors</a>
      </p>
    );
  const days = [...new Set(slots?.map((s) => s.start.slice(0, 10)))];
  return (
    <>
      <div className="detail">
        <img src={photo(d)} alt={d.name} />
        <article>
          <h2>
            {d.name}{" "}
            <img
              width="22"
              className="inline"
              src={img.verified_icon}
              alt="Verified"
            />
          </h2>
          {d.qualification} · {d.specialty} · {d.experience} years
          <h3 className="mt-5">About</h3>
          <p>{d.about}</p>
          <p>{d.address}</p>Appointment fee <b>{money(d.fee)}</b>
        </article>
      </div>
      <section className="times">
        <h3>Booking slots</h3>
        <p>Next 14 days · India time (IST) · Pay at the clinic</p>
        {slots?.length === 0 && <p>No open slots available.</p>}
        <div className="days">
          {days.map((s) => {
            const dt = new Date(s + "T12:00:00");
            return (
              <button
                className={s === day ? "" : "outline"}
                key={s}
                onClick={() => {
                  choose(s);
                  pick("");
                }}
              >
                {dt.toLocaleDateString("en-IN", { weekday: "short" })}
                <br />
                {dt.getDate()}
              </button>
            );
          })}
        </div>
        <div className="row">
          {slots
            ?.filter((s) => s.start.startsWith(day))
            .map(({ start }) => (
              <button
                key={start}
                className={time === start ? "" : "outline"}
                onClick={() => pick(start)}
              >
                {clock(start)}
              </button>
            ))}
        </div>
        {!me ? (
          <a
            className="pill"
            onClick={() => (sessionStorage.next = page())}
            href="#login"
          >
            Sign in to book
          </a>
        ) : me.kind === "PATIENT" ? (
          <button
            disabled={!time}
            onClick={() =>
              run(async () => {
                try {
                  await post(
                    "/book",
                    { doctor: arg, start: time, old: old || 0 },
                    "panel",
                    "Request sent for doctor approval",
                  );
                } finally {
                  load();
                }
              })
            }
          >
            {old ? "Reschedule" : "Book appointment"}
          </button>
        ) : (
          <p>Booking requires a patient account.</p>
        )}
      </section>
      <h2>Related doctors</h2>
      <Cards
        list={catalog.doctors.filter(
          (x) => x.id != arg && x.specialty === d.specialty,
        )}
      />
    </>
  );
}
function Info({ about }) {
  const email = import.meta.env.VITE_CONTACT_EMAIL;
  return (
    <div className="detail info">
      <img src={about ? img.about_image : img.contact_image} alt="Clinic" />
      <article>
        <h2>{about ? "About Prescripto" : "Contact us"}</h2>
        {about ? (
          <>
            <p>
              Prescripto connects patients with doctors by speciality and
              clinic. Doctors publish their own hours and review each
              appointment request.
            </p>
            <p>
              Track confirmation in My appointments and pay at the clinic after
              your visit.
            </p>
            <a href="#doctors" className="pill">
              Browse doctors
            </a>
          </>
        ) : (
          <>
            <p>
              For changes to an upcoming visit, open My appointments. You can
              cancel or request a different time before the visit starts.
            </p>
            {email && <a href={"mailto:" + email}>{email}</a>}
            <a className="pill" href="#panel">
              My account
            </a>
          </>
        )}
      </article>
    </div>
  );
}

function Field({ name, label = name, type = "text", value, ...props }) {
  return (
    <label>
      {label}
      <input
        name={name}
        type={type}
        defaultValue={value ?? ""}
        required
        {...props}
      />
    </label>
  );
}
function ApplicationFields({ catalog, me = {} }) {
  return (
    <>
      <Field
        name="address"
        label="Clinic name and address"
        value={me.address}
      />
      <label>
        Speciality
        <select name="specialty" defaultValue={me.specialty} required>
          {catalog.specialties.map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      </label>
      <Field name="qualification" value={me.qualification} />
      <Field
        name="experience"
        label="Years of experience"
        type="number"
        min="0"
        max="80"
        value={me.experience}
      />
      <Field
        name="registration"
        label="Medical registration number"
        value={me.registration}
      />
      <Field
        name="fee"
        label="Consultation fee (₹)"
        type="number"
        min="1"
        value={me.fee}
      />
      <label>
        About
        <textarea required name="about" defaultValue={me.about} />
      </label>
      <Field
        name="photo"
        label="Portrait (JPEG or PNG, up to 2 MB)"
        type="file"
        accept="image/png,image/jpeg"
      />
      <Field
        name="certificate"
        label="Certificate (PDF, up to 2 MB)"
        type="file"
        accept=".pdf"
      />
    </>
  );
}
function Auth({ view, arg, run, post, catalog, refresh, toast }) {
  const register = view === "register",
    doctor = arg === "doctor",
    forgot = view === "forgot",
    reset = view === "reset",
    admin = view === "admin";
  const heading = register
    ? "Create account"
    : forgot
      ? "Recover access"
      : reset
        ? "Set password"
        : admin
          ? "Admin login"
          : "Sign in";
  function submit(e) {
    const form = fm(e),
      data = Object.fromEntries(form);
    run(async () => {
      if (register) {
        form.set("kind", doctor ? "DOCTOR" : "PATIENT");
        return post(
          "/public/register",
          form,
          "login",
          doctor
            ? "Application submitted. Sign in to check status."
            : "Account created. Sign in to continue.",
        );
      }
      if (forgot)
        return post(
          "/public/forgot",
          data,
          "reset",
          "If registered, check your email for a code.",
        );
      if (reset)
        return post("/public/reset", data, "login", "Password changed");
      const res = (await api.post("/public/login", data)).data;
      if (admin && res.kind !== "ADMIN")
        return toast("Use the patient or doctor sign in.");
      sessionStorage.token = res.token;
      await refresh();
      go((res.kind === "PATIENT" && sessionStorage.next) || "panel");
      delete sessionStorage.next;
    });
  }
  return (
    <form className={"box auth " + (doctor ? "wide" : "")} onSubmit={submit}>
      <h2>{heading}</h2>
      {register && (
        <div className="row">
          <a className={"pill " + (doctor ? "soft" : "")} href="#register">
            Patient
          </a>
          <a
            className={"pill " + (!doctor ? "soft" : "")}
            href="#register/doctor"
          >
            Doctor
          </a>
        </div>
      )}
      {register && (
        <>
          <Field name="name" label="Full name" />
          <Field name="phone" type="tel" />
        </>
      )}
      {reset ? (
        <Field name="code" label="Email reset code" />
      ) : (
        <Field name="email" type="email" />
      )}
      {!forgot && (
        <Field
          name="password"
          type="password"
          minLength={10}
          label={register || reset ? "Password (10+ characters)" : "Password"}
        />
      )}
      {register &&
        (doctor ? (
          <ApplicationFields catalog={catalog} />
        ) : (
          <>
            <Field
              name="dob"
              type="date"
              label="Date of birth"
              max={new Date().toISOString().slice(0, 10)}
            />
            <Field name="gender" required={false} label="Gender (optional)" />
          </>
        ))}
      <button>{doctor ? "Submit application" : heading}</button>
      {register || forgot || reset ? (
        <a href="#login">Back to sign in</a>
      ) : (
        <>
          <a href="#forgot">Forgot password?</a>
          {!admin && <a href="#register">New here? Create an account</a>}
        </>
      )}
    </form>
  );
}
function Panel(ctx) {
  const { me: m, arg, run, post, catalog, refresh } = ctx;
  const admin = m.kind === "ADMIN",
    doctor = m.kind === "DOCTOR",
    patient = m.kind === "PATIENT";
  const b = m.bookings;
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
  const total = b.filter((x) => x.paid).reduce((v, x) => v + x.fee, 0);
  const paid = b.filter((x) => x.paid);
  const patients = [...new Map(b.map((a) => [a.patient, a])).values()];
  const accounts = m.accounts || [];
  const requests =
    m.applications?.filter((d) => d.approval === "PENDING") || [];
  if (doctor && m.approval !== "APPROVED")
    return (
      <article className="auth wide">
        <h2>Application · {title(m.approval)}</h2>
        {m.approval === "REJECTED" ? (
          <form
            onSubmit={(e) => {
              const data = fm(e);
              run(() =>
                post("/reapply", data, "panel", "Application resubmitted"),
              );
            }}
          >
            <p>{m.reason}</p>
            <Field name="name" value={m.name} />
            <Field name="phone" value={m.phone} />
            <ApplicationFields catalog={catalog} me={m} />
            <button>Resubmit</button>
          </form>
        ) : (
          <p>
            Your documents are awaiting administrator review. Your dashboard
            will unlock after approval.
          </p>
        )}
      </article>
    );
  return (
    <>
      <div className="row justify-between">
        <h2>{m.name}</h2>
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
          {tab === "overview" && (
            <>
              <div className="stats">
                {Object.entries({
                  "Payments received": money(total),
                  Patients: admin
                    ? accounts.filter((u) => u.kind === "PATIENT").length
                    : patients.length,
                  Appointments: b.length,
                  Pending: b.filter((a) => a.status === "PENDING").length,
                  ...(admin
                    ? {
                        "Approved doctors": catalog.doctors.length,
                        "Doctor requests": requests.length,
                      }
                    : {
                        Today: b.filter(
                          (a) =>
                            date(a.begins, false) === date(Date.now(), false),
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
          )}
          {["overview", "visits", "payments"].includes(tab) && (
            <Visits
              {...ctx}
              tab={tab}
              list={
                tab === "payments"
                  ? paid
                  : tab === "overview"
                    ? b
                        .filter(
                          (a) =>
                            ["PENDING", "CONFIRMED"].includes(a.status) &&
                            new Date(a.begins + "+05:30") > new Date(),
                        )
                        .reverse()
                        .slice(0, 6)
                    : b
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
          {tab === "specialties" && admin && (
            <form
              onSubmit={(e) => {
                const data = obj(e);
                e.target.reset();
                run(() => post("/admin/specialties", data));
              }}
            >
              <p>{catalog.specialties.join(" · ")}</p>
              <Field name="title" label="New speciality" />
              <button>Add speciality</button>
            </form>
          )}
          {tab === "notifications" &&
            (m.notices.length ? (
              m.notices.map((n, i) => (
                <article key={i}>
                  {n.message}
                  <p>{date(n.created)}</p>
                </article>
              ))
            ) : (
              <p>No notifications.</p>
            ))}
          {tab === "profile" && (
            <form
              onSubmit={(e) => {
                const data = obj(e);
                run(() => post("/profile", data));
              }}
            >
              <p>
                {m.email} · {m.kind}
              </p>
              <Field name="name" readOnly={doctor} value={m.name} />
              <Field name="phone" value={m.phone} />
              <Field name="address" required={doctor} value={m.address} />
              {doctor && (
                <>
                  <Field type="number" name="fee" value={m.fee} />
                  <label>
                    About
                    <textarea name="about" defaultValue={m.about} required />
                  </label>
                </>
              )}
              <button>Save profile</button>
            </form>
          )}
        </section>
      </div>
    </>
  );
}
function Accounts({ tab, me, requests, run, post }) {
  const rows = me.accounts.filter((u) =>
    tab === "requests"
      ? requests.some((d) => d.id === u.id)
      : u.kind === (tab === "patients" ? "PATIENT" : "DOCTOR"),
  );
  function act(id, action) {
    const reason = action === "REJECTED" ? prompt("Reason for rejection") : "";
    if (action === "REJECTED" ? !reason : !confirm(action + " this account?"))
      return;
    run(() => post("/admin/" + id + "/" + action, { reason }));
  }
  return rows.length ? (
    rows.map((u) => {
      const d = me.applications.find((d) => d.id === u.id);
      return (
        <article key={u.id}>
          <h3>{u.name}</h3>
          <p>
            {u.email} · {u.phone}
          </p>
          {d && (
            <>
              <p>
                {d.specialty} · {d.qualification} · {d.experience} years ·{" "}
                {d.registration} · {d.approval}
              </p>
              <p>
                {u.address} · {money(d.fee)}
              </p>
              <p>{d.about}</p>
            </>
          )}
          <div className="row">
            {tab === "requests" ? (
              <>
                <button
                  className="outline"
                  onClick={() =>
                    run(async () => {
                      const r = await api.get("/certificate/" + u.id, {
                        responseType: "blob",
                      });
                      const a = document.createElement("a");
                      a.href = URL.createObjectURL(r.data);
                      a.download = "certificate-" + u.id + ".pdf";
                      a.click();
                      setTimeout(() => URL.revokeObjectURL(a.href), 5000);
                    })
                  }
                >
                  Download certificate
                </button>
                <button onClick={() => act(u.id, "APPROVED")}>Approve</button>
                <button
                  className="outline"
                  onClick={() => act(u.id, "REJECTED")}
                >
                  Reject
                </button>
              </>
            ) : (
              <button
                className="outline"
                onClick={() => act(u.id, u.active ? "suspend" : "activate")}
              >
                {u.active ? "Suspend" : "Reactivate"}
              </button>
            )}
          </div>
        </article>
      );
    })
  ) : (
    <p>Nothing to review.</p>
  );
}
function Visits({ me, list, tab, run, post }) {
  const [filter, set] = state("");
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
            "NO_SHOW",
            "COMPLETED",
          ].map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      )}
      {!rows.length && <p>No appointments to show.</p>}
      {rows.map((a) => {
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
              {a.paid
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
            <div className="row">
              {doctor && pending && (
                <>
                  {future && action("CONFIRMED", "Accept")}
                  {action("REJECTED", "Reject")}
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
              {(pending || confirmed) && future && patient && (
                <a className="pill" href={"#doctor/" + a.doctor + "/" + a.id}>
                  Reschedule
                </a>
              )}
              {(pending || confirmed) &&
                (future || !patient) &&
                action("CANCELLED", "Cancel")}
            </div>
          </article>
        );
      })}
    </>
  );
}
function Schedule({ me, run, post }) {
  const times = {
    opens: "Opens",
    closes: "Closes",
    pause: "Break starts",
    resume_at: "Break ends",
  };
  function submit(e) {
    const f = fm(e),
      data = Object.fromEntries(f);
    data.weekdays = f.getAll("weekdays").join("");
    for (const key in times) {
      const [h, m] = data[key].split(":");
      data[key] = 60 * h + Number(m);
    }
    run(() => post("/schedule", data));
  }
  return (
    <form onSubmit={submit}>
      <p>
        All times in IST. Clear all weekdays to pause new bookings. Existing
        visits are unchanged.
      </p>
      <div className="row">
        {["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((s, i) => (
          <label key={s}>
            {s}
            <input
              type="checkbox"
              name="weekdays"
              value={i + 1}
              defaultChecked={me.weekdays.includes(i + 1)}
            />
          </label>
        ))}
      </div>
      <div className="grid grid-cols-2 gap-4">
        {Object.entries(times).map(([k, t]) => (
          <Field
            key={k}
            label={t}
            name={k}
            type="time"
            value={new Date(me[k] * 60000).toISOString().slice(11, 16)}
          />
        ))}
      </div>
      <p>Set both break times equal for no break.</p>
      <Field
        name="duration"
        label="Consultation length (minutes)"
        type="number"
        min="10"
        max="180"
        value={me.duration}
      />
      <Field
        name="holidays"
        label="Leave dates (YYYY-MM-DD, comma separated)"
        required={false}
        value={me.holidays}
      />
      <button>Save schedule</button>
    </form>
  );
}
createRoot(document.getElementById("root")).render(<App />);

