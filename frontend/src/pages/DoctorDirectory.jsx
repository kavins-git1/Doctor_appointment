import DoctorCards from "../components/DoctorCards.jsx";
import React, { useState } from "react";

export default function DoctorDirectory({ arg, catalog }) {
  const [q, set] = useState(""),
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
        <DoctorCards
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
