import { createHash } from "node:crypto";
import { readdirSync, readFileSync, statSync, writeFileSync } from "node:fs";
import { join, relative } from "node:path";
import react from "@vitejs/plugin-react";
import { defineConfig, type Plugin } from "vite";

/** Scrive in sw.js l'elenco dei file prodotti: l'app si apre senza rete già dopo la prima visita. */
function fuoriRete(): Plugin {
  let uscita = "dist";
  return {
    name: "fuori-rete",
    apply: "build",
    configResolved(c) { uscita = c.build.outDir; },
    closeBundle() {
      const file: string[] = [];
      const gira = (d: string) => readdirSync(d).forEach((n) => { const f = join(d, n); if (statSync(f).isDirectory()) gira(f); else file.push(relative(uscita, f).replaceAll("\\", "/")); });
      gira(uscita);
      const elenco = file.filter((f) => f !== "sw.js" && !f.endsWith(".map") && !f.endsWith(".woff")).sort();
      const h = createHash("sha256");
      for (const f of elenco) h.update(f).update(readFileSync(join(uscita, f)));
      const sw = join(uscita, "sw.js");
      writeFileSync(sw, readFileSync(sw, "utf8").replace("__VERSIONE__", h.digest("hex").slice(0, 12)).replace("[/*__FILE__*/]", JSON.stringify(["./", ...elenco.filter((f) => f !== "index.html")])));
    },
  };
}

// base relativa: la stessa build gira in una sottocartella del server o dentro l'APK.
export default defineConfig({ base: "./", plugins: [react(), fuoriRete()], build: { target: "es2022" } });
