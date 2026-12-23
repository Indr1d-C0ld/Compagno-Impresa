import { ABILITA, ARMERIA, ARTEFATTI, CARTE_MAGIA, CLASSI, CONDIZIONI, EVENTI, MOBILIO, MOSTRI, STANZE, nomeStanza, numeroStanza, trova } from "./dati.ts";
import {
  arma, artefattiDi, contoDuello, contoMovimento, difficoltaDi, dopoChi, durataCampagna, eroeDiTurno, haAbilita, inGioco, ordineDa, ricompensa, stanzaVuota, tuttoRaggiungibile, vivo,
} from "./calcoli.ts";
import type {
  Articolo, Bozza, Duello, Effetto, Epilogo, Eroe, Impresa, Missione, Mostro, Oggetto, Opzioni, Partita, Procedura, Scuola, Signore, Stanza, Voce,
} from "./tipi.ts";

/* ---------- Costruttori ---------- */

export const OPZIONI: Opzioni = { dadiFisici: false, dado: { teschi: 3, bianchi: 2, neri: 1 }, passoSicuro: true, mappa: true, astrale: true };
export const missioneVuota = (): Missione => ({ titolo: "", obiettivo: "", ricompensa: "", secondaria: "", notaSecondaria: "", statoSecondaria: "aperta" });
export const signoreVuoto = (): Signore => ({ nome: "", mv: 8, ad: 4, dd: 4, bp: 4, mp: 5, stile: "mischia", incantesimi: 0, nota: "" });

export function creaEroe(id: string, classeId: string, giocatore: number, nome?: string): Eroe {
  const c = trova(CLASSI, classeId) ?? CLASSI[4]!;
  const a = trova(ARMERIA, c.arma)!;
  return {
    id, classe: c.id, nome: nome?.trim() || c.nome, giocatore, ritratto: c.ritratto,
    bpMax: c.bp, bp: c.bp, mpMax: c.mp, mp: c.mp, dd: c.dd, oro: 0, fama: 0, titolo: "", stato: "attivo",
    scuole: [], magie: [], zaino: [{ ...daArticolo(a, `${id}-arma`), inUso: true }], abilita: [], tomi: 0, mods: [], cond: [], note: "",
    stat: { uccisioni: 0, inflitte: 0, subite: 0, oro: 0, imprese: 0 },
  };
}

export function daArticolo(a: Articolo, id: string): Oggetto {
  const { costo, confermare: _c, id: rif, ...resto } = a;
  const valore = a.valore ?? (costo ? Math.floor(costo / 2) : null);
  return { ...resto, id, rif, ...(valore != null ? { valore } : {}) };
}

export function creaBozza(p: Partita, tipo: Bozza["tipo"]): Bozza {
  const vivi = inGioco(p);
  return {
    passo: 0, tipo, modo: "solo", moduli: { eventi: true, mobilio: true, artefatti: true, abilita: true },
    primo: vivi[0]?.id ?? "", anziano: vivi[0]?.id ?? "", dadiPiano: null, signore: p.campagna?.signore ?? signoreVuoto(), piano: p.campagna?.piano ?? "",
    totale: p.campagna?.totale ?? null,
    missione: tipo === "caccia"
      ? { ...missioneVuota(), titolo: `Caccia: ${p.campagna?.signore.nome ?? "l'ultimo Signore"}`, obiettivo: "Trovate e abbattete il Signore del Male. Prende il posto del Signore Misterioso sulla carta impresa." }
      : missioneVuota(),
    extra: null, teschi: { centro: null, a: null, b: null }, stanze: Object.fromEntries(STANZE.map((s) => [s, stanzaVuota()])), porte: [],
  };
}

/** Partita nuova con i quattro eroi classici e gli incantesimi divisi come nella prima impresa del libretto. */
export function creaPartita(id: string, nome: string, tipo: "singola" | "campagna", ora: number, opzioni: Opzioni = OPZIONI): Partita {
  const p: Partita = {
    v: 2, id, nome, creata: ora, aggiornata: ora, seq: 10, luogo: "preparazione", opzioni: structuredClone(opzioni),
    eroi: ["barbaro", "nano", "elfo", "mago"].map((c, k) => creaEroe(`e${k + 1}`, c, k + 1)), campagna: null, bozza: null, impresa: null, cronaca: [], emporio: null,
  };
  daiScuole(p.eroi[2]!, ["terra"]);
  daiScuole(p.eroi[3]!, ["fuoco", "aria", "acqua"]);
  p.bozza = creaBozza(p, tipo);
  return p;
}

export function daiScuole(e: Eroe, scuole: Scuola[]) {
  e.scuole = scuole;
  e.magie = CARTE_MAGIA.filter((c) => scuole.includes(c.scuola)).map((c) => ({ id: c.id, usata: false }));
}

/* ---------- Azioni ---------- */

export type NuovoMostro = Partial<Mostro> & { tipo: string; nome: string; mv: number; ad: number; dd: number; bpMax: number; mp: number; stile: Mostro["stile"] };
/** Una modifica parziale alla preparazione. */
export type Ritocco = Partial<Omit<Bozza, "missione" | "signore">> & { missione?: Partial<Bozza["missione"]>; signore?: Partial<Bozza["signore"]> };
export type Azione =
  | { a: "opzioni"; v: Partial<Opzioni> }
  | { a: "rinomina"; nome: string }
  | { a: "bozza"; v: Ritocco }
  | { a: "prepara"; tipo: Bozza["tipo"] }
  | { a: "lascia-bozza" }
  | { a: "eroe-nuovo"; classe: string }
  | { a: "eroe-togli"; id: string }
  | { a: "eroe"; id: string; v: Partial<Eroe>; nota?: string }
  | { a: "scuole"; id: string; scuole: Scuola[] }
  | { a: "entra" }
  | { a: "mov-tira"; dadi: number[] }
  | { a: "mov-passi"; n: number }
  | { a: "mov-fine" }
  | { a: "azione"; testo: string }
  | { a: "turno-fine" }
  | { a: "procedura"; v: Procedura | null }
  | { a: "porta-stanza" }
  | { a: "stanza-aperta" }
  | { a: "porta-corridoio" }
  | { a: "corridoio-fatto" }
  | { a: "cerca-mobile"; stanza: string | null; arredo: string | null; mobile: string }
  | { a: "mobile-tiro"; tiro: number }
  | { a: "voci"; aggiungi: Effetto[]; chiudi?: number; sola?: boolean }
  | { a: "mobile-fatto"; ancora: boolean }
  | { a: "cerca-tesoro"; stanza: string | null }
  | { a: "porta-segreta"; stanza: string | null; trovata: boolean }
  | { a: "stanza"; id: string; v: Partial<Stanza> }
  | { a: "arredo"; stanza: string; tipo: string }
  | { a: "arredo-togli"; stanza: string; id: string }
  | { a: "indizi"; n: number }
  | { a: "missione"; v: Partial<Missione> }
  | { a: "mostro"; m: NuovoMostro; n: number; subito?: boolean }
  | { a: "mostro-cambia"; id: string; v: Partial<Mostro> }
  | { a: "mostro-via"; id: string }
  | { a: "mostro-agito"; id: string }
  | { a: "mostri-fine" }
  | { a: "evento-tiro"; n: number }
  | { a: "evento-carta"; carta: string | null }
  | { a: "evento-risolto" }
  | { a: "duello"; v: Duello | null }
  | { a: "duello-cambia"; v: Partial<Duello> }
  | { a: "ferite" }
  | { a: "lancia"; eroe: string; carta: string; bersaglio: string | null; dadi?: number[] }
  | { a: "scarta-magia"; eroe: string; carta: string; fonte: string }
  | { a: "effetto"; eroi: string[]; e: Effetto; valore?: number; fonte: string; chiudi?: number }
  | { a: "fonte-chiudi"; n: number }
  | { a: "condizione"; eroe: string; cond: string; dado: number; faccia?: string }
  | { a: "condizione-via"; eroe: string; cond: string }
  | { a: "mod-via"; eroe: string; mod: string }
  | { a: "prendi"; eroe: string; o: Articolo; usa?: boolean }
  | { a: "togli"; eroe: string; oggetto: string }
  | { a: "passa"; da: string; a_: string; oggetto: string }
  | { a: "impugna"; eroe: string; oggetto: string }
  | { a: "bevi"; eroe: string; oggetto: string; valore?: number }
  | { a: "abilita-usa"; eroe: string; id: string }
  | { a: "cade"; eroe: string }
  | { a: "eredita"; eroe: string; a_: string | null }
  | { a: "bottino"; id: string; valore: number }
  | { a: "astrale"; valore: number }
  | { a: "concludi"; esito: Epilogo["esito"] }
  | { a: "ricompensa"; dado: number }
  | { a: "premio"; eroe: string; dado: number }
  | { a: "caccia-esito"; vinta: boolean; eroe?: string }
  | { a: "citta" }
  | { a: "compra"; eroe: string; o: Articolo; prezzo: number }
  | { a: "vendi"; eroe: string; oggetto: string; prezzo: number }
  | { a: "impara"; eroe: string; id: string; nome: string; nota: string; prezzo: number; tomo?: boolean }
  | { a: "dimentica"; eroe: string; id: string }
  | { a: "emporio"; pezzi: number }
  | { a: "rimpiazza"; eroe: string; torna: boolean }
  | { a: "ritira"; eroe: string };

/* ---------- Aiutanti ---------- */

const nuovoId = (p: Partita) => `x${++p.seq}`;
const eroe = (p: Partita, id: string) => p.eroi.find((e) => e.id === id);
const stringi = (n: number, a: number, b: number) => Math.min(b, Math.max(a, n));

function scrivi(p: Partita, testo: string, tono?: Voce["tono"]) {
  const i = p.impresa;
  if (!i) return;
  i.registro.push({ n: ++p.seq, round: i.round, testo, ...(tono ? { tono } : {}) });
  if (i.registro.length > 500) i.registro.splice(0, i.registro.length - 500);
}

function cambiaBp(p: Partita, e: Eroe, v: number, fonte: string) {
  const prima = e.bp;
  e.bp = stringi(e.bp + v, 0, e.bpMax);
  const d = e.bp - prima;
  if (d < 0) {
    e.stat.subite -= d;
    e.mods = e.mods.filter((m) => m.durata !== "ferita");
    scrivi(p, `${e.nome} perde ${-d} Corpo (${fonte}): ${e.bp} su ${e.bpMax}.`, "male");
    const i = p.impresa;
    if (i && i.astrale === "no" && p.opzioni.astrale && i.moduli.artefatti && p.eroi.reduce((n, x) => n + (x.stato === "ritirato" ? 0 : artefattiDi(x)), 0) >= 2) i.astrale = "tira";
    if (e.bp === 0 && e.stato === "attivo") { e.stato = "morente"; scrivi(p, `${e.nome} è a zero Corpo!`, "male"); }
  } else if (d > 0) {
    scrivi(p, `${e.nome} recupera ${d} Corpo (${fonte}): ${e.bp} su ${e.bpMax}.`, "bene");
    if (e.stato === "morente") e.stato = "attivo";
  }
  return d;
}
function cambiaMp(p: Partita, e: Eroe, v: number, fonte: string) {
  const prima = e.mp;
  e.mp = stringi(e.mp + v, 0, e.mpMax);
  const d = e.mp - prima;
  if (d < 0) scrivi(p, `${e.nome} perde ${-d} Mente (${fonte})${e.mp === 0 ? ": è a zero, tira 1 dado movimento, 1 attacco e 2 difesa" : ""}.`, "male");
  if (d > 0) scrivi(p, `${e.nome} recupera ${d} Mente (${fonte}).`, "bene");
  return d;
}
function cambiaOro(p: Partita, e: Eroe, v: number, fonte: string) {
  const prima = e.oro;
  e.oro = Math.max(0, e.oro + v);
  if (e.oro > prima) e.stat.oro += e.oro - prima;
  if (e.oro !== prima) scrivi(p, `${e.nome}: ${e.oro > prima ? "+" : "−"}${Math.abs(e.oro - prima)} monete (${fonte}).`, "oro");
}
function dai(p: Partita, e: Eroe, o: Oggetto, usa = false) {
  e.zaino.push(o);
  if (o.mpMax) { e.mpMax += o.mpMax; e.mp += o.mpMax; }
  if (usa) impugna(e, o.id);
  scrivi(p, `${e.nome} prende: ${o.nome}.`, "oro");
}
function leva(e: Eroe, id: string): Oggetto | undefined {
  const o = e.zaino.find((x) => x.id === id);
  if (!o) return undefined;
  e.zaino = e.zaino.filter((x) => x.id !== id);
  if (o.mpMax) { e.mpMax -= o.mpMax; e.mp = Math.min(e.mp, e.mpMax); }
  return { ...o, inUso: false };
}
function impugna(e: Eroe, id: string) {
  const o = e.zaino.find((x) => x.id === id);
  if (!o) return;
  if (o.inUso && o.tipo !== "arma") { o.inUso = false; return; }
  for (const x of e.zaino) if (o.tipo === "arma" ? x.tipo === "arma" : x.posto != null && x.posto === o.posto) x.inUso = false;
  o.inUso = true;
}
function massimo(e: Eroe, cosa: "bp" | "mp", v: number) {
  if (cosa === "bp") { e.bpMax = Math.max(1, e.bpMax + v); e.bp = stringi(e.bp + Math.max(0, v), 0, e.bpMax); }
  else { e.mpMax = Math.max(1, e.mpMax + v); e.mp = stringi(e.mp + Math.max(0, v), 0, e.mpMax); }
}
export function mostroDa(tipo: string, extra: Partial<Mostro> = {}): NuovoMostro {
  const t = trova(MOSTRI, tipo) ?? MOSTRI[0]!;
  return { tipo: t.id, nome: t.nome, mv: t.mv, ad: t.ad, dd: t.dd, bpMax: t.bp, mp: t.mp, stile: t.stile, incantesimi: t.incantesimi ?? 0, nonMorto: !!t.nonMorto, nota: t.nota ?? "", ...extra };
}
function aggiungiMostri(p: Partita, m: NuovoMostro, n: number, subito: boolean) {
  const i = p.impresa!;
  const bp = m.bpMax + difficoltaDi(p).bp + (m.signore ? p.campagna?.ritorni ?? 0 : 0);
  for (let k = 0; k < n; k++) {
    // Numero progressivo per distinguere le miniature uguali.
    const simili = i.mostri.filter((x) => x.nome === m.nome || x.nome.startsWith(`${m.nome} `));
    let nome = m.nome;
    if (simili.length || n > 1) {
      const usati = new Set(simili.map((x) => (x.nome === m.nome ? 1 : Number(x.nome.slice(m.nome.length + 1)) || 1)));
      let num = 1;
      while (usati.has(num)) num++;
      const solo = simili.find((x) => x.nome === m.nome);
      if (solo) solo.nome = `${m.nome} 1`;
      nome = `${m.nome} ${num}`;
    }
    i.mostri.push({ incantesimi: 0, ...m, id: nuovoId(p), nome, bpMax: bp, bp, agito: false, subito });
  }
  scrivi(p, `${n > 1 ? `${n} × ` : ""}${m.nome} in campo.`, "male");
}
function uccidi(p: Partita, m: Mostro, da: Eroe | undefined) {
  const i = p.impresa!;
  i.mostri = i.mostri.filter((x) => x.id !== m.id);
  i.uccisi.push({ nome: m.nome, da: da?.id ?? null });
  if (trova(MOSTRI, m.tipo) && m.tipo !== "astrale" && !m.signore) i.scarti = [...new Set([m.tipo, ...i.scarti])].slice(0, 8);
  scrivi(p, `${m.nome} è abbattuto${da ? ` da ${da.nome}` : ""}.`, "bene");
  if (da) {
    da.stat.uccisioni++;
    if (m.taglia) cambiaOro(p, da, m.taglia, m.nome);
    if (m.tagliaDado) i.bottini.push({ id: nuovoId(p), eroe: da.id, dado: m.tagliaDado, fonte: m.nome });
    if (m.signore) i.signoreUcciso = da.id;
  }
}

/* ---------- Turni ---------- */

function iniziaTurno(p: Partita) {
  const i = p.impresa!;
  const e = eroeDiTurno(p)!;
  i.fase = "eroe";
  Object.assign(i, { mov: "da-fare", tiroMov: [], residuo: 0, azione: false, doppio: false, vento: false, mosso: false, procedura: null, duello: null });
  if (i.urlo === e.id) i.urlo = null;
  scrivi(p, `Tocca a ${e.nome}.`, "passo");
}
function chiudiTurno(p: Partita) {
  const e = eroeDiTurno(p);
  if (!e) return;
  e.cond = e.cond.filter((c) => c.id !== "dominato");
  for (const m of p.impresa!.mostri) m.subito = false;
}
function avanza(p: Partita) {
  const i = p.impresa!;
  const k = dopoChi(p);
  let dopoMostri = i.fase === "mostri";
  for (let giro = 0; giro < i.ordine.length * 2 + 1; giro++) {
    if (!dopoMostri && i.turno === k) {
      if (i.mostri.length || i.moduli.eventi) {
        i.fase = "mostri";
        i.evento = { tiro: null, chiuso: i.mostri.length > 0 || !i.moduli.eventi };
        i.procedura = null;
        i.duello = null;
        for (const m of i.mostri) m.agito = false;
        scrivi(p, i.mostri.length ? "Turno dei mostri." : "Nessun mostro in campo: si tira per gli eventi.", "passo");
        return;
      }
    }
    dopoMostri = false;
    i.turno++;
    if (i.turno >= i.ordine.length) { i.turno = 0; i.round++; scrivi(p, `Round ${i.round}.`, "passo"); }
    if (vivo(eroeDiTurno(p))) return iniziaTurno(p);
  }
  concludi(p, "fallita");
}

function concludi(p: Partita, esito: Epilogo["esito"]) {
  const i = p.impresa!;
  if (i.epilogo) return;
  const c = p.campagna;
  let finale = false;
  if (c && !i.caccia) {
    if (esito === "successo") { c.fatte = Math.min(c.totale, c.fatte + 1); finale = c.fatte >= c.totale; }
    c.note.push(`${i.missione.titolo || "Impresa"}: ${esito === "successo" ? "compiuta" : esito === "ritirata" ? "abbandonata" : "fallita"}`);
  }
  if (finale) c!.caccia = "aperta";
  if (esito === "successo") for (const e of inGioco(p)) if (e.stato === "attivo") e.stat.imprese++;
  i.fase = "epilogo";
  i.procedura = null;
  i.duello = null;
  i.epilogo = { esito, finale, famaData: false, ricompensa: null, premi: {}, caccia: i.caccia };
  if (finale) {
    for (const e of inGioco(p)) if (e.stato === "attivo") e.fama++;
    i.epilogo.famaData = true;
    scrivi(p, "Campagna compiuta: +1 Fama a ogni eroe ancora in piedi.", "oro");
  }
  scrivi(p, esito === "successo" ? "Impresa compiuta!" : esito === "ritirata" ? "Il gruppo si ritira." : "Impresa fallita.", esito === "successo" ? "bene" : "male");
}

/** L'azione consuma l'attimo dell'eroe: se si stava muovendo, il movimento finisce lì (salvo Agilità). */
function usaAzione(p: Partita) {
  const i = p.impresa!;
  if (i.fase !== "eroe") return;
  i.azione = true;
  const e = eroeDiTurno(p);
  if (i.mov === "in-corso" && !(e && haAbilita(e, "agility"))) i.mov = "fatto";
}

function entra(p: Partita) {
  const b = p.bozza!;
  const vivi = inGioco(p).filter((e) => e.stato === "attivo");
  const primo = vivi.some((e) => e.id === b.primo) ? b.primo : vivi[0]!.id;
  const anziano = vivi.some((e) => e.id === b.anziano) ? b.anziano : vivi[0]!.id;
  if (b.tipo === "campagna")
    p.campagna = { signore: { ...b.signore, nome: b.signore.nome.trim() || "Il Signore del Male" }, piano: b.piano, totale: b.totale ?? durataCampagna(3), fatte: 0, ritorni: p.campagna?.ritorni ?? 0, caccia: "no", note: [] };
  for (const e of vivi) {
    e.bp = e.bpMax; e.mp = e.mpMax; e.mods = []; e.cond = []; e.imparato = false;
    e.magie = e.magie.map((m) => ({ ...m, usata: false }));
    e.abilita = e.abilita.map((a) => ({ ...a, usata: false }));
  }
  const infinito = b.modo !== "libretto";
  const stanze = structuredClone(b.stanze);
  for (const d of b.porte) if (stanze[d]) stanze[d]!.porta = true;
  const carte = Object.values(b.stanze).reduce((n, s) => n + (s.stato === "coperta" ? s.carte : 0), 0);
  p.impresa = {
    modo: b.modo, moduli: { ...b.moduli }, caccia: b.tipo === "caccia", round: 1, ordine: ordineDa(vivi.map((e) => e.id), primo), anziano, turno: 0, fase: "eroe",
    mov: "da-fare", tiroMov: [], residuo: 0, azione: false, doppio: false, vento: false, mosso: false,
    evento: { tiro: null, chiuso: true }, soglia: 5, cartePerEvento: 1, carneficina: false, urlo: null, mostri: [], uccisi: [], scarti: [],
    stanze, porteCorridoio: b.porte.filter((d) => d === "corridoio").length, indizi: 0,
    missione: { ...b.missione, titolo: b.missione.titolo.trim() || (infinito ? "Impresa pescata" : "Impresa del libretto") },
    procedura: null, duello: null, bottini: [], astrale: "no", signoreUcciso: null, mazzo: carte, registro: [], epilogo: null,
  };
  p.bozza = null;
  p.luogo = "dungeon";
  p.emporio = null;
  scrivi(p, `Si entra nel dungeon: ${p.impresa.missione.titolo}.`, "passo");
  iniziaTurno(p);
}

/* ---------- Effetti di carte, mobili e pozioni ---------- */

function effetto(p: Partita, ids: string[], e: Effetto, valore: number | undefined, fonte: string) {
  const i = p.impresa!;
  const v = valore ?? e.v ?? 0;
  const chi = ids.map((id) => eroe(p, id)).filter((x): x is Eroe => !!x && (x.stato === "attivo" || x.stato === "morente"));
  for (const h of chi) {
    switch (e.t) {
      case "bp": cambiaBp(p, h, v, fonte); break;
      case "mp": cambiaMp(p, h, v, fonte); break;
      case "tutto": cambiaBp(p, h, 99, fonte); cambiaMp(p, h, 99, fonte); break;
      case "oro": cambiaOro(p, h, v * (e.per ?? 1), fonte); break;
      case "meta-oro": cambiaOro(p, h, -Math.ceil(h.oro / 2), fonte); break;
      case "fata": if (h.oro >= 100) { cambiaOro(p, h, -100, fonte); cambiaBp(p, h, 99, fonte); cambiaMp(p, h, 99, fonte); } break;
      case "valore": dai(p, h, { id: nuovoId(p), nome: e.nome ?? "Tesoro", tipo: "tesoro", valore: (e.dado ? v : e.v ?? 0) * (e.per ?? 1), nota: "Si vende in città." }); break;
      case "oggetto": { const a = trova(ARMERIA, e.id); if (a) dai(p, h, daArticolo(a, nuovoId(p))); break; }
      case "mod": {
        h.mods.push({ id: nuovoId(p), cosa: e.cosa as "ad" | "dd" | "mov", v: e.v ?? 0, fonte, durata: e.durata ?? "impresa" });
        const nome = e.cosa === "ad" ? "attacco" : e.cosa === "dd" ? "difesa" : "movimento";
        scrivi(p, `${h.nome}: ${(e.v ?? 0) > 0 ? "+" : "−"}${Math.abs(e.v ?? 0)} dadi ${nome} (${fonte}).`, (e.v ?? 0) > 0 ? "bene" : "male");
        break;
      }
      case "max": massimo(h, e.cosa as "bp" | "mp", e.v ?? 1); scrivi(p, `${h.nome}: massimo ${e.cosa === "bp" ? "Corpo" : "Mente"} ${(e.v ?? 1) > 0 ? "+" : ""}${e.v ?? 1}, per sempre.`, "bene"); break;
      case "magia": {
        let n = Math.max(1, v);
        for (const m of h.magie) if (n > 0 && m.usata && (!e.scuola || trova(CARTE_MAGIA, m.id)?.scuola === e.scuola)) { m.usata = false; n--; scrivi(p, `${h.nome} recupera ${trova(CARTE_MAGIA, m.id)?.nome}.`, "bene"); }
        break;
      }
      case "cond": {
        const c = CONDIZIONI[e.id ?? ""];
        if (c && !h.cond.some((x) => x.id === e.id)) { h.cond.push({ id: e.id!, nome: c.nome }); scrivi(p, `${h.nome}: ${c.nome.toLowerCase()} (${fonte}).`, "male"); }
        break;
      }
      case "tomo": h.tomi++; scrivi(p, `${h.nome} trova un tomo: in città potrà imparare gratis un'abilità a caso.`, "oro"); break;
      case "patto":
        massimo(h, "mp", -1);
        scrivi(p, `${h.nome} cede al demone 1 Punto Mente massimo.`, "male");
        if (e.dono === "corpo") { massimo(h, "bp", 1); cambiaBp(p, h, 99, fonte); }
        if (e.dono === "oro") cambiaOro(p, h, 1000, fonte);
        if (e.dono === "abilita") h.tomi++;
        if (e.dono === "artefatto") scrivi(p, `${h.nome} sceglie un artefatto: aggiungetelo al suo zaino.`, "oro");
        break;
      case "doppio": i.doppio = true; scrivi(p, `${h.nome} può attaccare due volte in questo turno.`, "bene"); break;
    }
  }
  switch (e.t) {
    case "mostro": aggiungiMostri(p, mostroDa(e.id ?? "goblin", { ...(e.nome ? { nome: e.nome } : {}), ...(e.bp ? { bpMax: e.bp } : {}), ...(e.taglia ? { taglia: e.taglia } : {}), ...(e.tagliaDado ? { tagliaDado: e.tagliaDado } : {}) }), e.n ?? 1, i.fase === "eroe"); break;
    case "soglia": i.soglia = e.v ?? 5; i.cartePerEvento = e.carte ?? 1; scrivi(p, `Da ora gli eventi scattano con ${i.soglia === 6 ? "6" : `${i.soglia} o più`}${i.cartePerEvento > 1 ? `, e si pescano ${i.cartePerEvento} carte` : ""}.`); break;
    case "carneficina": i.carneficina = true; scrivi(p, "Carneficina: +1 dado attacco a eroi e mostri fino a fine impresa.", "male"); break;
    case "fine": i.azione = true; i.mov = "fatto"; scrivi(p, "Il turno dell'eroe finisce qui."); break;
    case "pesca": if (i.procedura?.tipo === "evento") i.procedura.daPescare += e.n ?? 1; break;
    case "mobile": {
      const pr = i.procedura;
      const s = pr?.tipo === "mobile" && pr.stanza ? i.stanze[pr.stanza] : undefined;
      if (s && e.id) s.arredi.push({ id: nuovoId(p), tipo: e.id, cercato: false });
      scrivi(p, `Compare un mobile: ${trova(MOBILIO, e.id)?.nome.toLowerCase()}.`);
      break;
    }
  }
}

const chiudiVoce = (i: Impresa, n: number | undefined) => {
  if (n == null || !i.procedura || !("chiuse" in i.procedura)) return;
  if (!i.procedura.chiuse.includes(n)) i.procedura.chiuse.push(n);
};

/* ---------- Riduttore ---------- */

/** Applica un'azione e restituisce una partita nuova: quella ricevuta non cambia, così annullare è sempre possibile. */
export function riduci(prima: Partita, z: Azione): Partita {
  const p = structuredClone(prima);
  const i = p.impresa;
  switch (z.a) {
    case "opzioni": Object.assign(p.opzioni, z.v); return p;
    case "rinomina": p.nome = z.nome; return p;
    case "bozza": {
      // Impresa e Signore si compilano un campo alla volta: due campi salvati insieme non devono cancellarsi.
      const b = p.bozza;
      if (b) Object.assign(b, z.v, { missione: { ...b.missione, ...z.v.missione }, signore: { ...b.signore, ...z.v.signore } });
      return p;
    }
    case "prepara": p.bozza = creaBozza(p, z.tipo); p.luogo = "preparazione"; return p;
    case "lascia-bozza": p.bozza = null; p.luogo = "citta"; return p;
    case "eroe-nuovo": {
      const n = p.eroi.length + 1;
      const e = creaEroe(nuovoId(p), z.classe, Math.min(5, n));
      const omonimi = p.eroi.filter((x) => x.classe === z.classe).length;
      if (omonimi) e.nome = `${e.nome} ${omonimi + 1}`;
      p.eroi.push(e);
      if (p.bozza && !p.bozza.primo) { p.bozza.primo = e.id; p.bozza.anziano = e.id; }
      return p;
    }
    case "eroe-togli":
      p.eroi = p.eroi.filter((e) => e.id !== z.id);
      if (p.bozza) {
        const f = inGioco(p)[0]?.id ?? "";
        if (p.bozza.primo === z.id) p.bozza.primo = f;
        if (p.bozza.anziano === z.id) p.bozza.anziano = f;
      }
      return p;
    case "eroe": {
      const e = eroe(p, z.id);
      if (!e) return p;
      const { bp, mp, oro, ...altro } = z.v;
      Object.assign(e, altro);
      e.bp = Math.min(e.bp, e.bpMax); e.mp = Math.min(e.mp, e.mpMax);
      if (bp != null) { if (i && !i.epilogo) cambiaBp(p, e, bp - e.bp, z.nota ?? "a mano"); else e.bp = stringi(bp, 0, e.bpMax); }
      if (mp != null) { if (i && !i.epilogo) cambiaMp(p, e, mp - e.mp, z.nota ?? "a mano"); else e.mp = stringi(mp, 0, e.mpMax); }
      if (oro != null) cambiaOro(p, e, oro - e.oro, z.nota ?? "a mano");
      return p;
    }
    case "scuole": { const e = eroe(p, z.id); if (e) daiScuole(e, z.scuole); return p; }
    case "entra": if (p.bozza && inGioco(p).some((e) => e.stato === "attivo")) entra(p); return p;
    case "emporio": p.emporio = z.pezzi; return p;
    case "rimpiazza": {
      const k = p.eroi.findIndex((e) => e.id === z.eroe);
      const e = p.eroi[k];
      if (!e) return p;
      if (z.torna) { e.stato = "attivo"; e.eredita = false; e.bp = e.bpMax; e.mp = e.mpMax; }
      else {
        const n = creaEroe(nuovoId(p), e.classe, e.giocatore, e.nome.replace(/ (II|III|IV|V)$/, "") + " II");
        daiScuole(n, e.scuole);
        p.eroi[k] = n;
      }
      return p;
    }
    case "ritira": { const e = eroe(p, z.eroe); if (e) { e.stato = "ritirato"; e.titolo = e.titolo ? `Lord/Lady, ${e.titolo}` : "Lord/Lady"; e.zaino = e.zaino.filter((o) => !(o.artefatto || o.tipo === "tesoro" || o.tipo === "artefatto")); e.oro = 0; } return p; }
    case "compra": {
      const e = eroe(p, z.eroe);
      if (!e || e.oro < z.prezzo) return p;
      e.oro -= z.prezzo;
      const o = daArticolo(z.o, nuovoId(p));
      e.zaino.push(o);
      if (o.mpMax) { e.mpMax += o.mpMax; e.mp += o.mpMax; }
      if (o.tipo === "armatura" && !e.zaino.some((x) => x.inUso && x.posto === o.posto)) impugna(e, o.id);
      return p;
    }
    case "vendi": { const e = eroe(p, z.eroe); if (e && leva(e, z.oggetto)) { e.oro += z.prezzo; e.stat.oro += z.prezzo; } return p; }
    case "impara": {
      const e = eroe(p, z.eroe);
      if (!e || e.oro < z.prezzo) return p;
      e.oro -= z.prezzo;
      if (z.tomo) e.tomi = Math.max(0, e.tomi - 1); else e.imparato = true;
      e.abilita.push({ id: z.id, nome: z.nome, nota: z.nota, usata: false });
      const m = trova(ABILITA, z.id)?.max;
      if (m?.bp) massimo(e, "bp", m.bp);
      if (m?.mp) massimo(e, "mp", m.mp);
      return p;
    }
    case "dimentica": {
      const e = eroe(p, z.eroe);
      if (!e || !e.abilita.some((a) => a.id === z.id)) return p;
      e.abilita = e.abilita.filter((a) => a.id !== z.id);
      const m = trova(ABILITA, z.id)?.max;
      if (m?.bp) massimo(e, "bp", -m.bp);
      if (m?.mp) massimo(e, "mp", -m.mp);
      return p;
    }
    case "prendi": {
      const e = eroe(p, z.eroe);
      if (e) dai(p, e, daArticolo(z.o, nuovoId(p)), z.usa);
      return p;
    }
    case "togli": { const e = eroe(p, z.eroe); const o = e && leva(e, z.oggetto); if (o) scrivi(p, `${e!.nome} lascia: ${o.nome}.`); return p; }
    case "passa": {
      const da = eroe(p, z.da), a = eroe(p, z.a_);
      if (!da || !a) return p;
      const o = leva(da, z.oggetto);
      if (o) { a.zaino.push(o); if (o.mpMax) { a.mpMax += o.mpMax; a.mp += o.mpMax; } scrivi(p, `${da.nome} passa ${o.nome} a ${a.nome}.`); }
      return p;
    }
    case "impugna": { const e = eroe(p, z.eroe); if (e) impugna(e, z.oggetto); return p; }
  }
  if (!i) return p;
  const attivo = eroeDiTurno(p);
  switch (z.a) {
    case "mov-tira": {
      if (!attivo) return p;
      const c = contoMovimento(p, attivo);
      const tot = z.dadi.reduce((a, b) => a + b, 0) + c.bonus;
      i.tiroMov = z.dadi; i.residuo = tot; i.mov = "in-corso"; i.mosso = true;
      scrivi(p, `${attivo.nome} muove: ${z.dadi.join(" + ")}${c.bonus ? ` + ${c.bonus}` : ""} = ${tot} caselle.`);
      return p;
    }
    case "mov-passi": i.residuo = Math.max(0, i.residuo + z.n); return p;
    case "mov-fine": i.mov = "fatto"; return p;
    case "azione": if (attivo) { usaAzione(p); scrivi(p, `${attivo.nome}: ${z.testo}`); } return p;
    case "turno-fine": chiudiTurno(p); avanza(p); return p;
    case "procedura": i.procedura = z.v; return p;
    case "porta-stanza": {
      const mappa = p.opzioni.mappa && Object.values(i.stanze).some((s) => s.stato === "coperta");
      i.procedura = { tipo: "stanza", passo: mappa ? 0 : 1, stanza: null, trappole: 0, mostri: 0, porta: null };
      return p;
    }
    case "stanza-aperta": {
      const pr = i.procedura;
      if (pr?.tipo !== "stanza") return p;
      const s = pr.stanza ? i.stanze[pr.stanza] : undefined;
      if (s) { s.stato = "esplorata"; i.mazzo = Math.max(0, i.mazzo - s.carte); s.carte = 0; }
      if (pr.porta === "corridoio") i.porteCorridoio++;
      else if (pr.porta && i.stanze[pr.porta]) i.stanze[pr.porta]!.porta = true;
      scrivi(p, `${attivo?.nome ?? "Il gruppo"} apre ${pr.stanza ? nomeStanza(pr.stanza) : "una stanza"}${pr.porta ? `; nuova porta verso ${pr.porta === "corridoio" ? "il corridoio" : nomeStanza(pr.porta)}` : ""}.`);
      i.procedura = null;
      return p;
    }
    case "porta-corridoio": {
      i.procedura = { tipo: "corridoio", passo: 0, porte: tuttoRaggiungibile(i) && Object.values(i.stanze).some((s) => s.stato !== "pietra") ? [] : [{ stanza: null, tiro: null, errante: "" }] };
      return p;
    }
    case "corridoio-fatto": {
      const pr = i.procedura;
      if (pr?.tipo !== "corridoio") return p;
      i.porteCorridoio = Math.max(0, i.porteCorridoio - 1);
      for (const d of pr.porte) if (d.stanza && i.stanze[d.stanza]) i.stanze[d.stanza]!.porta = true;
      const dove = pr.porte.filter((d) => d.stanza).map((d) => numeroStanza(d.stanza!));
      scrivi(p, `Porta sul corridoio: ${pr.porte.length === 0 ? "nessuna porta nuova" : `${pr.porte.length === 1 ? "una porta nuova" : "due porte nuove"}${dove.length ? ` (stanza ${dove.join(" e ")})` : ""}`}.`);
      i.procedura = null;
      return p;
    }
    case "cerca-mobile": {
      if (!attivo) return p;
      usaAzione(p);
      let arredo = z.arredo;
      if (!arredo && z.stanza && i.stanze[z.stanza]) { arredo = nuovoId(p); i.stanze[z.stanza]!.arredi.push({ id: arredo, tipo: z.mobile, cercato: false }); }
      const m = trova(MOBILIO, z.mobile);
      i.procedura = { tipo: "mobile", stanza: z.stanza, arredo, mobile: z.mobile, tiro: null, bonus: 0, voci: [], chiuse: [] };
      scrivi(p, `${attivo.nome} cerca: ${m?.nome.toLowerCase() ?? "un mobile"}${z.stanza ? `, ${nomeStanza(z.stanza)}` : ""}.`);
      return p;
    }
    case "mobile-tiro": {
      const pr = i.procedura;
      if (pr?.tipo !== "mobile") return p;
      pr.tiro = z.tiro; pr.chiuse = []; pr.voci = [];
      const e = trova(MOBILIO, pr.mobile)?.esiti?.find((x) => z.tiro + pr.bonus >= x.da && z.tiro + pr.bonus <= x.a);
      pr.voci = structuredClone(e?.effetti ?? []);
      scrivi(p, `Tiro ${z.tiro}${pr.bonus ? ` + ${pr.bonus}` : ""}: ${e?.testo ?? "niente"}`);
      return p;
    }
    case "voci": {
      const pr = i.procedura;
      if (pr?.tipo !== "mobile" && pr?.tipo !== "evento") return p;
      if (z.sola) pr.chiuse = pr.voci.map((_, n) => n);
      else chiudiVoce(i, z.chiudi);
      pr.voci.push(...structuredClone(z.aggiungi));
      for (const e of z.aggiungi) if (e.testo) { scrivi(p, e.testo); }
      return p;
    }
    case "mobile-fatto": {
      const pr = i.procedura;
      if (pr?.tipo !== "mobile") return p;
      const a = pr.stanza ? i.stanze[pr.stanza]?.arredi.find((x) => x.id === pr.arredo) : undefined;
      if (a) { a.cercato = !z.ancora; a.ancora = z.ancora; }
      i.procedura = null;
      return p;
    }
    case "cerca-tesoro": {
      if (!attivo) return p;
      usaAzione(p);
      const s = z.stanza ? i.stanze[z.stanza] : undefined;
      if (s) s.cercata.push(attivo.id);
      scrivi(p, `${attivo.nome} cerca tesori${z.stanza ? ` ne${nomeStanza(z.stanza)}` : ""}.`);
      return p;
    }
    case "porta-segreta": {
      if (!attivo) return p;
      usaAzione(p);
      if (z.trovata) { if (z.stanza && i.stanze[z.stanza]) i.stanze[z.stanza]!.porta = true; else i.porteCorridoio++; }
      scrivi(p, `${attivo.nome} cerca porte segrete: ${z.trovata ? `trovata${z.stanza ? `, verso ${nomeStanza(z.stanza)}` : ""}` : "niente"}.`);
      return p;
    }
    case "stanza":
      // La partenza è una sola: spostarla libera quella di prima.
      if (z.v.stato === "partenza") for (const s of Object.values(i.stanze)) if (s.stato === "partenza") s.stato = "esplorata";
      if (i.stanze[z.id]) Object.assign(i.stanze[z.id]!, z.v);
      return p;
    case "arredo": i.stanze[z.stanza]?.arredi.push({ id: nuovoId(p), tipo: z.tipo, cercato: false }); return p;
    case "arredo-togli": { const s = i.stanze[z.stanza]; if (s) s.arredi = s.arredi.filter((a) => a.id !== z.id); return p; }
    case "indizi": i.indizi = stringi(i.indizi + z.n, 0, 9); if (z.n > 0) scrivi(p, `Indizio trovato: sono ${i.indizi}.`, "bene"); return p;
    case "missione": Object.assign(i.missione, z.v); return p;
    case "mostro": {
      aggiungiMostri(p, z.m, z.n, !!z.subito);
      if (i.procedura?.tipo === "stanza") i.procedura.mostri += z.n;
      return p;
    }
    case "mostro-cambia": {
      const m = i.mostri.find((x) => x.id === z.id);
      if (m) { Object.assign(m, z.v); m.bp = Math.min(m.bp, m.bpMax); if (m.bp <= 0) uccidi(p, m, i.fase === "eroe" ? attivo : undefined); }
      return p;
    }
    case "mostro-via": i.mostri = i.mostri.filter((x) => x.id !== z.id); return p;
    case "mostro-agito": { const m = i.mostri.find((x) => x.id === z.id); if (m) { m.agito = true; if (m.salta) { m.salta = false; scrivi(p, `${m.nome} salta il turno.`); } } return p; }
    case "mostri-fine": for (const m of i.mostri) { m.agito = false; m.subito = false; m.salta = false; } avanza(p); return p;
    case "evento-tiro": {
      const scatta = z.n >= i.soglia;
      i.evento.tiro = z.n;
      scrivi(p, `Tiro eventi: ${z.n}. ${scatta ? "Si pesca!" : "Il dungeon tace."}`, scatta ? "male" : undefined);
      if (scatta) i.procedura = { tipo: "evento", carta: null, daPescare: i.cartePerEvento, voci: [], chiuse: [] };
      else i.evento.chiuso = true;
      return p;
    }
    case "evento-carta": {
      if (i.procedura?.tipo !== "evento") return p;
      i.procedura.carta = z.carta; i.procedura.chiuse = [];
      const c = trova(EVENTI, z.carta);
      i.procedura.voci = structuredClone(c?.effetti ?? []);
      if (c) scrivi(p, `Evento: ${c.nome}.`, "male");
      return p;
    }
    case "evento-risolto": {
      if (i.procedura?.tipo !== "evento") return p;
      i.procedura.daPescare--; i.procedura.carta = null; i.procedura.voci = []; i.procedura.chiuse = [];
      if (i.procedura.daPescare <= 0) { i.procedura = null; i.evento.chiuso = true; }
      return p;
    }
    case "duello": i.duello = z.v; return p;
    case "duello-cambia": if (i.duello) Object.assign(i.duello, z.v); return p;
    case "ferite": {
      const d = i.duello;
      if (!d) return p;
      const c = contoDuello(p, d);
      const chi = c.ae?.nome ?? c.am?.nome ?? d.att.nome ?? "L'attacco";
      const contro = c.de?.nome ?? c.dm?.nome ?? "nessuno";
      const astrale = c.am?.tipo === "astrale";
      scrivi(p, `${chi} attacca ${contro}: ${c.teschi} ${c.teschi === 1 ? "teschio" : "teschi"}, ${c.scudi} ${c.scudi === 1 ? "parata" : "parate"}${c.schivata ? ", schivata" : ""}. ${c.ferite === 0 ? "Nessun danno." : astrale ? `${c.ferite} artefatti distrutti.` : `${c.ferite} ${c.ferite === 1 ? "ferita" : "ferite"}.`}`, c.ferite ? (c.de ? "male" : "bene") : undefined);
      if (c.de) {
        c.de.mods = c.de.mods.filter((m) => m.durata !== "difesa");
        if (astrale) {
          for (let k = 0; k < c.ferite; k++) { const o = c.de.zaino.find((x) => x.artefatto || x.tipo === "artefatto"); if (o) { leva(c.de, o.id); scrivi(p, `Il Cacciatore Astrale distrugge ${o.nome}.`, "male"); } }
          if (p.eroi.every((e) => e.stato === "ritirato" || artefattiDi(e) === 0)) { i.mostri = i.mostri.filter((m) => m.tipo !== "astrale"); scrivi(p, "Senza più artefatti, il Cacciatore Astrale svanisce.", "bene"); }
        } else if (c.ferite) cambiaBp(p, c.de, -c.ferite, chi);
      }
      if (c.dm && c.ferite) {
        c.dm.dorme = false;
        c.dm.bp = Math.max(0, c.dm.bp - c.ferite);
        if (c.ae) c.ae.stat.inflitte += c.ferite;
        if (c.dm.bp === 0) uccidi(p, c.dm, c.ae ?? (i.fase === "eroe" ? attivo : undefined));
      }
      if (c.ae && d.att.dadi == null) c.ae.mods = c.ae.mods.filter((m) => m.durata !== "attacco");
      if (d.consuma) { if (i.doppio) i.doppio = false; else usaAzione(p); }
      if (c.am) { const m = i.mostri.find((x) => x.id === c.am!.id); if (m) { if (i.fase === "mostri") m.agito = true; m.subito = false; } }
      i.duello = null;
      return p;
    }
    case "lancia": {
      const e = eroe(p, z.eroe);
      const c = trova(CARTE_MAGIA, z.carta);
      const m = e?.magie.find((x) => x.id === z.carta);
      if (!e || !c || !m) return p;
      m.usata = true;
      const be = z.bersaglio ? eroe(p, z.bersaglio) : undefined;
      const bm = z.bersaglio ? i.mostri.find((x) => x.id === z.bersaglio) : undefined;
      scrivi(p, `${e.nome} lancia ${c.nome}${be ? ` su ${be.nome}` : bm ? ` su ${bm.nome}` : ""}.`);
      // Una cura lanciata in punto di morte e il Vento rapido non costano l'azione.
      if (e.stato === "attivo" && e.id === attivo?.id && i.fase === "eroe") usaAzione(p);
      if (c.tipo === "cura" && be) cambiaBp(p, be, c.cura ?? 4, c.nome);
      if (c.tipo === "mod" && be && c.mod) effetto(p, [be.id], { t: "mod", cosa: c.mod.cosa, v: c.mod.v, durata: c.mod.durata }, undefined, c.nome);
      if (c.tipo === "vento" && be) { if (be.id === attivo?.id) i.vento = true; else be.mods.push({ id: nuovoId(p), cosa: "mov", v: 2, fonte: c.nome, durata: "ferita" }); }
      if (c.tipo === "salta" && bm) bm.salta = true;
      if (c.tipo === "sonno" && bm) {
        if ((z.dadi ?? []).includes(6)) scrivi(p, `${bm.nome} resiste al sonno.`); else { bm.dorme = true; scrivi(p, `${bm.nome} si addormenta.`, "bene"); }
      }
      if (c.tipo === "danno" && bm) {
        const f = Math.max(0, (c.danno ?? 1) - (z.dadi ?? []).filter((n) => n >= 5).length);
        scrivi(p, f ? `${bm.nome} subisce ${f} ${f === 1 ? "ferita" : "ferite"}.` : `${bm.nome} resiste.`, f ? "bene" : undefined);
        if (f) { bm.dorme = false; bm.bp = Math.max(0, bm.bp - f); e.stat.inflitte += f; if (bm.bp === 0) uccidi(p, bm, e); }
      }
      if (c.tipo === "attacco" && bm)
        i.duello = { att: { tipo: "eroe", id: e.id, nome: c.nome, dadi: c.dadi ?? 5 }, dif: { tipo: "mostro", id: bm.id }, difesa: true, scelteA: {}, scelteD: {}, manA: 0, manD: 0, tiroA: null, tiroD: null, consuma: false };
      return p;
    }
    case "scarta-magia": {
      const e = eroe(p, z.eroe);
      const m = e?.magie.find((x) => x.id === z.carta);
      if (e && m) { m.usata = true; scrivi(p, `${e.nome} sacrifica ${trova(CARTE_MAGIA, z.carta)?.nome}: ${z.fonte} non ha effetto.`, "bene"); }
      return p;
    }
    case "effetto": effetto(p, z.eroi, z.e, z.valore, z.fonte); chiudiVoce(i, z.chiudi); return p;
    case "fonte-chiudi": chiudiVoce(i, z.n); return p;
    case "condizione": {
      const e = eroe(p, z.eroe);
      const c = CONDIZIONI[z.cond];
      if (!e || !c) return p;
      const libero = c.scudo ? z.faccia === "bianco" : z.dado >= 5;
      if (libero) { e.cond = e.cond.filter((x) => x.id !== z.cond); scrivi(p, `${e.nome} è di nuovo libero.`, "bene"); return p; }
      if (c.danno && z.dado <= 2) { if (c.danno === "bp") cambiaBp(p, e, -1, c.nome.toLowerCase()); else cambiaMp(p, e, -1, c.nome.toLowerCase()); }
      scrivi(p, `${e.nome} salta il turno.`);
      i.mov = "fatto"; i.azione = true;
      return p;
    }
    case "condizione-via": { const e = eroe(p, z.eroe); if (e) e.cond = e.cond.filter((c) => c.id !== z.cond); return p; }
    case "mod-via": { const e = eroe(p, z.eroe); if (e) e.mods = e.mods.filter((m) => m.id !== z.mod); return p; }
    case "bevi": {
      const e = eroe(p, z.eroe);
      const o = e?.zaino.find((x) => x.id === z.oggetto);
      if (!e || !o) return p;
      leva(e, o.id);
      scrivi(p, `${e.nome} beve ${o.nome}.`);
      for (const f of o.effetti ?? []) effetto(p, [e.id], f, f.dado ? z.valore : undefined, o.nome);
      return p;
    }
    case "abilita-usa": {
      const e = eroe(p, z.eroe);
      const a = e?.abilita.find((x) => x.id === z.id);
      if (!e || !a) return p;
      a.usata = true;
      scrivi(p, `${e.nome} usa ${a.nome}.`);
      if (z.id === "shout") i.urlo = e.id;
      return p;
    }
    case "cade": {
      const e = eroe(p, z.eroe);
      if (!e) return p;
      e.stato = "caduto"; e.bp = 0; e.cond = []; e.mods = []; e.abilita = []; e.eredita = e.zaino.length > 0 || e.oro > 0;
      scrivi(p, `${e.nome} è caduto.`, "male");
      if (!inGioco(p).some((x) => x.stato === "attivo" || x.stato === "morente")) concludi(p, "fallita");
      else if (i.fase === "eroe" && attivo?.id === e.id) avanza(p);
      return p;
    }
    case "eredita": {
      const e = eroe(p, z.eroe);
      if (!e) return p;
      const a = z.a_ ? eroe(p, z.a_) : undefined;
      if (a) { for (const o of e.zaino) { const x = { ...o, inUso: false }; a.zaino.push(x); if (o.mpMax) { a.mpMax += o.mpMax; a.mp += o.mpMax; } } a.oro += e.oro; scrivi(p, `${a.nome} raccoglie l'equipaggiamento di ${e.nome}.`); }
      else scrivi(p, `L'equipaggiamento di ${e.nome} è perduto.`, "male");
      e.zaino = []; e.oro = 0; e.eredita = false;
      return p;
    }
    case "bottino": { const b = i.bottini.find((x) => x.id === z.id); const e = b && eroe(p, b.eroe); if (b && e) cambiaOro(p, e, z.valore, b.fonte); i.bottini = i.bottini.filter((x) => x.id !== z.id); return p; }
    case "astrale": {
      const n = inGioco(p).reduce((t, e) => t + artefattiDi(e), 0);
      i.astrale = "fatto";
      if (z.valore <= n) { scrivi(p, `Tiro ${z.valore} su ${n} artefatti: arriva il Cacciatore Astrale!`, "male"); aggiungiMostri(p, mostroDa("astrale"), 1, true); }
      else scrivi(p, `Tiro ${z.valore} su ${n} artefatti: nessuno ha fiutato la magia.`);
      return p;
    }
    case "concludi": concludi(p, z.esito); return p;
    case "ricompensa": {
      if (!i.epilogo) return p;
      i.epilogo.ricompensa = z.dado; i.epilogo.premi = {};
      const r = ricompensa(z.dado);
      if (r.tipo === "mente" || r.tipo === "corpo") for (const e of inGioco(p)) if (e.stato === "attivo") cambiaOro(p, e, 300, "ricompensa di campagna");
      return p;
    }
    case "premio": {
      const e = eroe(p, z.eroe);
      if (!i.epilogo || !e || i.epilogo.ricompensa == null || i.epilogo.premi[z.eroe]) return p;
      i.epilogo.premi[z.eroe] = z.dado;
      const r = ricompensa(i.epilogo.ricompensa);
      if (z.dado === 6 && r.tipo === "mente") massimo(e, "mp", 1);
      if (z.dado === 6 && r.tipo === "corpo") massimo(e, "bp", 1);
      return p;
    }
    case "caccia-esito": {
      const c = p.campagna;
      if (!c) return p;
      c.caccia = z.vinta ? "vinta" : "persa";
      if (!z.vinta) c.ritorni++;
      const e = z.eroe ? eroe(p, z.eroe) : undefined;
      if (z.vinta && e) { e.fama++; e.titolo = e.titolo ? `${e.titolo}, Flagello` : "Flagello"; scrivi(p, `${e.nome} riceve il titolo di Flagello e +1 Fama.`, "oro"); }
      return p;
    }
    case "citta": {
      const ep = i.epilogo;
      p.cronaca.push({ titolo: i.missione.titolo, esito: ep?.esito ?? "ritirata", round: i.round, uccisi: i.uccisi.length, caduti: p.eroi.filter((e) => e.stato === "caduto").map((e) => e.nome), indizi: i.indizi, registro: i.registro });
      if (p.cronaca.length > 40) p.cronaca.shift();
      if (ep?.ricompensa === 6) for (const e of inGioco(p)) if (e.stato === "attivo" && !ep.premi[e.id]) e.tomi++;
      for (const e of p.eroi) {
        e.mods = []; e.cond = []; e.imparato = false;
        if (e.stato === "morente") e.stato = "attivo";
        if (e.stato === "attivo") { e.bp = e.bpMax; e.mp = e.mpMax; e.magie = e.magie.map((m) => ({ ...m, usata: false })); e.abilita = e.abilita.map((a) => ({ ...a, usata: false })); }
      }
      p.impresa = null; p.luogo = "citta"; p.emporio = null;
      return p;
    }
  }
  return p;
}

/* ---------- Domande che la guida deve porre prima di andare avanti ---------- */

export type Avviso =
  | { t: "morente"; eroe: Eroe }
  | { t: "eredita"; eroe: Eroe }
  | { t: "astrale" }
  | { t: "bottino"; id: string; eroe: Eroe; dado: string; fonte: string }
  | { t: "subito"; mostro: Mostro };

export function avvisi(p: Partita): Avviso[] {
  const i = p.impresa;
  if (!i || i.epilogo) return [];
  const out: Avviso[] = [];
  for (const e of p.eroi) if (e.stato === "morente") out.push({ t: "morente", eroe: e });
  for (const e of p.eroi) if (e.stato === "caduto" && e.eredita) out.push({ t: "eredita", eroe: e });
  if (i.astrale === "tira") out.push({ t: "astrale" });
  for (const b of i.bottini) { const e = eroe(p, b.eroe); if (e) out.push({ t: "bottino", id: b.id, eroe: e, dado: b.dado, fonte: b.fonte }); }
  if (i.fase === "eroe") for (const m of i.mostri) if (m.subito) out.push({ t: "subito", mostro: m });
  return out;
}
export { arma, ARTEFATTI };
