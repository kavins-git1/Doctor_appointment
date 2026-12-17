import assert from "node:assert/strict";
const url = new URL(process.argv[2] || "http://127.0.0.1:8080");
async function get(path, status = 200) {
  const target = new URL(path, url);
  assert.equal(target.origin, url.origin);
  const response = await fetch(target, {redirect:"error", signal:AbortSignal.timeout(10000)});
  assert.equal(response.status, status, path + " returned " + response.status);
  return response;
}
const page = await get("/");
assert.match(page.headers.get("content-security-policy") || "", /frame-ancestors 'none'/);
const html = await page.text();
assert.match(html, /Prescripto/);
const files = Array.from(html.matchAll(/(?:src|href)="(\/assets\/[^"]+\.(?:css|js))"/g),m=>m[1]);
assert.ok(files.some(f=>f.endsWith(".js")) && files.some(f=>f.endsWith(".css")));
for (const file of files) {
  const asset = await get(file);
  assert.match(asset.headers.get("content-type"), file.endsWith(".js") ? /javascript/ : /text\/css/);
  assert.ok((await asset.arrayBuffer()).byteLength>1000);
}
assert.equal((await (await get("/api/public/health")).json()).ready,1);
const catalog = await (await get("/api/public/catalog")).json();
assert.ok(catalog.specialties.length && Array.isArray(catalog.doctors));
await get("/api/me",401);
console.log("PASS frontend, assets, response headers, database readiness, catalogue and private route");
