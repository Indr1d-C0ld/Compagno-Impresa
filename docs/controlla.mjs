// Recita la stessa partita su sette schermi insieme e cerca ciò che non va: npm run build && npm run controllo
// Guarda errori, risorse vietate dalle regole di sicurezza, cose che escono dai bordi, bottoni troppo piccoli per un dito e colori fuori dalla tavolozza.
import { mkdir, readFile, writeFile } from "node:fs/promises";
import { join } from "node:path";
import { attesa, qui, recita, regia } from "./regia.mjs";

const SCHERMI = [["telefono", 390, 844, 3, true], ["telefono-basso", 375, 667, 2, true], ["telefono-stretto", 360, 740, 2.625, true], ["telefono-steso", 844, 390, 3, true], ["tavoletta-ritta", 820, 1180, 2, true], ["tavoletta", 1180, 820, 2, true], ["scrivania", 1920, 1080, 1, false]];
const solo = process.argv.slice(2);
const cartella = process.env.FOTO;
if (cartella) await mkdir(cartella, { recursive: true });
const tavolozza = Object.values(JSON.parse(await readFile(join(qui, "../src/ui/tavolozza.json"), "utf8"))).flat();

const ESAME = `(async () => {
  const guai = [], R = [...document.querySelectorAll("dialog[open]")].at(-1) ?? document.body, dito = matchMedia("(pointer: coarse)").matches || innerWidth < 1300;
  const nome = (e) => e.tagName.toLowerCase() + "." + e.className + " «" + (e.textContent || e.title || e.getAttribute("aria-label") || "").trim().slice(0, 30) + "»";
  if (document.documentElement.scrollWidth > innerWidth + 1) guai.push("pagina larga " + document.documentElement.scrollWidth);
  for (const e of R.querySelectorAll("*")) {
    if (!e.checkVisibility() || e.closest(".quadro, .nascosto, option")) continue;
    const r = e.getBoundingClientRect();
    if (!r.width || !r.height) continue;
    if (r.right > innerWidth + 1 || r.left < -1) { guai.push("fuori: " + nome(e)); continue; }
    const s = getComputedStyle(e);
    if (!e.matches(":disabled, .velo") && !e.closest(".tabellone") && !e.matches(".lato, :has(> .largo-mappa)") && e.scrollWidth > e.clientWidth + 1 + (e.childElementCount ? parseFloat(s.borderRightWidth) : 0) && s.overflowX === "visible" && s.display !== "inline" && e.clientWidth) guai.push("sborda di " + (e.scrollWidth - e.clientWidth) + ": " + nome(e));
    if (dito && e.matches("button") && !e.closest(".tabellone, .gettone") && r.height < 36) guai.push("basso " + Math.round(r.height) + ": " + nome(e));
  }
  return [...new Set(guai)].slice(0, 12);
})()`;

// Rilegge la foto e conta i punti di colore estraneo: ogni sfumatura o bordo ammorbidito salta fuori qui.
const COLORI = (png) => `(async () => {
  const TINTE = new Set(${JSON.stringify(tavolozza)}.map((c) => parseInt(c.slice(1), 16)));
  const i = await createImageBitmap(new Blob([Uint8Array.from(atob("${png}"), (x) => x.charCodeAt(0))])), c = new OffscreenCanvas(i.width, i.height), g = c.getContext("2d");
  g.drawImage(i, 0, 0);
  const d = new Uint32Array(g.getImageData(0, 0, i.width, i.height).data.buffer), visti = new Map();
  for (const v of d) visti.set(v, (visti.get(v) ?? 0) + 1);
  const fuori = [...visti].map(([v, n]) => [((v & 255) << 16) | (v & 65280) | ((v >> 16) & 255), n]).filter(([v]) => !TINTE.has(v)).sort((a, b) => b[1] - a[1]);
  return { colori: visti.size, punti: fuori.reduce((t, x) => t + x[1], 0), primi: fuori.slice(0, 4).map(([v, n]) => "#" + v.toString(16).padStart(6, "0") + "×" + n) };
})()`;
const DIPINTE = new Set(["soglia", "compagnia", "turno", "duello", "regole", "citta"]);

let male = 0;
await regia(async (schermo) => {
  const gruppi = SCHERMI.filter((s) => !solo.length || solo.includes(s[0]));
  await Promise.all(gruppi.map(async ([nome, w, h, d, m]) => {
    const s = await schermo(w, h, d, m);
    const visti = [];
    let massimo = 0;
    try {
      await recita(s, async (q) => {
        await attesa(250);
        const g = await s.js(ESAME);
        visti.push(q);
        const foto = cartella || DIPINTE.has(q) ? await s.foto() : null;
        if (cartella) await writeFile(join(cartella, `${nome}-${q}.png`), foto);
        if (DIPINTE.has(q)) {
          const c = await s.js(COLORI(foto.toString("base64")));
          massimo = Math.max(massimo, c.colori);
          if (c.punti) g.push(`${c.punti} punti fuori tavolozza: ${c.primi.join(", ")}`);
        }
        for (const x of g) { male++; console.log(`${nome} / ${q}: ${x}`); }
      }, () => h > w || w < 900);
    } catch (e) { male++; console.log(`${nome}: si ferma dopo ${visti.at(-1)}: ${e.message}`); }
    for (const x of new Set(await s.js("window.vietati ?? []"))) { male++; console.log(`${nome}: vietato dalle regole di sicurezza: ${x}`); }
    for (const e of s.errori) { male++; console.log(`${nome}: errore ${e}`); }
    console.log(`${nome} (${await s.js("document.documentElement.dataset.forma")}, 1 pixel = ${await s.js("parseFloat(document.documentElement.style.fontSize)/10")}): ${visti.length} schermate, al più ${massimo} colori insieme`);
  }));
}, 5196, 9378);
console.log(male ? `${male} cose da guardare` : "Tutto a posto");
process.exit(male ? 1 : 0);
