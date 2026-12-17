export const money = (n) => "₹" + Number(n).toLocaleString("en-IN");
export const date = (s, time = true) =>
  new Date(s).toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    ...(time ? { hour: "numeric", minute: "2-digit" } : {}),
    timeZone: "Asia/Kolkata",
  });
export const clock = (s) =>
  new Date(s).toLocaleTimeString("en-IN", {
    hour: "numeric",
    minute: "2-digit",
  });
export const title = (s) => s.replaceAll("_", " ").toLowerCase();
