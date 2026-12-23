/**
 * Rifà le immagini dell'app Android per il README. Il sito recita la sua solita partita (docs/regia.mjs), l'app ne disegna gli stessi momenti.
 *
 *   npm run build && node android/prove/foto.mjs SERIALE [solo questa]     scrive docs/img/android-*.png
 *
 * Serve un emulatore usa e getta con la versione di prova installata: i dati di quella versione vengono azzerati.
 */
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { attesa, recita, regia } from "../../docs/regia.mjs";

const seriale = process.argv[2];
if (!seriale) throw new Error("Uso: node android/prove/foto.mjs SERIALE");
const app = "it.melchior.impresa.prova", pacco = "army.dns.timrouter.compagno";
const img = new URL("../../docs/img/", import.meta.url).pathname;
const adb = (...a) => execFileSync("adb", ["-s", seriale, ...a], { maxBuffer: 64e6, stdio: ["ignore", "pipe", "pipe"] });
const sh = (c) => adb("shell", c).toString();

const SCHERMI = { telefono: ["1080x2400", 420, 0], sdraiato: ["1080x2400", 420, 1], tavoletta: ["2560x1600", 320, 0] };
const FOTO = [["telefono", "turno"], ["telefono", "duello"], ["telefono", "mostri"], ["telefono", "citta"], ["sdraiato", "stanza"], ["tavoletta", "turno"]];

/** L'ultimo stato della partita aperta, dall'archivio del sito. */
const LEGGI = `new Promise((si,no)=>{const r=indexedDB.open("compagno-impresa");r.onerror=()=>no(r.error);r.onsuccess=()=>{const t=r.result.transaction(["schede","passi"]);const s=t.objectStore("schede").getAll();s.onsuccess=()=>{const u=s.result.sort((a,b)=>b.aggiornata-a.aggiornata)[0];const p=t.objectStore("passi").get([u.id,u.punta]);p.onsuccess=()=>{r.result.close();si(JSON.stringify(p.result.p))}}}})`;

const solo = process.argv[3]; // rifà soltanto le immagini il cui nome contiene questo testo
const vuole = new Set(FOTO.map(([, n]) => n)), righe = [], posto = {};
await regia(async (schermo) => {
  const s = await schermo(1180, 820, 1);
  await recita(s, async (n) => { if (vuole.has(n)) { await attesa(300); posto[n] = righe.push(await s.js(LEGGI)) - 1; } });
});
console.log("scene:", Object.keys(posto).join(", "));

const demo = (c) => sh(`am broadcast -a com.android.systemui.demo ${c}`);
const metti = async (nome) => { const [mis, den, giro] = SCHERMI[nome]; sh(`wm size ${mis}; wm density ${den}; settings put system user_rotation ${giro}`); await attesa(2500); };
const guarda = () => adb("exec-out", "screencap", "-p");
/** Aspetta che la scena sia disegnata e ferma: con il computer carico un tempo fisso non basta. */
const disegnata = async () => {
  for (let k = 0; k < 60 && !sh("logcat -d -s GIRO:I").includes("vista 0"); k++) await attesa(500);
  await attesa(5000);
  for (let k = 0, prima = guarda(); k < 10; k++) { await attesa(700); const ora = guarda(); if (ora.equals(prima)) return; prima = ora; }
};
const scatta = (nome) => { writeFileSync(join(img, `android-${nome}.png`), guarda()); console.log(`android-${nome}`); };
const tmp = mkdtempSync(join(tmpdir(), "foto-"));
try {
  sh("settings put system accelerometer_rotation 0; settings put system user_rotation 0; settings put global sysui_demo_allowed 1");
  demo("-e command enter"); demo("-e command clock -e hhmm 2100"); demo("-e command notifications -e visible false"); demo("-e command battery -e level 100 -e plugged false");
  await metti("telefono");
  sh(`pm clear ${app}`); sh(`am start -W -n ${app}/${pacco}.MainActivity`); await attesa(3500); scatta("telefono-soglia");
  writeFileSync(join(tmp, "giro.jsonl"), righe.join("\n"));
  adb("push", join(tmp, "giro.jsonl"), "/data/local/tmp/giro.jsonl"); sh("chmod 644 /data/local/tmp/giro.jsonl");
  sh(`run-as ${app} sh -c 'mkdir -p files; cat /data/local/tmp/giro.jsonl > files/giro.jsonl'`);
  let prima = "telefono";
  for (const [dove, scena] of FOTO) {
    if (solo && !`${dove}-${scena}`.includes(solo)) continue;
    if (dove !== prima) await metti((prima = dove));
    sh(`logcat -c; am force-stop ${app}; am start -W -n ${app}/${pacco}.Giro --ei da ${posto[scena]} --ei ferma 0`);
    await disegnata(); scatta(`${dove}-${scena}`);
  }
} finally {
  demo("-e command exit"); sh("wm size reset; wm density reset; settings put system user_rotation 0");
  rmSync(tmp, { recursive: true, force: true });
}
