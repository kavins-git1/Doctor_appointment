import React from "react";
import Field from "../../components/Field.jsx";
import { readFormData } from "../../utils/forms.js";

export default function Schedule({ me, run, post }) {
  const times = {
    opens: "Opens",
    closes: "Closes",
    pause: "Break starts",
    resume_at: "Break ends",
  };
  function submit(e) {
    const f = readFormData(e),
      data = Object.fromEntries(f);
    data.weekdays = f.getAll("weekdays").join("");
    for (const key in times) {
      const [h, m] = data[key].split(":");
      data[key] = 60 * h + Number(m);
    }
    run(() => post("/schedule", data));
  }
  return (
    <form onSubmit={submit}>
      <p>
        All times in IST. Clear all weekdays to pause new bookings. Existing
        visits are unchanged.
      </p>
      <div className="row">
        {["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((s, i) => (
          <label key={s}>
            {s}
            <input
              type="checkbox"
              name="weekdays"
              value={i + 1}
              defaultChecked={me.weekdays.includes(i + 1)}
            />
          </label>
        ))}
      </div>
      <div className="grid grid-cols-2 gap-4">
        {Object.entries(times).map(([k, t]) => (
          <Field
            key={k}
            label={t}
            name={k}
            type="time"
            value={new Date(me[k] * 60000).toISOString().slice(11, 16)}
          />
        ))}
      </div>
      <p>Set both break times equal for no break.</p>
      <Field
        name="duration"
        label="Consultation length (minutes)"
        type="number"
        min="10"
        max="180"
        value={me.duration}
      />
      <Field
        name="holidays"
        label="Leave dates (YYYY-MM-DD, comma separated)"
        required={false}
        value={me.holidays}
      />
      <button>Save schedule</button>
    </form>
  );
}
