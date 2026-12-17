import React from "react";
import { assets as img } from "../../assets/assets_frontend/assets.js";

export default function Header({ me, view, menu, setMenu, logout }) {
  return (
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
            <button className="plain" onClick={logout}>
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
  );
}
