/* Generato in parte dalla build: versione ed elenco dei file li scrive vite.config.ts. */
const CACHE = "compagno-__VERSIONE__";
const FILE = [/*__FILE__*/];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(FILE.map((f) => new Request(f, { cache: "reload" })))));
});
self.addEventListener("activate", (e) => {
  e.waitUntil(caches.keys().then((k) => Promise.all(k.filter((n) => n.startsWith("compagno-") && n !== CACHE).map((n) => caches.delete(n)))).then(() => self.clients.claim()));
});
self.addEventListener("message", (e) => { if (e.data === "aggiorna") self.skipWaiting(); });
self.addEventListener("fetch", (e) => {
  const u = new URL(e.request.url);
  if (e.request.method !== "GET" || u.origin !== location.origin) return;
  // ignoreVary: script e stili chiedono con Origin, la copia è stata presa senza. Il file è lo stesso.
  e.respondWith(
    caches.open(CACHE).then(async (c) => (await c.match(e.request.mode === "navigate" ? "./" : e.request, { ignoreSearch: true, ignoreVary: true })) ?? fetch(e.request)),
  );
});
