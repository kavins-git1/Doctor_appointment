import React from "react";
import {
  assets as img,
  specialityData as types,
} from "../../assets/assets_frontend/assets.js";
import DoctorCards from "../components/DoctorCards.jsx";

export default function Home({ catalog }) {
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
        <h2>Our Doctors</h2>
        <p>Explore our approved doctors.</p>
        <DoctorCards list={catalog.doctors} />
        <a className="pill soft" href="#doctors">
          Search and filter doctors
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
