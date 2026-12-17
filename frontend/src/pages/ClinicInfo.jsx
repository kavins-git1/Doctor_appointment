import React from "react";
import { assets as img } from "../../assets/assets_frontend/assets.js";

export default function ClinicInfo({ about }) {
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
