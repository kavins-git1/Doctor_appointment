import React from "react";
import Field from "../components/Field.jsx";
import ApplicationFields from "../features/doctor/ApplicationFields.jsx";
import { api } from "../api/client.js";
import { go } from "../utils/navigation.js";
import { readFormData } from "../utils/forms.js";

export default function Auth({
  view,
  arg,
  run,
  post,
  catalog,
  refresh,
  toast,
}) {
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
    const form = readFormData(e),
      data = Object.fromEntries(form);
    run(async () => {
      if (register) {
        form.set("kind", doctor ? "DOCTOR" : "PATIENT");
        if (doctor)
          return post(
            "/public/register",
            form,
            "login",
            "Application submitted. Sign in to check status.",
          );
        await api.post("/public/register", form);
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
      const { email, password } = data;
      let res;
      try {
        res = (await api.post("/public/login", { email, password })).data;
      } catch (error) {
        if (!register) throw error;
        go("login");
        return toast("Account created. Automatic sign-in failed. Please sign in.");
      }
      if (admin && res.kind !== "ADMIN")
        return toast("Use the patient or doctor sign in.");
      sessionStorage.token = res.token;
      await refresh();
      go((res.kind === "PATIENT" && sessionStorage.next) || "panel");
      delete sessionStorage.next;
      if (register) toast("Account created. You're signed in.");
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
