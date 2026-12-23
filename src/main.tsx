import { createRoot } from "react-dom/client";
import "@fontsource/jacquard-24/latin-400.css";
import "./ui/stile.css";
import { avvia } from "./deposito/negozio.ts";
import { App } from "./ui/App.tsx";
import { sorveglia } from "./ui/griglia.ts";
import { annuncia } from "./ui/versione.ts";

const radice = document.getElementById("radice")!;
sorveglia(document.body); // anche le finestre, che stanno fuori dalla radice
createRoot(radice).render(<App />);
void avvia();

if (import.meta.env.PROD && "serviceWorker" in navigator) {
  let ricarica = !!navigator.serviceWorker.controller;
  navigator.serviceWorker.addEventListener("controllerchange", () => { if (ricarica) location.reload(); ricarica = true; });
  void navigator.serviceWorker.register("./sw.js").then((r) => {
    const avvisa = (w: ServiceWorker | null) => { if (w && navigator.serviceWorker.controller) annuncia(w); };
    avvisa(r.waiting);
    r.addEventListener("updatefound", () => { const w = r.installing; w?.addEventListener("statechange", () => { if (w.state === "installed") avvisa(w); }); });
    // Su un tablet l'app resta aperta per settimane: quando torna in primo piano si guarda se c'è di nuovo.
    document.addEventListener("visibilitychange", () => { if (!document.hidden) r.update().catch(() => { /* senza rete: alla prossima */ }); });
  }).catch(() => { /* senza service worker l'app funziona, ma solo con la rete */ });
}
