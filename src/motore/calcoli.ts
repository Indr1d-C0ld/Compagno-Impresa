import { ABILITA, CAMPAGNA, CARTE_MAGIA, CENTRALE, CENTRI, CLASSI, CONDIZIONI, PICCOLE, STANZE, SUL_CORRIDOIO, VICINE, trova } from "./dati.ts";
import type { Abilita, Bozza, CosaMod, Duello, Eroe, Faccia, Impresa, Mostro, Oggetto, Opzioni, Partita, Stanza } from "./tipi.ts";

/* ---------- Dadi ---------- */

/** Le sei facce del dado da combattimento, nell'ordine teschi, scudi bianchi, scudi neri. */
export function facceDado(d: Opzioni["dado"]): Faccia[] {
  return [
    ...Array<Faccia>(d.teschi).fill("teschio"),
    ...Array<Faccia>(d.bianchi).fill("bianco"),
    ...Array<Faccia>(d.neri).fill("nero"),
  ];
}
export const facciaDa = (n: number, d: Opzioni["dado"]): Faccia => facceDado(d)[n - 1] ?? "nero";

/** "2d6" → [2, 6] */
export function leggiDado(dado: string): [number, number] {
  const [n, f] = dado.split("d").map(Number);
  return [n || 1, f || 6];
}

/* ---------- Fama e campagna ---------- */

export const famaMedia = (fame: number[]) => (fame.length ? Math.ceil(fame.reduce((a, b) => a + b, 0) / fame.length) : 0);

export type Difficolta = { media: number; dd: number; ad: number; trappole: number; bp: number; eroeInPiu: boolean; gemello: boolean; righe: string[] };
export function difficolta(media: number): Difficolta {
  return {
    media, dd: media >= 2 ? 1 : 0, ad: media >= 3 ? 1 : 0, trappole: media >= 4 ? 1 : 0, bp: media >= 5 ? 1 : 0,
    eroeInPiu: media >= 6, gemello: media >= 7,
    righe: CAMPAGNA.difficolta.filter((r) => media >= r.fama).map((r) => r.testo),
  };
}
export const inGioco = (p: Partita) => p.eroi.filter((e) => e.stato !== "ritirato");
export const difficoltaDi = (p: Partita) => difficolta(famaMedia(inGioco(p).map((e) => e.fama)));
export const durataCampagna = (dado: number) => Math.ceil(dado / 2) + 6;
export const pianoDelMale = (d1: number, d2: number) => CAMPAGNA.piani[d1 - 1]?.[Math.ceil(d2 / 2) - 1] ?? "";
export const ricompensa = (dado: number) => CAMPAGNA.ricompense.find((r) => dado >= r.da && dado <= r.a)!;

/* ---------- Mazzo e tabellone ---------- */

export function eroiPerMazzo(p: Partita) {
  return Math.min(6, Math.max(1, inGioco(p).length + (difficoltaDi(p).eroeInPiu ? 1 : 0)));
}
export const rigaMazzo = (eroi: number) => CAMPAGNA.mazzo[Math.min(6, Math.max(1, eroi)) - 1]!;
export function contoMazzo(p: Partita, b: Bozza) {
  const eroi = eroiPerMazzo(p);
  const r = rigaMazzo(eroi);
  const totale = b.extra == null ? null : r.base + b.extra + 4;
  const centro = b.teschi.centro ? eroi : 0;
  const piccole = (b.teschi.a ? 1 : 0) + (b.teschi.b ? 1 : 0);
  return { ...r, eroi, totale, centro, piccole, altre: totale == null ? null : totale - centro - piccole };
}

export const stanzaVuota = (): Stanza => ({ stato: "pietra", carte: 0, porta: false, cercata: [], arredi: [] });

/** Propone una disposizione compatta: stanza iniziale a caso, carte nelle stanze più vicine. `caso` restituisce [0,1). */
export function disponi(p: Partita, b: Bozza, caso: () => number, inizio?: string): Record<string, Stanza> {
  const conto = contoMazzo(p, b);
  const speciali: string[] = [CENTRALE, ...PICCOLE];
  const normali = STANZE.filter((s) => !speciali.includes(s));
  const partenza = inizio && normali.includes(inizio) ? inizio : normali[Math.floor(caso() * normali.length)]!;
  const out: Record<string, Stanza> = Object.fromEntries(STANZE.map((s) => [s, stanzaVuota()]));
  out[partenza]!.stato = "partenza";
  const metti = (s: string, n: number) => { if (n > 0) { out[s]!.stato = "coperta"; out[s]!.carte = n; } };
  metti(CENTRALE, conto.centro);
  metti(PICCOLE[0], b.teschi.a ? 1 : 0);
  metti(PICCOLE[1], b.teschi.b ? 1 : 0);
  const c0 = CENTRI[partenza]!;
  const ordine = normali
    .filter((s) => s !== partenza)
    .map((s) => ({ s, d: Math.hypot(CENTRI[s]!.x - c0.x, CENTRI[s]!.y - c0.y) + caso() * 7 }))
    .sort((a, z) => a.d - z.d);
  let resto = conto.altre ?? 0;
  const servono = Math.ceil(resto / conto.perStanza);
  const scelte = ordine.slice(0, Math.max(servono, Math.min(ordine.length, servono + Math.floor(caso() * 3))));
  // Una carta a stanza, poi si riempie: nessuna stanza scelta resta vuota.
  for (let giro = 0; giro < conto.perStanza && resto > 0; giro++)
    for (const { s } of scelte) if (resto > 0) { metti(s, out[s]!.carte + 1); resto--; }
  return out;
}

/** Dove possono dare le due porte della stanza iniziale. */
export function porteIniziali(stanze: Record<string, Stanza>): string[] {
  const inizio = statoMappa(stanze).partenza;
  if (!inizio) return [];
  return [...VICINE[inizio]!.filter((s) => stanze[s]?.stato === "coperta"), ...(SUL_CORRIDOIO.has(inizio) ? ["corridoio"] : [])];
}

export function statoMappa(stanze: Record<string, Stanza>) {
  const voci = Object.entries(stanze);
  const coperte = voci.filter(([, s]) => s.stato === "coperta");
  return {
    coperte: coperte.map(([k]) => k),
    carte: coperte.reduce((n, [, s]) => n + s.carte, 0),
    esplorate: voci.filter(([, s]) => s.stato === "esplorata").map(([k]) => k),
    partenza: voci.find(([, s]) => s.stato === "partenza")?.[0] ?? null,
    senzaPorta: coperte.filter(([, s]) => !s.porta).map(([k]) => k),
  };
}
/** Le porte nuove sono facoltative quando ogni stanza con carte ha già una porta nota. */
export const tuttoRaggiungibile = (i: Impresa) => statoMappa(i.stanze).senzaPorta.length === 0;
/** Una porta segreta si trova solo se non esiste altro modo di andare avanti. */
export function bloccati(i: Impresa) {
  const m = statoMappa(i.stanze);
  return m.coperte.length > 0 && m.senzaPorta.length === m.coperte.length && i.porteCorridoio === 0;
}

/* ---------- Eroi ---------- */

export const classe = (e: Eroe) => trova(CLASSI, e.classe) ?? CLASSI[4]!;
export const vivo = (e: Eroe | undefined): e is Eroe => !!e && e.stato === "attivo";
export const arma = (e: Eroe): Oggetto | undefined => e.zaino.find((o) => o.tipo === "arma" && o.inUso) ?? e.zaino.find((o) => o.tipo === "arma");
export const haAbilita = (e: Eroe, id: string) => e.abilita.some((a) => a.id === id);
export const sotto = (e: Eroe) => e.bp <= e.bpMax / 2;
export const disinnesca = (e: Eroe): "nano" | "attrezzi" | null =>
  classe(e).disinnesca ? "nano" : e.zaino.some((o) => o.rif === "attrezzi") ? "attrezzi" : null;
/** Il nano fallisce con lo scudo nero, chi usa gli attrezzi con il teschio. */
export const disinnescoFallito = (come: "nano" | "attrezzi", f: Faccia) => (come === "nano" ? f === "nero" : f === "teschio");
export const artefattiDi = (e: Eroe) => e.zaino.filter((o) => o.artefatto || o.tipo === "artefatto").length;
export const eroeDiTurno = (p: Partita): Eroe | undefined => p.eroi.find((e) => e.id === p.impresa?.ordine[p.impresa.turno]);
export const vietatoA = (o: { vietato?: string[]; solo?: string[] }, e: Eroe) => !!o.vietato?.includes(e.classe) || (!!o.solo && !o.solo.includes(e.classe));

export type VoceDadi = { chiave: string; nome: string; v: number; attiva: boolean; scelta?: boolean; nota?: string };
export type Conto = { voci: VoceDadi[]; totale: number; fisso?: string };
const somma = (voci: VoceDadi[], min: number) => Math.max(min, voci.reduce((n, v) => n + (v.attiva ? v.v : 0), 0));

const modVoci = (e: Eroe, cosa: CosaMod): VoceDadi[] => e.mods.filter((m) => m.cosa === cosa).map((m) => ({ chiave: `m${m.id}`, nome: m.fonte, v: m.v, attiva: true }));
const abilitaDi = (e: Eroe): Abilita[] => e.abilita.map((a) => trova(ABILITA, a.id)).filter((a): a is Abilita => !!a);

/** `null` = non determinabile dall'app, decide il tavolo. */
function vale(auto: string | undefined, e: Eroe, i: Impresa, w: Oggetto | undefined, bersaglio: Mostro | undefined): boolean | null {
  const fermo = !i.mosso;
  if (auto === "meta-corpo") return sotto(e);
  if (auto === "non-morto") return !!bersaglio?.nonMorto;
  if (auto === "ferito") return !!bersaglio && bersaglio.bp < bersaglio.bpMax;
  if (auto === "fermo-distanza") return fermo && !!w?.distanza;
  if (auto === "fermo-mischia") return fermo && !w?.distanza;
  return null;
}

export function contoAttacco(p: Partita, e: Eroe, w: Oggetto | undefined, bersaglio?: Mostro, scelte: Record<string, boolean> = {}): Conto {
  const i = p.impresa!;
  if (e.mp <= 0) return { voci: [{ chiave: "mente", nome: "Mente a zero", v: 1, attiva: true }], totale: 1, fisso: "Mente a zero: un solo dado attacco." };
  const voci: VoceDadi[] = [{ chiave: "arma", nome: w?.nome ?? "A mani nude", v: w?.dadi ?? 1, attiva: true }];
  if (w?.controNonMorti && bersaglio?.nonMorto) voci.push({ chiave: "sacra", nome: "Contro i non morti", v: w.controNonMorti, attiva: true });
  voci.push(...modVoci(e, "ad"));
  if (i.carneficina) voci.push({ chiave: "carneficina", nome: "Carneficina", v: 1, attiva: true });
  for (const a of abilitaDi(e)) {
    if (!a.mod || a.mod.cosa !== "ad") continue;
    const v = vale(a.auto, e, i, w, bersaglio);
    if (v === false) continue;
    voci.push({ chiave: a.id, nome: a.nome, v: a.mod.v, attiva: scelte[a.id] ?? v === true, scelta: v === null, nota: a.nota });
  }
  if (e.cond.some((c) => c.id === "fossa")) voci.push({ chiave: "fossa", nome: "Nella fossa", v: -1, attiva: true });
  return { voci, totale: somma(voci, 1) };
}

export function contoDifesa(e: Eroe, scelte: Record<string, boolean> = {}): Conto {
  const cond = e.cond.map((c) => CONDIZIONI[c.id]);
  if (cond.some((c) => c?.intoccabile)) return { voci: [], totale: 0, fisso: "In stasi: è invulnerabile." };
  if (cond.some((c) => c?.indifeso)) return { voci: [], totale: 0, fisso: "Addormentato: non si difende." };
  if (e.mp <= 0) return { voci: [{ chiave: "mente", nome: "Mente a zero", v: 2, attiva: true }], totale: 2, fisso: "Mente a zero: due dadi difesa." };
  const voci: VoceDadi[] = [{ chiave: "base", nome: "Base", v: e.dd, attiva: true }];
  const w = arma(e);
  for (const o of e.zaino) {
    if (!o.inUso || !o.dd) continue;
    if (o.posto === "scudo" && w?.dueMani) continue;
    voci.push({ chiave: o.id, nome: o.nome, v: o.dd, attiva: true });
  }
  voci.push(...modVoci(e, "dd"));
  for (const a of abilitaDi(e)) {
    if (!a.modDifesa) continue;
    const v = a.auto === "meta-corpo" ? sotto(e) : null;
    if (v === false) continue;
    voci.push({ chiave: a.id, nome: a.nome, v: a.modDifesa, attiva: scelte[a.id] ?? v === true, scelta: v === null, nota: a.nota });
  }
  if (e.cond.some((c) => c.id === "fossa")) voci.push({ chiave: "fossa", nome: "Nella fossa", v: -1, attiva: true });
  return { voci, totale: somma(voci, 1) };
}

export type ContoMovimento = { voci: VoceDadi[]; dadi: number; bonus: number; sicuro: boolean; nota: string };
export function contoMovimento(p: Partita, e: Eroe): ContoMovimento {
  const i = p.impresa!;
  const voci: VoceDadi[] = [];
  let dadi: number;
  if (e.mp <= 0) {
    dadi = 1;
    voci.push({ chiave: "mente", nome: "Mente a zero", v: 1, attiva: true });
  } else {
    voci.push({ chiave: "base", nome: "Base", v: 2, attiva: true });
    const lenta = e.zaino.find((o) => o.inUso && o.movMax != null);
    if (lenta) voci.push({ chiave: lenta.id, nome: lenta.nome, v: lenta.movMax! - 2, attiva: true });
    voci.push(...modVoci(e, "mov"));
    dadi = somma(voci, 1);
  }
  if (i.vento) { voci.push({ chiave: "vento", nome: "Vento rapido", v: dadi, attiva: true }); dadi *= 2; }
  const bonus = haAbilita(e, "strider") ? 3 : 0;
  const sicuro = p.opzioni.passoSicuro && i.modo === "solo" && i.mostri.length === 0;
  return { voci, dadi, bonus, sicuro, nota: sicuro ? "Nessun mostro in campo: ogni dado vale 4, senza tirare." : "" };
}

/* ---------- Mostri ---------- */

export function statMostro(p: Partita, m: Mostro) {
  const d = difficoltaDi(p);
  const i = p.impresa;
  return {
    mv: m.mv,
    ad: m.ad + d.ad + (i?.carneficina ? 1 : 0),
    dd: m.dorme ? 0 : Math.max(0, m.dd + d.dd - (i?.urlo ? 1 : 0)),
  };
}

export function copione(m: Mostro): string[] {
  const parita = "A pari distanza sceglie il giocatore più giovane.";
  const mischia = ["Si avvicina e, se può, attacca l'eroe più vicino con una casella libera accanto.", parita, "Se attraversa eroi o muri, punta invece il più lontano."];
  if (m.stile === "magia" && m.incantesimi > 0)
    return ["Lancia un incantesimo a caso fra quelli rimasti, muovendosi come un tiratore.", "Se non può lanciare, per esempio senza linea di vista, combatte in mischia."];
  if (m.stile === "magia") return ["Incantesimi finiti: ora combatte in mischia.", ...mischia];
  if (m.stile === "distanza")
    return ["Se può, attacca il più vicino e poi si allontana il più possibile.", "Altrimenti si porta il più lontano possibile restando in vista di un eroe, e attacca.", parita];
  return mischia;
}

/* ---------- Probabilità ---------- */

function binomiale(n: number, q: number): number[] {
  let dist = [1];
  for (let k = 0; k < n; k++) {
    const nuovo = Array<number>(dist.length + 1).fill(0);
    dist.forEach((x, j) => { nuovo[j]! += x * (1 - q); nuovo[j + 1]! += x * q; });
    dist = nuovo;
  }
  return dist;
}
/** Distribuzione delle ferite: indice = ferite, valore = probabilità. */
export function distribuzioneFerite(attacco: number, difesa: number, chiPara: "bianco" | "nero", dado: Opzioni["dado"]): number[] {
  const colpi = binomiale(Math.max(0, attacco), dado.teschi / 6);
  const parate = binomiale(Math.max(0, difesa), (chiPara === "bianco" ? dado.bianchi : dado.neri) / 6);
  const out = Array<number>(colpi.length).fill(0);
  colpi.forEach((a, i) => parate.forEach((b, j) => { out[Math.max(0, i - j)]! += a * b; }));
  return out;
}
export function previsione(attacco: number, difesa: number, chiPara: "bianco" | "nero", bp: number, dado: Opzioni["dado"]) {
  const d = distribuzioneFerite(attacco, difesa, chiPara, dado);
  return {
    media: d.reduce((s, q, k) => s + q * k, 0),
    aSegno: 1 - (d[0] ?? 0),
    abbatte: d.reduce((s, q, k) => s + (k >= bp ? q : 0), 0),
  };
}

/** Dadi e dati del duello in corso, pronti per l'interfaccia. */
export function contoDuello(p: Partita, d: Duello) {
  const i = p.impresa!;
  const ae = d.att.tipo === "eroe" ? p.eroi.find((e) => e.id === d.att.id) : undefined;
  const am = d.att.tipo === "mostro" ? i.mostri.find((m) => m.id === d.att.id) : undefined;
  const de = d.dif?.tipo === "eroe" ? p.eroi.find((e) => e.id === d.dif!.id) : undefined;
  const dm = d.dif?.tipo === "mostro" ? i.mostri.find((m) => m.id === d.dif!.id) : undefined;
  const w = ae ? (ae.zaino.find((o) => o.id === d.arma) ?? arma(ae)) : undefined;
  let attacco: Conto;
  if (d.att.dadi != null) attacco = { voci: [{ chiave: "fisso", nome: d.att.nome ?? "Attacco", v: d.att.dadi, attiva: true }], totale: d.att.dadi };
  else if (ae) attacco = contoAttacco(p, ae, w, dm, d.scelteA);
  else if (am) {
    const diff = difficoltaDi(p);
    const voci: VoceDadi[] = [{ chiave: "base", nome: am.nome, v: am.ad, attiva: true }];
    if (diff.ad) voci.push({ chiave: "fama", nome: "Fama", v: diff.ad, attiva: true });
    if (i.carneficina) voci.push({ chiave: "carneficina", nome: "Carneficina", v: 1, attiva: true });
    attacco = { voci, totale: somma(voci, 0) };
  } else attacco = { voci: [], totale: 0 };
  let difesa: Conto = { voci: [], totale: 0 };
  if (de) difesa = contoDifesa(de, d.scelteD);
  else if (dm) {
    const diff = difficoltaDi(p);
    if (dm.dorme) difesa = { voci: [], totale: 0, fisso: "Dorme: non si difende." };
    else {
      const voci: VoceDadi[] = [{ chiave: "base", nome: dm.nome, v: dm.dd, attiva: true }];
      if (diff.dd) voci.push({ chiave: "fama", nome: "Fama", v: diff.dd, attiva: true });
      if (i.urlo) voci.push({ chiave: "urlo", nome: "Urlo minaccioso", v: -1, attiva: true });
      difesa = { voci, totale: somma(voci, 0) };
    }
  }
  if (!d.difesa && !difesa.fisso) difesa = { voci: [], totale: 0, fisso: "Contro questo colpo non ci si difende." };
  const dadiA = Math.max(0, attacco.totale + d.manA);
  const dadiD = difesa.fisso && difesa.voci.length === 0 ? 0 : Math.max(0, difesa.totale + d.manD);
  const para: "bianco" | "nero" = de ? "bianco" : "nero";
  const teschi = d.tiroA?.filter((f) => f === "teschio").length ?? 0;
  const scudi = d.tiroD?.filter((f) => f === para).length ?? 0;
  const invulnerabile = !!de?.cond.some((c) => CONDIZIONI[c.id]?.intoccabile);
  const schivata = !!de && haAbilita(de, "dodge") && dadiD <= 3 && scudi >= 2;
  const ferite = invulnerabile || schivata ? 0 : Math.max(0, teschi - scudi);
  const bp = de?.bp ?? dm?.bp ?? 0;
  return { ae, am, de, dm, w, attacco, difesa, dadiA, dadiD, para, teschi, scudi, ferite, schivata, invulnerabile, bp, previsione: previsione(dadiA, invulnerabile ? 99 : dadiD, para, bp, p.opzioni.dado) };
}

/* ---------- Abilità ---------- */

export const LIMITE_ABILITA = 3;
export const LIMITE_CATEGORIA = 2;
export const costoAbilita = (e: Eroe) => CAMPAGNA.costiAbilita[e.abilita.length] ?? null;
/** Motivi per cui l'eroe non può imparare l'abilità. Vuoto = si può. */
export function ostacoli(e: Eroe, a: Abilita): string[] {
  const no: string[] = [];
  if (haAbilita(e, a.id)) no.push("La conosce già");
  if (e.abilita.length >= LIMITE_ABILITA) no.push("Ha già tre abilità");
  if (abilitaDi(e).filter((x) => x.cat === a.cat).length >= LIMITE_CATEGORIA) no.push("Ne ha già due di questa categoria");
  if (a.req.bpMin && e.bpMax < a.req.bpMin) no.push(`Servono almeno ${a.req.bpMin} Corpo`);
  if (a.req.bpMax && e.bpMax > a.req.bpMax) no.push(`Al massimo ${a.req.bpMax} Corpo`);
  if (a.req.mpMin && e.mpMax < a.req.mpMin) no.push(`Servono almeno ${a.req.mpMin} Mente`);
  if (a.req.magia && e.scuole.length === 0) no.push("Serve saper lanciare incantesimi");
  if (a.req.scuola && !e.scuole.includes(a.req.scuola)) no.push(`Servono gli incantesimi di ${a.req.scuola}`);
  if (a.req.disinnesca && !disinnesca(e)) no.push("Deve saper disinnescare le trappole");
  return no;
}

export const carteDi = (e: Eroe) => e.magie.map((m) => ({ ...m, carta: trova(CARTE_MAGIA, m.id)! })).filter((m) => m.carta);
/** Dove, nell'ordine di gioco, agiscono i mostri: dopo il più anziano, o in fondo se c'è Zargon. */
export function dopoChi(p: Partita): number {
  const i = p.impresa!;
  const fine = i.ordine.length - 1;
  if (i.modo !== "solo") return fine;
  const g = p.eroi.find((e) => e.id === i.anziano)?.giocatore;
  let k = -1;
  i.ordine.forEach((id, n) => { if (p.eroi.find((e) => e.id === id)?.giocatore === g) k = n; });
  return k < 0 ? fine : k;
}
export const ordineDa = (ids: string[], primo: string) => {
  const k = Math.max(0, ids.indexOf(primo));
  return [...ids.slice(k), ...ids.slice(0, k)];
};
