// Rifà le immagini del README giocando davvero una partita nell'app: npm run build && npm run foto
import { mkdir, writeFile } from "node:fs/promises";
import { join } from "node:path";
import { attesa, qui, recita, regia } from "./regia.mjs";

const fuori = process.env.FOTO ?? join(qui, "img");
await mkdir(fuori, { recursive: true });
const GRANDI = new Set(["soglia", "compagnia", "tabellone", "stanza", "turno", "duello", "mostri", "citta"]);
const PICCOLE = { soglia: "telefono-soglia", nano: "telefono-turno", mostri: "telefono-mostri", regole: "telefono-regole", mappa: "telefono-mappa" };
const salva = async (s, nome) => { await attesa(350); await writeFile(join(fuori, `${nome}.png`), await s.foto()); console.log(nome); };

// Un tavolo e un telefono insieme: ognuno gioca la sua partita.
await regia(async (schermo) => {
  const [tavolo, telefono] = [await schermo(1180, 820, 2), await schermo(390, 844, 3, true)];
  await Promise.all([
    recita(tavolo, async (n) => { if (GRANDI.has(n)) await salva(tavolo, n); }),
    recita(telefono, async (n) => { if (PICCOLE[n]) await salva(telefono, PICCOLE[n]); }, () => true),
  ]);
});
