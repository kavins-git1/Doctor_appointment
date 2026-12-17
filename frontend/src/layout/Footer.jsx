import React from "react";
import { assets as img } from "../../assets/assets_frontend/assets.js";

export default function Footer() {
  return (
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
  );
}
