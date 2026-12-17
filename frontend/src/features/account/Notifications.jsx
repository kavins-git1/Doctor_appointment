import React from "react";
import { date } from "../../utils/format.js";

export default function Notifications({ notices }) {
  return notices.length ? (
    notices.map((n, i) => (
      <article key={i}>
        {n.message}
        <p>{date(n.created)}</p>
      </article>
    ))
  ) : (
    <p>No notifications.</p>
  );
}
