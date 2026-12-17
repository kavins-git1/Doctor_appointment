import { api } from "../api/client.js";
import DoctorCards from "../components/DoctorCards.jsx";
import React, { useState, useEffect } from "react";
import { assets as img } from "../../assets/assets_frontend/assets.js";
import { page, go } from "../utils/navigation.js";
import { payForVisit } from "../api/razorpay.js";
import { money, clock } from "../utils/format.js";
import { photo } from "../utils/doctorPhoto.js";

export default function Booking({
  catalog,
  arg,
  old,
  me,
  run,
  toast,
  refresh,
  error,
}) {
  const online = !old && catalog.onlinePayments;
  const [slots, set] = useState(null),
    [day, choose] = useState(""),
    [time, pick] = useState("");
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
        <p>Next 14 days · India time (IST)</p>
        <p>
          {online
            ? `Razorpay Test Mode · No real charge. Pay within ${catalog.holdMinutes} minutes or before the slot starts, whichever comes first. The doctor then reviews your request. If declined, you'll receive a full test refund.`
            : old
              ? "Pay at the clinic · Rescheduling requires doctor approval."
              : "Online test payments are unavailable. Pay at the clinic after doctor approval."}
        </p>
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
                  const { data } = await api.post("/book", {
                    doctor: arg,
                    start: time,
                    old: old || 0,
                    method: online ? "RAZORPAY" : "CLINIC",
                  });
                  if (data.online) {
                    await payForVisit(data.id, { refresh, toast });
                  } else {
                    await refresh();
                    toast("Request sent for doctor approval");
                  }
                  go("panel/visits");
                } finally {
                  load();
                }
              })
            }
          >
            {old
              ? "Reschedule"
              : online
                ? "Reserve and pay · Test mode"
                : "Book appointment"}
          </button>
        ) : (
          <p>Booking requires a patient account.</p>
        )}
      </section>
      <h2>Related doctors</h2>
      <DoctorCards
        list={catalog.doctors.filter(
          (x) => x.id != arg && x.specialty === d.specialty,
        )}
      />
    </>
  );
}
