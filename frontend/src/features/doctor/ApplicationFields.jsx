import React from "react";
import Field from "../../components/Field.jsx";

export default function ApplicationFields({ catalog, me = {} }) {
  return (
    <>
      <Field
        name="address"
        label="Clinic name and address"
        value={me.address}
      />
      <label>
        Speciality
        <select name="specialty" defaultValue={me.specialty} required>
          {catalog.specialties.map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      </label>
      <Field name="qualification" value={me.qualification} />
      <Field
        name="experience"
        label="Years of experience"
        type="number"
        min="0"
        max="80"
        value={me.experience}
      />
      <Field
        name="registration"
        label="Medical registration number"
        value={me.registration}
      />
      <Field
        name="fee"
        label="Consultation fee (₹)"
        type="number"
        min="1"
        value={me.fee}
      />
      <label>
        About
        <textarea required name="about" defaultValue={me.about} />
      </label>
      <Field
        name="photo"
        label="Portrait (JPEG or PNG, up to 2 MB)"
        type="file"
        accept="image/png,image/jpeg"
      />
      <Field
        name="certificate"
        label="Certificate (PDF, up to 2 MB)"
        type="file"
        accept=".pdf"
      />
    </>
  );
}
