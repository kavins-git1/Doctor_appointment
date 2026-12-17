const raw = process.env.RAILWAY_API_ORIGIN?.trim();
if (!raw) throw new Error("Set RAILWAY_API_ORIGIN to your Railway HTTPS service origin in Vercel and redeploy.");
const api = new URL(raw);
if (api.protocol !== "https:" || api.pathname !== "/" || api.username || api.password || api.search || api.hash) {
  throw new Error("Use the HTTPS Railway service URL without a path, query string or credentials.");
}
export const config = {
  framework: "vite",
  buildCommand: "npm run build",
  outputDirectory: "dist",
  rewrites: [{ source: "/api/:path*", destination: api.origin + "/api/:path*" }],
  headers: [{ source: "/(.*)", headers: [
    { key: "X-Content-Type-Options", value: "nosniff" },
    { key: "X-Frame-Options", value: "DENY" },
    { key: "Referrer-Policy", value: "no-referrer" },
    { key: "Content-Security-Policy", value: "default-src 'self'; img-src 'self' data: blob:; object-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'" }
  ]}]
};
