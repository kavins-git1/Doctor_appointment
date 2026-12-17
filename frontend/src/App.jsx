import React from "react";
import Home from "./pages/Home.jsx";
import DoctorDirectory from "./pages/DoctorDirectory.jsx";
import Booking from "./pages/Booking.jsx";
import ClinicInfo from "./pages/ClinicInfo.jsx";
import Auth from "./pages/Auth.jsx";
import Header from "./layout/Header.jsx";
import Footer from "./layout/Footer.jsx";
import Dashboard from "./pages/Dashboard.jsx";
import { useAppSession } from "./hooks/useAppSession.js";

export default function App() {
  const { route, busy, note, menu, setMenu, logout, ...ctx } = useAppSession();
  const { me, view } = ctx;
  return (
    <>
      <div className="wrap">
        <Header {...{ me, view, menu, setMenu, logout }} />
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
              <DoctorDirectory {...ctx} />
            ) : view === "doctor" ? (
              <Booking {...ctx} />
            ) : ["about", "contact"].includes(view) ? (
              <ClinicInfo about={view === "about"} />
            ) : view === "panel" && me ? (
              <Dashboard {...ctx} />
            ) : (
              <Auth {...ctx} />
            )}
          </fieldset>
        </main>
        <Footer />
      </div>
    </>
  );
}
