import React from "react";
import Field from "../../components/Field.jsx";
import { readForm } from "../../utils/forms.js";

export default function Specialties({ catalog, run, post }) {
  return (
    <form
      onSubmit={(e) => {
        const data = readForm(e);
        e.target.reset();
        run(() => post("/admin/specialties", data));
      }}
    >
      <p>{catalog.specialties.join(" · ")}</p>
      <Field name="title" label="New speciality" />
      <button>Add speciality</button>
    </form>
  );
}
