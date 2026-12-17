import React from "react";
import { api } from "../../api/client.js";
import { money } from "../../utils/format.js";

export default function Accounts({ tab, me, requests, run, post }) {
  const rows = me.accounts.filter((u) =>
    tab === "requests"
      ? requests.some((d) => d.id === u.id)
      : u.kind === (tab === "patients" ? "PATIENT" : "DOCTOR"),
  );
  function act(id, action) {
    const reason = action === "REJECTED" ? prompt("Reason for rejection") : "";
    if (action === "REJECTED" ? !reason : !confirm(action + " this account?"))
      return;
    run(() => post("/admin/" + id + "/" + action, { reason }));
  }
  return rows.length ? (
    rows.map((u) => {
      const d = me.applications.find((d) => d.id === u.id);
      return (
        <article key={u.id}>
          <h3>{u.name}</h3>
          <p>
            {u.email} · {u.phone}
          </p>
          {d && (
            <>
              <p>
                {d.specialty} · {d.qualification} · {d.experience} years ·{" "}
                {d.registration} · {d.approval}
              </p>
              <p>
                {u.address} · {money(d.fee)}
              </p>
              <p>{d.about}</p>
            </>
          )}
          <div className="row">
            {tab === "requests" ? (
              <>
                <button
                  className="outline"
                  onClick={() =>
                    run(async () => {
                      const r = await api.get("/certificate/" + u.id, {
                        responseType: "blob",
                      });
                      const a = document.createElement("a");
                      a.href = URL.createObjectURL(r.data);
                      a.download = "certificate-" + u.id + ".pdf";
                      a.click();
                      setTimeout(() => URL.revokeObjectURL(a.href), 5000);
                    })
                  }
                >
                  Download certificate
                </button>
                <button onClick={() => act(u.id, "APPROVED")}>Approve</button>
                <button
                  className="outline"
                  onClick={() => act(u.id, "REJECTED")}
                >
                  Reject
                </button>
              </>
            ) : (
              <button
                className="outline"
                onClick={() => act(u.id, u.active ? "suspend" : "activate")}
              >
                {u.active ? "Suspend" : "Reactivate"}
              </button>
            )}
          </div>
        </article>
      );
    })
  ) : (
    <p>Nothing to review.</p>
  );
}
