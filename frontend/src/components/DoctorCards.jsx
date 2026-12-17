import React from "react";
import { money } from "../utils/format.js";
import { photo } from "../utils/doctorPhoto.js";

export default function DoctorCards({ list }) {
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
