import { useSyncExternalStore } from "react";
import { nomeStanza } from "../motore/dati.ts";
import { eroeDiTurno, inGioco } from "../motore/calcoli.ts";
import { creaPartita, riduci, type Azione } from "../motore/partita.ts";
import type { Partita } from "../motore/tipi.ts";
import * as archivio from "./archivio.ts";
import type { Passo, Scheda } from "./archivio.ts";

const MEMORIA = 120;
/** Ritocchi ravvicinati della stessa specie contano come un passo solo per Annulla. */
const FUSE = new Set(["bozza", "mov-passi", "duello-cambia", "missione", "opzioni", "stanza"]);

export type Stato = {
  pronto: boolean; schede: Scheda[]; p: Partita | null; passi: Passo[]; primo: number; punta: number;
  /** Il salvataggio non riesce: l'interfaccia lo dice e propone di esportare. */
  guasto: string | null;
};
let stato: Stato = { pronto: false, schede: [], p: null, passi: [], primo: 0, punta: 0, guasto: null };
const ascolta = new Set<() => void>();
const poni = (v: Partial<Stato>) => { stato = { ...stato, ...v }; ascolta.forEach((f) => f()); };
export const useStato = () => useSyncExternalStore((f) => { ascolta.add(f); return () => ascolta.delete(f); }, () => stato);
export const leggi = () => stato;

function schedaDi(p: Partita, punta: number): Scheda {
  const i = p.impresa;
  const e = eroeDiTurno(p);
  const dove = p.luogo === "preparazione" ? "In preparazione" : p.luogo === "citta" ? "In città" : i?.epilogo ? "Impresa finita" : `${i?.missione.titolo ?? ""}, round ${i?.round}${i?.fase === "mostri" ? ", turno dei mostri" : e ? `, tocca a ${e.nome}` : ""}`;
  return { id: p.id, nome: p.nome, punta, aggiornata: p.aggiornata, luogo: p.luogo, dove, ritratti: inGioco(p).map((x) => x.ritratto) };
}

let coda: Promise<unknown> = Promise.resolve();
function salva(passo: Passo | null, massimo: number) {
  const { p, punta, primo } = stato;
  if (!p) return;
  const s = schedaDi(p, punta);
  poni({ schede: [s, ...stato.schede.filter((x) => x.id !== s.id)] });
  coda = coda.then(() => archivio.scrivi(s, passo, primo, massimo)).then(
    () => { if (stato.guasto) poni({ guasto: null }); },
    (e: unknown) => poni({ guasto: e instanceof Error ? e.message : String(e) }),
  );
}

const ultima = {
  leggi() { try { return localStorage.getItem("compagno:ultima-partita"); } catch { return null; } },
  scrivi(id: string | null) { try { if (id) localStorage.setItem("compagno:ultima-partita", id); else localStorage.removeItem("compagno:ultima-partita"); } catch { /* senza memoria locale si riparte dalla soglia */ } },
};

export async function avvia() {
  try {
    poni({ schede: await archivio.elenco() });
    const id = ultima.leggi();
    if (id) await apri(id);
  } catch (e) {
    poni({ guasto: e instanceof Error ? e.message : String(e) });
  }
  poni({ pronto: true });
  void navigator.storage?.persist?.().catch(() => false);
}

export async function apri(id: string) {
  await coda;
  const c = await archivio.carica(id);
  if (!c) { ultima.scrivi(null); return false; }
  const k = Math.min(c.passi.length - 1, Math.max(0, c.punta - c.primo));
  ultima.scrivi(id);
  poni({ p: c.passi[k]!.p, passi: c.passi, primo: c.primo, punta: c.primo + k });
  return true;
}
export function chiudi() { ultima.scrivi(null); poni({ p: null, passi: [], primo: 0, punta: 0 }); }

function comincia(p: Partita) {
  const passo: Passo = { p, cosa: "Inizio", tipo: "" };
  ultima.scrivi(p.id);
  poni({ p, passi: [passo], primo: 0, punta: 0 });
  salva(passo, 0);
}
export function nuova(tipo: "singola" | "campagna", nome: string) {
  const opzioni = stato.schede.length ? stato.p?.opzioni : undefined;
  comincia(creaPartita(crypto.randomUUID?.() ?? `p${Date.now()}`, nome, tipo, Date.now(), opzioni));
}
export async function elimina(id: string) {
  await coda;
  await archivio.elimina(id);
  poni({ schede: stato.schede.filter((s) => s.id !== id) });
}

const COSE: Partial<Record<Azione["a"], string>> = {
  bozza: "preparazione", "mov-passi": "passi", "mov-fine": "fine movimento", "duello": "combattimento", "duello-cambia": "dadi del combattimento", "mostro-cambia": "ritocco al mostro", "mostro-via": "mostro tolto",
  "mostro-agito": "mostro che ha agito", procedura: "passo della guida", "porta-stanza": "porta aperta", "porta-corridoio": "porta aperta", stanza: "tabellone", arredo: "mobile aggiunto", "arredo-togli": "mobile tolto", missione: "impresa",
  opzioni: "opzioni", impugna: "equipaggiamento", compra: "acquisto", vendi: "vendita", impara: "abilità imparata", dimentica: "abilità dimenticata", emporio: "emporio", scuole: "incantesimi", eroe: "scheda dell'eroe", "eroe-nuovo": "eroe aggiunto",
  "eroe-togli": "eroe tolto", rimpiazza: "eroe", ritira: "ritiro", prepara: "preparazione", entra: "ingresso nel dungeon", citta: "ritorno in città", rinomina: "nome", "evento-risolto": "evento", "fonte-chiudi": "effetto saltato",
  "condizione-via": "condizione tolta", "mod-via": "modificatore tolto", "mobile-fatto": "ricerca", ricompensa: "ricompensa", premio: "premio", "caccia-esito": "caccia", "lascia-bozza": "preparazione", voci: "esito",
};
function descrivi(prima: Partita, dopo: Partita, z: Azione): string {
  const n = prima.impresa?.registro.at(-1)?.n ?? -1;
  const nuove = dopo.impresa?.registro.filter((v) => v.n > n) ?? [];
  return nuove[0]?.testo ?? COSE[z.a] ?? z.a;
}

let ora = 0;
export function agisci(...azioni: Azione[]) {
  const prima = stato.p;
  if (!prima || !azioni.length) return;
  let p = prima;
  let cosa = "";
  for (const z of azioni) { const q = riduci(p, z); cosa ||= descrivi(p, q, z); p = q; }
  p.aggiornata = Date.now();
  const tipo = azioni.length === 1 ? azioni[0]!.a + ("id" in azioni[0]! ? String(azioni[0]!.id) : "") : "";
  const attuale = stato.passi[stato.punta - stato.primo];
  const fonde = !!tipo && FUSE.has(azioni[0]!.a) && attuale?.tipo === tipo && Date.now() - ora < 4000 && stato.punta > stato.primo;
  ora = Date.now();
  const punta = fonde ? stato.punta : stato.punta + 1;
  const passo: Passo = { p, cosa: fonde ? attuale.cosa : cosa, tipo };
  let passi = [...stato.passi.slice(0, punta - stato.primo), passo];
  let primo = stato.primo;
  if (passi.length > MEMORIA) { primo += passi.length - MEMORIA; passi = passi.slice(-MEMORIA); }
  poni({ p, passi, primo, punta });
  salva(passo, punta);
}
export const puoAnnullare = (s: Stato) => s.punta > s.primo;
export const puoRipetere = (s: Stato) => s.punta - s.primo < s.passi.length - 1;
export const cosaAnnullo = (s: Stato) => s.passi[s.punta - s.primo]?.cosa ?? "";
function vai(d: number) {
  const punta = stato.punta + d;
  const x = stato.passi[punta - stato.primo];
  if (!x) return;
  ora = 0;
  poni({ p: x.p, punta });
  salva(null, stato.primo + stato.passi.length - 1);
}
export const annulla = () => vai(-1);
export const ripeti = () => vai(1);

/* ---------- Copia su file ---------- */

function scarica(nome: string, tipo: string, testo: string) {
  const u = URL.createObjectURL(new Blob([testo], { type: tipo }));
  const a = Object.assign(document.createElement("a"), { href: u, download: nome });
  a.click();
  setTimeout(() => URL.revokeObjectURL(u), 5000);
}
const pulito = (s: string) => s.toLowerCase().normalize("NFD").replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "") || "partita";
export async function esporta(id?: string) {
  const p = !id || id === stato.p?.id ? stato.p : await archivio.carica(id).then((c) => c?.passi[c.punta - c.primo]?.p ?? null);
  if (p) scarica(`${pulito(p.nome)}.impresa.json`, "application/json", JSON.stringify({ formato: "compagno-impresa", versione: 2, partita: p }));
}
export async function importa(f: File) {
  let d: { formato?: string; partita?: Partita };
  try { d = JSON.parse(await f.text()) as typeof d; } catch { throw new Error("Il file non si legge: non è una partita esportata da qui."); }
  const p = d.partita;
  if (d.formato !== "compagno-impresa" || p?.v !== 2 || !Array.isArray(p.eroi) || !p.opzioni) throw new Error("Il file non è una partita di Compagno d'Impresa.");
  // Se esiste già una partita con lo stesso codice, l'importata le si affianca.
  if (stato.schede.some((s) => s.id === p.id)) { p.id = crypto.randomUUID?.() ?? `p${Date.now()}`; p.nome = `${p.nome} (copia)`; }
  p.aggiornata = Date.now();
  comincia(p);
}
export function esportaDiario(p: Partita) {
  const capi = [...p.cronaca.map((c) => ({ t: c.titolo, e: c.esito, r: c.registro })), ...(p.impresa ? [{ t: p.impresa.missione.titolo, e: "in corso", r: p.impresa.registro }] : [])];
  const righe = [`# ${p.nome}`, ""];
  for (const c of capi) {
    righe.push(`## ${c.t} (${c.e})`, "");
    let round = 0;
    for (const v of c.r) { if (v.round !== round) { round = v.round; righe.push("", `Round ${round}`, ""); } righe.push(`- ${v.testo}`); }
    righe.push("");
  }
  scarica(`${pulito(p.nome)}-diario.md`, "text/markdown", righe.join("\n"));
}
export { nomeStanza };
