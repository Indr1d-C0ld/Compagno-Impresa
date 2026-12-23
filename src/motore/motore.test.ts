import test from "node:test";
import assert from "node:assert/strict";
import { ABILITA, ARMERIA, ASSAGGI, EVENTI, MOBILIO, POZIONI, trova } from "./dati.ts";
import { bloccati, contoAttacco, contoDifesa, contoDuello, contoMazzo, contoMovimento, difficolta, disponi, dopoChi, durataCampagna, eroeDiTurno, eroiPerMazzo, facciaDa, facceDado, famaMedia, ordineDa, ostacoli, porteIniziali, previsione, ricompensa, statMostro, statoMappa } from "./calcoli.ts";
import { avvisi, creaPartita, mostroDa, OPZIONI, riduci, type Azione } from "./partita.ts";
import type { Duello, Effetto, Faccia, Partita } from "./tipi.ts";

const nuova = (tipo: "singola" | "campagna" = "singola") => creaPartita("p", "Prova", tipo, 0);
const fai = (p: Partita, ...z: Azione[]) => z.reduce(riduci, p);
const dentro = (v: Record<string, unknown> = {}, tipo: "singola" | "campagna" = "singola") => fai(nuova(tipo), { a: "bozza", v }, { a: "entra" });
const duello = (v: Partial<Duello>): Duello => ({ att: { tipo: "eroe", id: "e1" }, dif: null, difesa: true, scelteA: {}, scelteD: {}, manA: 0, manD: 0, tiroA: null, tiroD: null, consuma: true, ...v });
const facce = (t: number, b = 0, n = 0): Faccia[] => [...Array<Faccia>(t).fill("teschio"), ...Array<Faccia>(b).fill("bianco"), ...Array<Faccia>(n).fill("nero")];
const turno = (p: Partita) => eroeDiTurno(p)!.id;

test("il dado ha tre teschi, due scudi bianchi e uno nero", () => {
  assert.deepEqual(facceDado(OPZIONI.dado), facce(3, 2, 1));
  assert.deepEqual([1, 2, 3, 4, 5, 6].map((n) => facciaDa(n, OPZIONI.dado)), facce(3, 2, 1));
});

test("l'ordine è circolare: chi comincia terzo dà C, D, A, B", () => {
  assert.deepEqual(ordineDa(["A", "B", "C", "D"], "C"), ["C", "D", "A", "B"]);
  assert.deepEqual(dentro({ primo: "e3" }).impresa!.ordine, ["e3", "e4", "e1", "e2"]);
});

test("i mostri agiscono dopo il più anziano, una volta per round", () => {
  let p = dentro({ primo: "e1", anziano: "e2" });
  p = fai(p, { a: "mostro", m: mostroDa("goblin"), n: 1 }, { a: "turno-fine" });
  assert.equal(turno(p), "e2");
  p = fai(p, { a: "turno-fine" });
  assert.equal(p.impresa!.fase, "mostri");
  assert.equal(p.impresa!.evento.chiuso, true, "con mostri in campo non si tira per gli eventi");
  p = fai(p, { a: "mostri-fine" });
  assert.deepEqual([p.impresa!.fase, turno(p), p.impresa!.round], ["eroe", "e3", 1]);
  p = fai(p, { a: "turno-fine" }, { a: "turno-fine" });
  assert.deepEqual([p.impresa!.fase, turno(p), p.impresa!.round], ["eroe", "e1", 2]);
});

test("se l'anziano guida più eroi, i mostri aspettano l'ultimo dei suoi", () => {
  let p = fai(nuova(), { a: "eroe", id: "e4", v: { giocatore: 2 } }, { a: "bozza", v: { primo: "e1", anziano: "e2" } }, { a: "entra" });
  assert.equal(dopoChi(p), 3);
  p = fai(nuova(), { a: "bozza", v: { modo: "zargon", anziano: "e1" } }, { a: "entra" });
  assert.equal(dopoChi(p), 3, "con Zargon i mostri chiudono il round");
});

test("senza mostri si tira per gli eventi una sola volta per round", () => {
  let p = fai(dentro({ anziano: "e1" }), { a: "turno-fine" });
  assert.deepEqual([p.impresa!.fase, p.impresa!.evento.chiuso], ["mostri", false]);
  const quieto = fai(p, { a: "evento-tiro", n: 4 });
  assert.equal(quieto.impresa!.procedura, null);
  assert.equal(quieto.impresa!.evento.chiuso, true);
  p = fai(p, { a: "evento-tiro", n: 5 });
  assert.equal(p.impresa!.procedura?.tipo, "evento");
  p = fai(p, { a: "evento-carta", carta: EVENTI[0]!.id }, { a: "evento-risolto" }, { a: "mostri-fine" });
  let tiri = 0;
  for (let k = 0; k < 4; k++) { p = fai(p, { a: "turno-fine" }); if (p.impresa!.fase === "mostri") { tiri++; p = fai(p, { a: "evento-tiro", n: 1 }, { a: "mostri-fine" }); } }
  assert.equal(tiri, 1);
});

test("senza modulo eventi e senza mostri il turno dei mostri si salta", () => {
  const p = fai(dentro({ anziano: "e1", moduli: { eventi: false, mobilio: true, artefatti: true, abilita: true } }), { a: "turno-fine" });
  assert.deepEqual([p.impresa!.fase, turno(p)], ["eroe", "e2"]);
});

test("un eroe caduto si salta, ma i mostri agiscono lo stesso", () => {
  let p = fai(dentro({ anziano: "e2" }), { a: "mostro", m: mostroDa("orco"), n: 1 }, { a: "eroe", id: "e2", v: { bp: 0 } });
  assert.equal(avvisi(p)[0]?.t, "morente");
  p = fai(p, { a: "cade", eroe: "e2" });
  assert.equal(avvisi(p)[0]?.t, "eredita");
  p = fai(p, { a: "eredita", eroe: "e2", a_: "e1" }, { a: "turno-fine" });
  assert.equal(p.impresa!.fase, "mostri");
  p = fai(p, { a: "mostri-fine" });
  assert.equal(turno(p), "e3");
  assert.equal(p.eroi[0]!.zaino.length, 2, "il barbaro ha raccolto l'arma del nano");
});

test("chi muore nel proprio turno passa la mano; tutti caduti = impresa fallita", () => {
  let p = fai(dentro({ anziano: "e4" }), { a: "eroe", id: "e1", v: { bp: 0 } }, { a: "cade", eroe: "e1" });
  assert.equal(turno(p), "e2");
  for (const id of ["e2", "e3", "e4"]) p = fai(p, { a: "eroe", id, v: { bp: 0 } }, { a: "cade", eroe: id });
  assert.equal(p.impresa!.epilogo?.esito, "fallita");
});

test("porta sul corridoio: zero porte se tutto è raggiungibile, due se servono", () => {
  const b = nuova();
  const stanze = structuredClone(b.bozza!.stanze);
  Object.assign(stanze.A!, { stato: "partenza" });
  Object.assign(stanze.B!, { stato: "coperta", carte: 2 });
  Object.assign(stanze.C!, { stato: "coperta", carte: 1 });
  let p = fai(b, { a: "bozza", v: { stanze } }, { a: "entra" });
  assert.equal(bloccati(p.impresa!), true);
  p = fai(p, { a: "porta-corridoio" });
  assert.equal(p.impresa!.procedura?.tipo === "corridoio" && p.impresa!.procedura.porte.length, 1);
  p = fai(p, { a: "procedura", v: { tipo: "corridoio", passo: 1, porte: [{ stanza: "B", tiro: "teschio", errante: "mostro" }, { stanza: "C", tiro: "teschio", errante: "vuoto" }] } }, { a: "corridoio-fatto" });
  assert.deepEqual(statoMappa(p.impresa!.stanze).senzaPorta, []);
  p = fai(p, { a: "porta-corridoio" });
  assert.equal(p.impresa!.procedura?.tipo === "corridoio" && p.impresa!.procedura.porte.length, 0);
});

test("aprire una stanza toglie le sue carte dal mazzo", () => {
  const b = nuova();
  const stanze = structuredClone(b.bozza!.stanze);
  Object.assign(stanze.B!, { stato: "coperta", carte: 3 });
  let p = fai(b, { a: "bozza", v: { stanze } }, { a: "entra" }, { a: "porta-stanza" });
  assert.equal(p.impresa!.mazzo, 3);
  p = fai(p, { a: "procedura", v: { tipo: "stanza", passo: 4, stanza: "B", trappole: 1, mostri: 0, porta: "corridoio" } }, { a: "stanza-aperta" });
  assert.deepEqual([p.impresa!.stanze.B!.stato, p.impresa!.mazzo, p.impresa!.porteCorridoio], ["esplorata", 0, 1]);
});

test("la distribuzione sul tabellone usa tutte le carte e rispetta i limiti", () => {
  for (let seme = 1; seme <= 200; seme++) {
    let x = seme * 7919;
    const caso = () => (x = (x * 48271) % 2147483647) / 2147483647;
    const p = nuova();
    Object.assign(p.bozza!, { extra: 1 + (seme % 6), teschi: { centro: seme % 2 === 0, a: seme % 3 === 0, b: seme % 5 === 0 } });
    const c = contoMazzo(p, p.bozza!);
    const s = disponi(p, p.bozza!, caso);
    assert.equal(Object.values(s).reduce((n, y) => n + y.carte, 0), c.totale);
    assert.equal(Object.values(s).filter((y) => y.stato === "partenza").length, 1);
    for (const [id, y] of Object.entries(s)) if (id !== "K") assert.ok(y.carte <= c.perStanza, `${id} ha ${y.carte} carte`);
  }
});

test("Mente a zero: 1 dado attacco, 2 difesa, 1 movimento che senza mostri vale 4", () => {
  const p = fai(dentro(), { a: "eroe", id: "e1", v: { mp: 0 } });
  const e = p.eroi[0]!;
  assert.deepEqual([contoAttacco(p, e, e.zaino[0]).totale, contoDifesa(e).totale], [1, 2]);
  const m = contoMovimento(p, e);
  assert.deepEqual([m.dadi, m.sicuro], [1, true]);
  assert.equal(fai(p, { a: "mov-tira", dadi: Array(m.dadi).fill(4) }).impresa!.residuo, 4);
  assert.equal(contoMovimento(fai(p, { a: "mostro", m: mostroDa("goblin"), n: 1 }), e).sicuro, false);
});

test("duello: scudi bianchi per gli eroi, neri per i mostri", () => {
  let p = fai(dentro(), { a: "mostro", m: mostroDa("orco"), n: 1 });
  const id = p.impresa!.mostri[0]!.id;
  p = fai(p, { a: "duello", v: duello({ dif: { tipo: "mostro", id }, tiroA: facce(2, 1), tiroD: facce(0, 1, 1) }) });
  const c = contoDuello(p, p.impresa!.duello!);
  assert.deepEqual([c.dadiA, c.dadiD, c.ferite], [3, 2, 1]);
  p = fai(p, { a: "ferite" });
  assert.equal(p.impresa!.mostri.length, 0);
  assert.equal(p.eroi[0]!.stat.uccisioni, 1);
  assert.equal(p.impresa!.azione, true);
  p = fai(p, { a: "duello", v: duello({ att: { tipo: "altro", id: "", nome: "Masso", dadi: 3 }, dif: { tipo: "eroe", id: "e4" }, tiroA: facce(3), tiroD: facce(0, 1, 1), consuma: false }) });
  assert.equal(contoDuello(p, p.impresa!.duello!).ferite, 2);
  assert.equal(fai(p, { a: "ferite" }).eroi[3]!.bp, 2);
});

test("la probabilità di colpire coincide con il conto a mano", () => {
  // 1 dado contro 1 scudo nero: 1/2 × 5/6
  assert.ok(Math.abs(previsione(1, 1, "nero", 1, OPZIONI.dado).aSegno - 5 / 12) < 1e-9);
  assert.ok(Math.abs(previsione(3, 0, "nero", 3, OPZIONI.dado).abbatte - 1 / 8) < 1e-9);
});

test("i dadi in più durano quanto devono", () => {
  let p = fai(dentro(), { a: "mostro", m: mostroDa("gargoyle"), n: 1 }, { a: "effetto", eroi: ["e1"], e: { t: "mod", cosa: "ad", v: 2, durata: "attacco" }, fonte: "Pozione" }, { a: "effetto", eroi: ["e1"], e: { t: "mod", cosa: "dd", v: 2, durata: "ferita" }, fonte: "Pelle di roccia" });
  const id = p.impresa!.mostri[0]!.id;
  assert.equal(contoAttacco(p, p.eroi[0]!, p.eroi[0]!.zaino[0]).totale, 5);
  p = fai(p, { a: "duello", v: duello({ dif: { tipo: "mostro", id }, tiroA: facce(0, 5), tiroD: [] }) }, { a: "ferite" });
  assert.equal(p.eroi[0]!.mods.length, 1);
  p = fai(p, { a: "eroe", id: "e1", v: { bp: 7 } });
  assert.equal(p.eroi[0]!.mods.length, 0);
});

test("ogni effetto di mobili, assaggi, eventi, abilità e pozioni si applica senza errori", () => {
  const visita = (e: Effetto): Effetto[] => [e, ...[e.ok, e.ko, e.sotto, e.sopra].filter((x): x is Effetto => !!x).flatMap(visita)];
  const tutti = [
    ...MOBILIO.flatMap((m) => m.esiti ?? []).flatMap((e) => e.effetti ?? []), ...Object.values(ASSAGGI).flatMap((a) => a.esiti).flatMap((e) => e.effetti ?? []),
    ...EVENTI.flatMap((e) => e.effetti ?? []), ...ABILITA.flatMap((a) => a.effetti ?? []), ...POZIONI.flatMap((o) => o.effetti ?? []),
  ].flatMap(visita);
  assert.ok(tutti.length > 200);
  const p = dentro();
  for (const e of tutti) {
    const q = fai(p, { a: "effetto", eroi: ["e4"], e, valore: e.dado ? 3 : undefined, fonte: "prova" });
    assert.ok(q.impresa, e.t);
    if (e.t === "mostro") assert.ok(q.impresa!.mostri.length > 0 && q.impresa!.mostri[0]!.bp > 0);
    if (e.t === "oggetto") assert.equal(q.eroi[3]!.zaino.length, 2, `oggetto sconosciuto: ${e.id}`);
    if (e.t === "cond") assert.equal(q.eroi[3]!.cond.length, 1, `condizione sconosciuta: ${e.id}`);
  }
});

test("riduci non tocca la partita ricevuta: annullare è sempre possibile", () => {
  const p = fai(dentro(), { a: "mostro", m: mostroDa("goblin"), n: 2 });
  const prima = JSON.stringify(p);
  fai(p, { a: "eroe", id: "e1", v: { bp: 1 } }, { a: "effetto", eroi: ["e1"], e: { t: "patto", dono: "oro" }, fonte: "x" }, { a: "turno-fine" }, { a: "concludi", esito: "fallita" }, { a: "citta" });
  assert.equal(JSON.stringify(p), prima);
  assert.deepEqual(JSON.parse(prima), p, "la partita sopravvive al salvataggio");
});

test("campagna: una sconfitta non avanza, la vittoria finale dà Fama e apre la caccia", () => {
  assert.deepEqual([1, 2, 3, 4, 5, 6].map(durataCampagna), [7, 7, 8, 8, 9, 9]);
  let p = dentro({ totale: 7 }, "campagna");
  p = fai(p, { a: "concludi", esito: "fallita" }, { a: "citta" });
  assert.deepEqual([p.campagna!.fatte, p.luogo], [0, "citta"]);
  for (let k = 0; k < 7; k++) p = fai(p, { a: "prepara", tipo: "prossima" }, { a: "entra" }, { a: "concludi", esito: "successo" });
  assert.equal(p.campagna!.fatte, 7);
  assert.equal(p.impresa!.epilogo!.finale, true);
  assert.deepEqual(p.eroi.map((e) => e.fama), [1, 1, 1, 1]);
  p = fai(p, { a: "citta" }, { a: "prepara", tipo: "caccia" }, { a: "entra" }, { a: "concludi", esito: "fallita" }, { a: "caccia-esito", vinta: false });
  assert.equal(p.campagna!.ritorni, 1);
  p = fai(p, { a: "citta" }, { a: "prepara", tipo: "caccia" }, { a: "entra" }, { a: "mostro", m: mostroDa("stregone", { nome: "Balgor", signore: true, bpMax: 4 }), n: 1 });
  assert.equal(p.impresa!.mostri[0]!.bpMax, 5, "chi ritorna ha un Corpo in più");
});

test("Fama: soglie cumulative e un eroe in più per il mazzo a Fama 6", () => {
  assert.equal(famaMedia([1, 2]), 2);
  const d = difficolta(7);
  assert.deepEqual([d.dd, d.ad, d.trappole, d.bp, d.eroeInPiu, d.gemello], [1, 1, 1, 1, true, true]);
  const p = nuova();
  assert.equal(eroiPerMazzo(p), 4);
  for (const e of p.eroi) e.fama = 6;
  assert.equal(eroiPerMazzo(p), 5);
  const q = fai(p, { a: "entra" }, { a: "mostro", m: mostroDa("goblin"), n: 1 });
  assert.deepEqual([statMostro(q, q.impresa!.mostri[0]!).ad, statMostro(q, q.impresa!.mostri[0]!).dd, q.impresa!.mostri[0]!.bp], [3, 2, 2]);
});

test("ricompense di fine impresa", () => {
  assert.deepEqual([1, 2, 3, 4, 5, 6].map((n) => ricompensa(n).tipo), ["equipaggiamento", "equipaggiamento", "equipaggiamento", "mente", "corpo", "abilita"]);
  let p = fai(dentro({ totale: 7 }, "campagna"), { a: "concludi", esito: "successo" }, { a: "ricompensa", dado: 5 }, { a: "premio", eroe: "e1", dado: 6 }, { a: "premio", eroe: "e1", dado: 6 });
  assert.deepEqual([p.eroi[0]!.bpMax, p.eroi[0]!.oro], [9, 300]);
});

test("Cacciatore Astrale: con due artefatti si tira alla prima ferita, e distrugge artefatti", () => {
  const art = { id: "x", nome: "Anello", tipo: "artefatto" as const };
  let p = fai(dentro(), { a: "prendi", eroe: "e1", o: art }, { a: "prendi", eroe: "e2", o: art }, { a: "eroe", id: "e3", v: { bp: 5 } });
  assert.equal(avvisi(p)[0]?.t, "astrale");
  assert.equal(fai(p, { a: "astrale", valore: 3 }).impresa!.mostri.length, 0);
  p = fai(p, { a: "astrale", valore: 2 });
  const id = p.impresa!.mostri[0]!.id;
  p = fai(p, { a: "duello", v: duello({ att: { tipo: "mostro", id }, dif: { tipo: "eroe", id: "e1" }, tiroA: facce(3), tiroD: facce(0, 1), consuma: false }) }, { a: "ferite" });
  assert.equal(p.eroi[0]!.bp, 8, "i Punti Corpo non calano");
  assert.equal(p.eroi[0]!.zaino.length, 1);
  assert.equal(p.impresa!.mostri.length, 1);
  p = fai(p, { a: "duello", v: duello({ att: { tipo: "mostro", id }, dif: { tipo: "eroe", id: "e2" }, tiroA: facce(1), tiroD: [], consuma: false }) }, { a: "ferite" });
  assert.equal(p.impresa!.mostri.length, 0);
});

test("abilità: costi, limiti e massimo dei punti", () => {
  let p = fai(dentro(), { a: "concludi", esito: "successo" }, { a: "citta" }, { a: "eroe", id: "e1", v: { oro: 3000 } });
  const batt = ABILITA.filter((a) => a.cat === "battaglia" && ostacoli(p.eroi[0]!, a).length === 0);
  p = fai(p, { a: "impara", eroe: "e1", id: batt[0]!.id, nome: "", nota: "", prezzo: 500 }, { a: "impara", eroe: "e1", id: batt[1]!.id, nome: "", nota: "", prezzo: 1000 });
  assert.equal(p.eroi[0]!.oro, 1500);
  assert.ok(ostacoli(p.eroi[0]!, batt[2]!).some((x) => x.includes("categoria")));
  const conMax = ABILITA.find((a) => a.max?.bp)!;
  const q = fai(p, { a: "impara", eroe: "e2", id: conMax.id, nome: "", nota: "", prezzo: 0 });
  assert.equal(q.eroi[1]!.bpMax, 7 + conMax.max!.bp!);
  assert.equal(fai(q, { a: "dimentica", eroe: "e2", id: conMax.id }).eroi[1]!.bpMax, 7);
});

test("l'azione chiude un movimento già cominciato; il doppio attacco no", () => {
  let p = fai(dentro(), { a: "mostro", m: mostroDa("gargoyle", { bpMax: 9 }), n: 1 }, { a: "mov-tira", dadi: [3, 4] }, { a: "mov-passi", n: -5 });
  assert.equal(p.impresa!.residuo, 2);
  p = fai(p, { a: "effetto", eroi: ["e1"], e: { t: "doppio" }, fonte: "Birra eroica" });
  const v = duello({ dif: { tipo: "mostro", id: p.impresa!.mostri[0]!.id }, tiroA: facce(1), tiroD: [] });
  p = fai(p, { a: "duello", v }, { a: "ferite" });
  assert.deepEqual([p.impresa!.azione, p.impresa!.doppio], [false, false]);
  p = fai(p, { a: "duello", v }, { a: "ferite" });
  assert.deepEqual([p.impresa!.azione, p.impresa!.mov], [true, "fatto"]);
});

test("incantesimi: si consumano, e una cura salva chi è a zero", () => {
  let p = fai(dentro(), { a: "eroe", id: "e1", v: { bp: 0 } });
  const cura = p.eroi[2]!.magie.find((m) => m.id.length)!;
  assert.ok(cura);
  const id = p.eroi.flatMap((e) => e.magie.map((m) => ({ e, m }))).find(({ m }) => /cura|heal|guarig/i.test(m.id))!;
  p = fai(p, { a: "lancia", eroe: id.e.id, carta: id.m.id, bersaglio: "e1" });
  assert.deepEqual([p.eroi[0]!.stato, p.eroi[0]!.bp], ["attivo", 4]);
  assert.equal(p.impresa!.azione, false, "lanciato da chi non è di turno non consuma l'azione");
});

test("nomi progressivi e un solo tipo di arma impugnata", () => {
  let p = fai(dentro(), { a: "mostro", m: mostroDa("goblin"), n: 1 }, { a: "mostro", m: mostroDa("goblin"), n: 2 });
  assert.deepEqual(p.impresa!.mostri.map((m) => m.nome), ["Goblin 1", "Goblin 2", "Goblin 3"]);
  p = fai(p, { a: "prendi", eroe: "e1", o: trova(ARMERIA, "ascia-guerra") ?? ARMERIA.find((a) => a.dadi === 4)!, usa: true });
  assert.equal(p.eroi[0]!.zaino.filter((o) => o.tipo === "arma" && o.inUso).length, 1);
  assert.equal(contoAttacco(p, p.eroi[0]!, p.eroi[0]!.zaino.find((o) => o.inUso)).totale, 4);
});

test("mobile e tabelle: le conseguenze restano nella partita salvata", () => {
  let p = fai(dentro(), { a: "cerca-mobile", stanza: "A", arredo: null, mobile: "trono" }, { a: "mobile-tiro", tiro: 8 });
  assert.equal(p.impresa!.azione, true);
  assert.equal(p.impresa!.stanze.A!.arredi.length, 1);
  const pr = p.impresa!.procedura;
  assert.ok(pr?.tipo === "mobile" && pr.voci[0]?.t === "oro");
  p = fai(p, { a: "effetto", eroi: ["e1"], e: pr.voci[0]!, valore: 7, fonte: "Trono", chiudi: 0 }, { a: "voci", aggiungi: [{ t: "bp", v: -1, testo: "Pungiglione", su: ["e1"] }] }, { a: "mobile-fatto", ancora: false });
  assert.deepEqual([p.eroi[0]!.oro, p.impresa!.stanze.A!.arredi[0]!.cercato, p.impresa!.procedura], [7, true, null]);
});

test("le due porte iniziali valgono da subito", () => {
  const b = nuova();
  const stanze = structuredClone(b.bozza!.stanze);
  Object.assign(stanze.A!, { stato: "partenza" });
  Object.assign(stanze.B!, { stato: "coperta", carte: 2 });
  assert.deepEqual(porteIniziali(stanze), ["B", "corridoio"]);
  const p = fai(b, { a: "bozza", v: { stanze, porte: ["B", "corridoio"] } }, { a: "entra" });
  assert.deepEqual([p.impresa!.stanze.B!.porta, p.impresa!.porteCorridoio, bloccati(p.impresa!)], [true, 1, false]);
});

test("due campi della preparazione salvati insieme restano entrambi", () => {
  const p0 = creaPartita("t", "Prova", "campagna", 0);
  let p = riduci(p0, { a: "bozza", v: { missione: { titolo: "La corona" } } });
  p = riduci(p, { a: "bozza", v: { missione: { obiettivo: "Trovarla" } } });
  p = riduci(p, { a: "bozza", v: { signore: { nome: "Karvax" } } });
  assert.equal(p.bozza!.missione.titolo, "La corona");
  assert.equal(p.bozza!.missione.obiettivo, "Trovarla");
  assert.equal(p.bozza!.signore.nome, "Karvax");
  assert.equal(p.bozza!.signore.bp, p0.bozza!.signore.bp);
});

test("la partenza è una sola", () => {
  let p = dentro();
  p = riduci(p, { a: "stanza", id: "A", v: { stato: "partenza" } });
  p = riduci(p, { a: "stanza", id: "B", v: { stato: "partenza" } });
  assert.deepEqual(Object.entries(p.impresa!.stanze).filter(([, s]) => s.stato === "partenza").map(([k]) => k), ["B"]);
});
