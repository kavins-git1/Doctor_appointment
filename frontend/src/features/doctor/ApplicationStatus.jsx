import React from "react";
import Field from "../../components/Field.jsx";
import ApplicationFields from "./ApplicationFields.jsx";
import { readFormData } from "../../utils/forms.js";
import { title } from "../../utils/format.js";

export default function ApplicationStatus({ me: m, catalog, run, post }) {
  return (
    <article className="auth wide">
      <h2>Application · {title(m.approval)}</h2>
      {m.approval === "REJECTED" ? (
        <form
          onSubmit={(e) => {
            const data = readFormData(e);
            run(() =>
              post("/reapply", data, "panel", "Application resubmitted"),
            );
          }}
        >
          <p>{m.reason}</p>
          <Field name="name" value={m.name} />
          <Field name="phone" value={m.phone} />
          <ApplicationFields catalog={catalog} me={m} />
          <button>Resubmit</button>
        </form>
      ) : (
        <p>
          Your documents are awaiting administrator review. Your dashboard will
          unlock after approval.
        </p>
      )}
    </article>
  );
}
