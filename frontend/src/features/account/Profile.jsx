import React from "react";
import Field from "../../components/Field.jsx";
import { readForm } from "../../utils/forms.js";

export default function Profile({ me: m, doctor, run, post }) {
  return (
    <form
      onSubmit={(e) => {
        const data = readForm(e);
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
  );
}
