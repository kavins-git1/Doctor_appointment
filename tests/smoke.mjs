import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { randomUUID } from "node:crypto";
const base = process.env.TEST_API || "http://127.0.0.1:8080/api";
assert.match(base, /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?\/api$/);
async function call(path, token, data, fail = false) {
  const headers = token ? { Authorization: "Bearer " + token } : {};
  let body = data;
  if (data && !(data instanceof FormData)) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(data);
  }
  const r = await fetch(base + path, {
    method: data ? "POST" : "GET",
    headers,
    body,
  });
  const txt = await r.text();
  if (fail) {
    assert.ok([400, 401, 403, 409].includes(r.status), path + " " + r.status);
    return;
  }
  assert.ok(r.ok, path + " " + r.status + " " + txt);
  return txt && JSON.parse(txt);
}
const login = async (email, password) =>
  (await call("/public/login", null, { email, password })).token;
const admin = await login(process.env.ADMIN_EMAIL, process.env.ADMIN_PASSWORD);
async function create(kind) {
  const email = randomUUID() + "@example.test",
    password = randomUUID();
  const f = new FormData();
  for (const [key, value] of Object.entries({
    kind,
    email,
    password,
    name: "Test " + kind,
    phone: "0000000000",
    dob: "1999-01-01",
    address: "Test clinic",
    specialty: "Dermatologist",
    qualification: "MBBS",
    experience: "4",
    registration: randomUUID(),
    fee: "500",
    about: "Test only",
  }))
    f.append(key, value);
  if (kind === "DOCTOR") {
    f.append(
      "photo",
      new Blob([readFileSync("frontend/assets/assets_frontend/doc1.png")]),
      "pic.png",
    );
    f.append("certificate", new Blob(["%PDF-test"]), "test.pdf");
  }
  await call("/public/register", null, f);
  return login(email, password);
}
const d = await create("DOCTOR"),
  p = await create("PATIENT"),
  q = await create("PATIENT");
const me = (t) => call("/me", t);
const doctor = (await me(d)).id;
const approve = "/admin/" + doctor + "/APPROVED";
const catalog = async () => (await call("/public/catalog")).doctors;
const listed = async () => (await catalog()).some((entry) => entry.id === doctor);
await call("/me", undefined, undefined, true);
await call("/certificate/" + doctor, p, undefined, true);
assert.equal(await listed(), false);
await call(approve, p, {}, true);
assert.equal((await me(d)).approval, "PENDING");
await call(approve, admin, {});
assert.equal(await listed(), true);
await call("/schedule", d, {
  opens: 480,
  closes: 1020,
  duration: 30,
  pause: 720,
  resume_at: 780,
  weekdays: "1234567",
});
const slots = await call("/public/slots/" + doctor);
assert.ok(slots.length > 6);
assert.ok(slots.every((s) => !s.start.includes("T12:")));
const start = slots[5].start;
const results = await Promise.allSettled(
  [p, q].map((t) => call("/book", t, { doctor, start })),
);
assert.equal(results.filter((r) => r.status === "fulfilled").length, 1);
const owner = results[0].status === "fulfilled" ? p : q;
const a = (await me(d)).bookings[0];
const other = owner === p ? q : p;
assert.equal((await me(other)).bookings.length, 0);
await call("/appointments/" + a.id + "/CANCELLED", other, {}, true);
const available = async (time) =>
  (await call("/public/slots/" + doctor)).some((s) => s.start === time);
assert.equal(await available(start), false);
await call("/appointments/" + a.id + "/CONFIRMED", owner, {}, true);
await call("/appointments/" + a.id + "/CONFIRMED", d, {});
assert.equal((await me(owner)).bookings[0].status, "CONFIRMED");
await call("/book", owner, { doctor, start: slots[6].start, old: a.id });
const next = (await me(owner)).bookings.find((b) => b.status === "PENDING");
assert.equal(await available(start), true);
assert.equal(await available(slots[6].start), false);
await call("/appointments/" + next.id + "/CANCELLED", owner, {});
assert.equal(await available(slots[6].start), true);
await call("/appointments/" + next.id + "/CONFIRMED", d, {}, true);
await call("/admin/" + doctor + "/suspend", admin, {});
assert.equal(await listed(), false);
await call("/me", d, undefined, true);
await call("/logout", owner, {});
await call("/me", owner, undefined, true);
console.log(
  "PASS registration, roles, approval, concurrent booking, confirmation, reschedule, cancellation, suspension and logout",
);

