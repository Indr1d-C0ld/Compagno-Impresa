/**
 * Fa giocare al motore web (src/motore) tante partite a caso e scrive, mossa per mossa, che cosa ne esce.
 * Il test `ConfrontoTest` del modulo :motore le rigioca con il motore Kotlin e pretende lo stesso stato, campo per campo.
 *
 *   node android/prove/registra.mjs [partite] [mosse]     scrive android/prove/tracce/*.jsonl.gz
 */
import { mkdirSync, rmSync, writeFileSync } from "node:fs";
import { gzipSync } from "node:zlib";
import * as D from "../../src/motore/dati.ts";
import * as C from "../../src/motore/calcoli.ts";
import { avvisi, creaPartita, mostroDa, riduci } from "../../src/motore/partita.ts";

const PARTITE = Number(process.argv[2] ?? 48), MOSSE = Number(process.argv[3] ?? 260);
const dove = new URL("./tracce/", import.meta.url).pathname;

/** Caso ripetibile (mulberry32). */
function semina(s) {
  return () => { s |= 0; s = (s + 0x6d2b79f5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 2 ** 32; };
}

const usate = new Map();
function giocatore(seme) {
  const r = semina(seme);
  const n = (a, b) => a + Math.floor(r() * (b - a + 1));
  const uno = (l) => l[Math.floor(r() * l.length)];
  const forse = (q) => r() < q;
  const d6 = () => n(1, 6);
  const faccia = () => uno(["teschio", "teschio", "teschio", "bianco", "bianco", "nero"]);
  const alcuni = (l, q = 0.5) => l.filter(() => forse(q));
  const parola = () => uno(["Prova", "  spazi ", "", "La torre d'Avorio", "Ü ñ è", "Orco 2"]);
  const stanza = () => uno(D.STANZE);
  const zaini = (p) => p.eroi.flatMap((e) => e.zaino.map((o) => ({ e, o })));
  const suMisura = () => ({ tipo: "altro", nome: uno(["Mostro", "Goblin", "Bestia nera"]), mv: n(1, 9), ad: n(0, 6), dd: n(0, 6), bpMax: n(1, 5), mp: n(0, 4), stile: uno(["mischia", "distanza", "magia"]), incantesimi: n(0, 3), nonMorto: forse(.3), nota: "", ...(forse(.2) ? { taglia: 50 } : {}), ...(forse(.2) ? { tagliaDado: "2d6" } : {}) });
  const signore = () => ({ tipo: "signore", nome: "Zar'Kath", mv: 8, ad: 5, dd: 5, bpMax: 6, mp: 5, stile: "magia", incantesimi: 3, nota: "x", signore: true });
  const articolo = () => forse(.15) ? { id: "carta", nome: "Cosa scritta a mano", tipo: uno(["arma", "armatura", "artefatto", "tesoro", "altro"]), nota: "boh", dadi: n(1, 4), dd: n(0, 2), valore: n(0, 90), ...(forse(.5) ? { artefatto: forse(.5) } : {}) } : uno([...D.ARMERIA, ...D.POZIONI, ...D.ARTEFATTI]);
  const effetti = [...D.MOBILIO.flatMap((m) => (m.esiti ?? []).flatMap((e) => e.effetti ?? [])), ...D.EVENTI.flatMap((e) => e.effetti ?? []), ...Object.values(D.ASSAGGI).flatMap((a) => a.esiti.flatMap((e) => e.effetti ?? []))].flatMap((e) => [e, e.ok, e.ko, e.sopra, e.sotto].filter(Boolean));
  const duello = (p, v) => ({ dif: null, difesa: true, scelteA: {}, scelteD: {}, manA: 0, manD: 0, tiroA: null, tiroD: null, consuma: false, ...v });
  const combattente = (p, tipo) => ({ tipo, id: tipo === "eroe" ? uno(p.eroi).id : uno(p.impresa.mostri)?.id ?? "x0" });

  /** Ritocchi e stranezze possibili in ogni momento. */
  function capriccio(p) {
    const e = uno(p.eroi), i = p.impresa;
    const z = uno(zaini(p)), altro = uno(p.eroi);
    const v = [
      () => ({ a: "opzioni", v: uno([{ dadiFisici: forse(.5) }, { passoSicuro: forse(.5) }, { mappa: forse(.7) }, { astrale: forse(.8) }, { dado: { teschi: n(1, 4), bianchi: n(0, 3), neri: n(0, 3) } }]) }),
      () => ({ a: "rinomina", nome: parola() || "Senza nome" }),
      () => ({ a: "eroe", id: e.id, v: uno([{ bp: n(0, e.bpMax) }, { mp: n(0, e.mpMax) }, { oro: n(0, 900) }, { nome: parola() || e.nome }, { giocatore: n(1, 5) }, { bpMax: n(1, 12) }, { mpMax: n(1, 9), mp: 3 }, { dd: n(1, 4) }, { fama: n(0, 8) }, { note: parola() }, { stato: "attivo", eredita: false, bp: 1 }, { magie: e.magie.map((m) => ({ ...m, usata: forse(.5) })) }, { abilita: e.abilita.map((m) => ({ ...m, usata: forse(.5) })) }]), ...(forse(.4) ? { nota: "prova" } : {}) }),
      () => ({ a: "prendi", eroe: e.id, o: articolo(), ...(forse(.3) ? { usa: forse(.7) } : {}) }),
      () => z && { a: "impugna", eroe: z.e.id, oggetto: z.o.id },
      () => z && { a: "passa", da: z.e.id, a_: altro.id, oggetto: z.o.id },
      () => z && { a: "togli", eroe: z.e.id, oggetto: z.o.id },
      () => { const b = zaini(p).find(({ o }) => o.tipo === "pozione"); return b && { a: "bevi", eroe: b.e.id, oggetto: b.o.id, ...(b.o.effetti?.some((x) => x.dado) ? { valore: d6() } : {}) }; },
      () => { const m = uno(e.magie); return m && { a: "lancia", eroe: e.id, carta: m.id, bersaglio: i && forse(.5) ? uno(i.mostri)?.id ?? null : forse(.9) ? altro.id : null, ...(forse(.7) ? { dadi: Array.from({ length: n(0, 4) }, d6) } : {}) }; },
      () => { const m = uno(e.magie); return m && { a: "scarta-magia", eroe: e.id, carta: m.id, fonte: "una frana" }; },
      () => { const a = uno(D.ABILITA); return { a: "impara", eroe: e.id, id: a.id, nome: a.nome, nota: a.nota, prezzo: uno([0, 0, 100]), ...(forse(.3) ? { tomo: forse(.5) } : {}) }; },
      () => { const a = uno(e.abilita); return a && { a: "abilita-usa", eroe: e.id, id: a.id }; },
      () => { const a = uno(e.abilita); return a && forse(.3) && { a: "dimentica", eroe: e.id, id: a.id }; },
      () => ({ a: "effetto", eroi: alcuni(p.eroi.map((x) => x.id)), e: uno(effetti), fonte: "prova", ...(forse(.5) ? { valore: d6() } : {}), ...(forse(.4) ? { chiudi: n(0, 3) } : {}) }),
      () => { const c = uno(e.cond); return c && { a: "condizione", eroe: e.id, cond: c.id, dado: D.CONDIZIONI[c.id]?.scudo ? 0 : d6(), ...(D.CONDIZIONI[c.id]?.scudo ? { faccia: faccia() } : {}) }; },
      () => { const c = uno(e.cond); return c && { a: "condizione-via", eroe: e.id, cond: c.id }; },
      () => { const c = uno(e.mods); return c && { a: "mod-via", eroe: e.id, mod: c.id }; },
      () => ({ a: "indizi", n: uno([1, 1, -1]) }),
      () => ({ a: "missione", v: uno([{ titolo: parola() }, { statoSecondaria: uno(["aperta", "vera", "falsa", "compiuta"]) }, { obiettivo: parola(), secondaria: parola() }]) }),
      () => { const s = stanza(), k = uno(["coperta", "esplorata", "partenza", "pietra"]); return { a: "stanza", id: s, v: uno([{ stato: k, carte: k === "coperta" ? n(1, 4) : 0 }, { porta: forse(.5) }, { cercata: [] }]) }; },
      () => ({ a: "arredo", stanza: stanza(), tipo: uno(D.MOBILIO).id }),
      () => { const s = Object.entries(i?.stanze ?? {}).find(([, x]) => x.arredi.length); return s && { a: "arredo-togli", stanza: s[0], id: uno(s[1].arredi).id }; },
      () => ({ a: "mostro", m: forse(.6) ? mostroDa(uno(D.MOSTRI).id) : forse(.8) ? suMisura() : signore(), n: uno([1, 1, 2, 3]), ...(forse(.5) ? { subito: forse(.3) } : {}) }),
      () => { const m = uno(i?.mostri ?? []); return m && { a: "mostro-cambia", id: m.id, v: uno([{ bp: n(0, m.bpMax) }, { dorme: forse(.5) }, { salta: forse(.5) }, { nome: parola() || "Boh" }, { subito: false }, { ad: n(0, 5) }, { bpMax: n(1, 4) }, { incantesimi: n(0, 2) }, { nota: parola() }]) }; },
      () => { const m = uno(i?.mostri ?? []); return m && { a: "mostro-via", id: m.id }; },
      () => i && { a: "porta-segreta", stanza: forse(.5) ? stanza() : null, trovata: forse(.6) },
      () => i && { a: "cerca-tesoro", stanza: forse(.7) ? stanza() : null },
      () => i && { a: "azione", testo: "azione speciale." },
      () => i && forse(.3) && { a: "cade", eroe: e.id },
      () => i && { a: "procedura", v: null },
    ];
    return uno(v)();
  }

  function preparazione(p) {
    const b = p.bozza, tutti = p.eroi.map((e) => e.id);
    const c = C.contoMazzo(p, b);
    return uno([
      () => ({ a: "bozza", v: uno([{ passo: n(0, 4) }, { modo: uno(["solo", "solo", "zargon", "libretto"]) }, { moduli: { eventi: forse(.8), mobilio: forse(.8), artefatti: forse(.8), abilita: forse(.8) } }, { primo: uno(tutti) }, { anziano: uno(tutti) }, { dadiPiano: [d6(), d6()], piano: C.pianoDelMale(d6(), d6()) }, { totale: C.durataCampagna(d6()) }, { extra: forse(.9) ? d6() : null }]) }),
      () => ({ a: "bozza", v: { missione: uno([{ titolo: parola() }, { obiettivo: parola() }, { secondaria: parola() }, { ricompensa: parola() }]) } }),
      () => ({ a: "bozza", v: { signore: uno([{ nome: parola() }, { ad: n(1, 7) }, { stile: "magia", incantesimi: n(0, 3) }, { bp: n(1, 9) }]) } }),
      () => ({ a: "bozza", v: { teschi: { ...b.teschi, [uno(["centro", "a", "b"])]: forse(.5) } } }),
      () => { if (c.totale == null) return null; const stanze = C.disponi(p, b, r); return { a: "bozza", v: { stanze, porte: C.porteIniziali(stanze).slice(0, 2) } }; },
      () => p.eroi.length < 6 && { a: "eroe-nuovo", classe: uno(D.CLASSI).id },
      () => p.eroi.length > 2 && forse(.4) && { a: "eroe-togli", id: uno(tutti) },
      () => ({ a: "scuole", id: uno(tutti), scuole: alcuni(["fuoco", "acqua", "terra", "aria"]) }),
      () => p.cronaca.length > 0 && forse(.1) && { a: "lascia-bozza" },
      () => ({ a: "entra" }), () => ({ a: "entra" }),
    ])();
  }

  function dungeon(p) {
    const i = p.impresa, t = C.eroeDiTurno(p), vivi = p.eroi.filter(C.vivo), pr = i.procedura;
    if (i.epilogo) {
      const ep = i.epilogo, c = p.campagna;
      return uno([
        () => ep.ricompensa == null && (ep.finale || c?.caccia === "vinta") && { a: "ricompensa", dado: d6() },
        () => ({ a: "premio", eroe: uno(p.eroi).id, dado: uno([6, 6, d6()]) }),
        () => ep.caccia && c && { a: "caccia-esito", vinta: forse(.6), ...(forse(.8) ? { eroe: uno(p.eroi).id } : {}) },
        () => (forse(.5) || (!ep.finale && !ep.caccia)) && { a: "citta" },
      ])();
    }
    const a = avvisi(p)[0];
    if (a && forse(.85)) {
      if (a.t === "morente") return uno([{ a: "cade", eroe: a.eroe.id }, { a: "eroe", id: a.eroe.id, v: { bp: 1, stato: "attivo" }, nota: "salvato" }, { a: "eroe", id: a.eroe.id, v: { bp: 1, stato: "attivo" }, nota: "salvato" }]);
      if (a.t === "eredita") return { a: "eredita", eroe: a.eroe.id, a_: forse(.8) ? uno(vivi)?.id ?? null : null };
      if (a.t === "astrale") return { a: "astrale", valore: n(2, 12) };
      if (a.t === "bottino") return { a: "bottino", id: a.id, valore: n(3, 18) };
      return forse(.5) ? { a: "mostro-cambia", id: a.mostro.id, v: { subito: false } } : { a: "duello", v: duello(p, { att: { tipo: "mostro", id: a.mostro.id }, dif: { tipo: "eroe", id: uno(vivi)?.id ?? "e1" } }) };
    }
    if (i.duello) {
      const d = i.duello, k = C.contoDuello(p, d);
      return uno([
        () => !d.dif && { a: "duello-cambia", v: { dif: combattente(p, d.att.tipo === "eroe" ? "mostro" : "eroe") } },
        () => ({ a: "duello-cambia", v: uno([{ manA: n(-2, 2) }, { manD: n(-2, 2) }, { difesa: forse(.6) }, { scelteA: Object.fromEntries(k.attacco.voci.filter((v) => v.scelta).map((v) => [v.chiave, forse(.5)])) }, { scelteD: Object.fromEntries(k.difesa.voci.filter((v) => v.scelta).map((v) => [v.chiave, forse(.5)])) }]) }),
        () => k.ae && uno(k.ae.zaino) && { a: "duello-cambia", v: { arma: uno(k.ae.zaino).id } },
        () => ({ a: "duello-cambia", v: { tiroA: Array.from({ length: k.dadiA }, faccia) } }),
        () => ({ a: "duello-cambia", v: { tiroD: Array.from({ length: k.dadiD }, faccia) } }),
        () => d.tiroA && { a: "ferite" }, () => d.tiroA && { a: "ferite" }, () => forse(.2) && { a: "duello", v: null },
      ])();
    }
    if (pr?.tipo === "stanza") {
      const c = C.statoMappa(i.stanze).coperte;
      return uno([
        () => ({ a: "procedura", v: { ...pr, stanza: uno([...c, null]), passo: 1 } }), () => ({ a: "procedura", v: { ...pr, porta: uno([...c, "corridoio", null]) } }), () => ({ a: "procedura", v: { ...pr, trappole: n(0, 3) } }),
        () => ({ a: "mostro", m: mostroDa(uno(D.MOSTRI).id), n: n(1, 3), subito: false }), () => pr.stanza && { a: "arredo", stanza: pr.stanza, tipo: uno(D.MOBILIO).id }, () => ({ a: "stanza-aperta" }), () => ({ a: "stanza-aperta" }),
      ])();
    }
    if (pr?.tipo === "corridoio") return uno([
      { a: "procedura", v: { ...pr, porte: Array.from({ length: n(0, 2) }, () => ({ stanza: forse(.7) ? stanza() : null, tiro: uno([faccia(), null]), errante: uno(["", "mostro", "vuoto"]) })) } }, { a: "corridoio-fatto" }, { a: "corridoio-fatto" },
    ]);
    if (pr?.tipo === "mobile" || (pr?.tipo === "evento" && pr.carta)) {
      const k = pr.voci.findIndex((_, x) => !pr.chiuse.includes(x)), e = pr.voci[k];
      return uno([
        () => pr.tipo === "mobile" && pr.tiro == null && { a: "mobile-tiro", tiro: n(2, 12) },
        () => e && { a: "effetto", eroi: uno([[t?.id ?? "e1"], vivi.map((x) => x.id), [uno(p.eroi).id]]), e, ...(e.dado ? { valore: n(1, 12) } : {}), fonte: "carta", chiudi: k },
        () => e && { a: "effetto", eroi: [t?.id ?? "e1"], e, ...(e.dado ? { valore: n(1, 12) } : {}), fonte: "carta", chiudi: k },
        () => e && { a: "voci", chiudi: k, aggiungi: [{ ...((forse(.5) ? e.ok ?? e.sopra : e.ko ?? e.sotto) ?? { t: "nota" }), testo: "Riuscito.", su: [uno(p.eroi).id] }] },
        () => k >= 0 && { a: "fonte-chiudi", n: k },
        () => (pr.tipo === "mobile" ? pr.tiro != null && { a: "mobile-fatto", ancora: forse(.3) } : k < 0 && { a: "evento-risolto" }),
        () => pr.tipo === "evento" && forse(.1) && { a: "evento-carta", carta: null },
      ])();
    }
    if (pr?.tipo === "evento") return uno([{ a: "evento-carta", carta: uno(D.EVENTI).id }, { a: "evento-carta", carta: uno(D.EVENTI).id }, { a: "evento-carta", carta: uno(D.EVENTI).id }, { a: "evento-risolto" }]);
    if (i.fase === "mostri") {
      if (!i.evento.chiuso) return { a: "evento-tiro", n: d6() };
      const m = i.mostri.find((x) => !x.agito);
      return uno([
        () => m && { a: "duello", v: duello(p, { att: { tipo: "mostro", id: m.id }, dif: vivi.length ? { tipo: "eroe", id: uno(vivi).id } : null }) },
        () => m && { a: "duello", v: duello(p, { att: { tipo: "mostro", id: m.id }, dif: vivi.length ? { tipo: "eroe", id: uno(vivi).id } : null }) },
        () => m && { a: "mostro-agito", id: m.id }, () => ({ a: "mostri-fine" }),
      ])();
    }
    const sola = t ? C.contoMovimento(p, t) : null;
    const legato = t?.cond[0];
    if (legato && forse(.4)) { const scudo = D.CONDIZIONI[legato.id]?.scudo; return forse(.3) ? { a: "condizione-via", eroe: t.id, cond: legato.id } : { a: "condizione", eroe: t.id, cond: legato.id, dado: scudo ? 0 : d6(), ...(scudo ? { faccia: faccia() } : {}) }; }
    return uno([
      () => forse(.08) && { a: "eroe", id: t?.id ?? "e1", v: { bp: 0 } },
      () => i.mov === "da-fare" && sola && { a: "mov-tira", dadi: Array.from({ length: sola.dadi }, () => (sola.sicuro ? 4 : d6())) },
      () => i.mov === "in-corso" && { a: "mov-passi", n: -n(1, 3) }, () => i.mov === "in-corso" && { a: "mov-fine" },
      () => t && i.mostri.length > 0 && { a: "duello", v: duello(p, { att: { tipo: "eroe", id: t.id }, dif: { tipo: "mostro", id: uno(i.mostri).id }, consuma: true }) },
      () => t && i.mostri.length > 0 && { a: "duello", v: duello(p, { att: { tipo: "eroe", id: t.id }, dif: { tipo: "mostro", id: uno(i.mostri).id }, consuma: true }) },
      () => ({ a: "duello", v: duello(p, { att: { tipo: "altro", id: "", nome: "Trappola", dadi: n(1, 5) }, dif: { tipo: "eroe", id: uno(p.eroi).id } }) }),
      () => ({ a: "porta-stanza" }), () => ({ a: "porta-corridoio" }),
      () => { const s = uno(Object.entries(i.stanze).filter(([, x]) => x.arredi.length)); return s ? { a: "cerca-mobile", stanza: s[0], arredo: s[1].arredi[0].id, mobile: s[1].arredi[0].tipo } : { a: "cerca-mobile", stanza: forse(.5) ? stanza() : null, arredo: null, mobile: uno(D.MOBILIO).id }; },
      () => ({ a: "turno-fine" }), () => ({ a: "turno-fine" }), () => ({ a: "turno-fine" }),
      () => forse(.5) && { a: "concludi", esito: uno(["successo", "successo", "successo", "fallita", "ritirata"]) },
    ])();
  }

  function citta(p) {
    const e = uno(p.eroi), o = uno(e.zaino), a = uno(D.ABILITA), w = uno(D.ARMERIA.filter((x) => x.costo));
    return uno([
      () => ({ a: "compra", eroe: e.id, o: w, prezzo: w.costo }), () => o && { a: "vendi", eroe: e.id, oggetto: o.id, prezzo: o.valore ?? 10 },
      () => ({ a: "emporio", pezzi: d6() }), () => { const x = uno(D.ARTEFATTI); return { a: "compra", eroe: e.id, o: x, prezzo: 500 }; },
      () => ({ a: "impara", eroe: e.id, id: a.id, nome: a.nome, nota: a.nota, prezzo: 0 }), () => { const x = uno(e.abilita); return x && { a: "dimentica", eroe: e.id, id: x.id }; },
      () => { const x = p.eroi.find((y) => y.stato === "caduto"); return x && { a: "rimpiazza", eroe: x.id, torna: forse(.5) }; }, () => { const x = p.eroi.find((y) => y.fama >= 7); return x && forse(.3) && { a: "ritira", eroe: x.id }; },
      () => ({ a: "eroe", id: e.id, v: { oro: e.oro + 400 } }),
      () => ({ a: "prepara", tipo: p.campagna ? (p.campagna.fatte >= p.campagna.totale && p.campagna.caccia === "aperta" ? "caccia" : "prossima") : uno(["singola", "campagna"]) }),
    ])();
  }

  return (p) => {
    for (let k = 0; k < 200; k++) {
      const z = forse(.22) ? capriccio(p) : p.luogo === "preparazione" ? preparazione(p) : p.luogo === "citta" ? citta(p) : dungeon(p);
      if (z) return JSON.parse(JSON.stringify(z));
    }
    throw new Error("nessuna mossa possibile");
  };
}

/** I conti che l'interfaccia chiede al motore, calcolati su questo stato. */
function conti(p) {
  const i = p.impresa, d = C.difficoltaDi(p), voci = (c) => [c.totale, c.fisso ?? null, c.voci.map((v) => [v.chiave, v.nome, v.v, !!v.attiva, !!v.scelta])], cifra = (x) => Math.round(x * 1e9) / 1e9;
  const out = {
    difficolta: [d.media, d.dd, d.ad, d.trappole, d.bp, d.eroeInPiu, d.gemello, d.righe],
    avvisi: avvisi(p).map((a) => [a.t, a.eroe?.id ?? a.mostro?.id ?? "", a.dado ?? ""]),
    eroi: p.eroi.map((e) => [C.costoAbilita(e), C.disinnesca(e), C.artefattiDi(e), C.sotto(e), C.arma(e)?.id ?? null, voci(C.contoDifesa(e)), D.ABILITA.map((a) => C.ostacoli(e, a)), D.ARTEFATTI.filter((o) => C.vietatoA(o, e)).map((o) => o.id)]),
  };
  if (p.bozza) { const m = C.contoMazzo(p, p.bozza); out.mazzo = [m.base, m.perStanza, m.eroi, m.totale, m.centro, m.piccole, m.altre]; out.porte = C.porteIniziali(p.bozza.stanze); }
  if (i) {
    const m = C.statoMappa(i.stanze);
    out.mappa = [m.coperte, m.carte, m.esplorate, m.partenza, m.senzaPorta, C.bloccati(i), C.tuttoRaggiungibile(i), C.dopoChi(p)];
    out.mostri = i.mostri.map((x) => { const s = C.statMostro(p, x); return [s.mv, s.ad, s.dd, C.copione(x)]; });
    out.turni = p.eroi.map((e) => { const c = C.contoMovimento(p, e); return [c.dadi, c.bonus, c.sicuro, c.nota, voci({ ...c, totale: 0 }), voci(C.contoAttacco(p, e, C.arma(e), i.mostri[0]))]; });
    if (i.duello) { const c = C.contoDuello(p, i.duello); out.duello = [c.ae?.id ?? null, c.am?.id ?? null, c.de?.id ?? null, c.dm?.id ?? null, c.w?.id ?? null, voci(c.attacco), voci(c.difesa), c.dadiA, c.dadiD, c.para, c.teschi, c.scudi, c.ferite, c.schivata, c.invulnerabile, c.bp, cifra(c.previsione.media), cifra(c.previsione.aSegno), cifra(c.previsione.abbatte)]; }
  }
  return out;
}

rmSync(dove, { recursive: true, force: true });
mkdirSync(dove, { recursive: true });
let mosse = 0;
for (let s = 1; s <= PARTITE; s++) {
  let p = creaPartita(`p${s}`, `Prova ${s}`, s % 2 ? "campagna" : "singola", 1000 + s);
  // Una partita su due comincia a campagna quasi finita, con eroi già famosi: di lì si arriva a caccia, ricompense e ritiri.
  if (s % 4 >= 2) {
    p = { ...p, bozza: null, luogo: "citta", campagna: { signore: { ...p.bozza.signore, nome: "Il Re delle ossa" }, piano: "", totale: 7, fatte: s % 4 === 2 ? 6 : 7, ritorni: s % 3, caccia: s % 4 === 2 ? "no" : "aperta", note: [] } };
    p.eroi.forEach((e, k) => { e.fama = (s + k * 3) % 9; });
  }
  const scegli = giocatore(s * 7919), righe = [JSON.stringify({ p, c: conti(p) })];
  for (let k = 0; k < MOSSE; k++) {
    const z = scegli(p);
    p = riduci(p, z);
    usate.set(z.a, (usate.get(z.a) ?? 0) + 1);
    righe.push(JSON.stringify({ z, p, c: conti(p) }));
    mosse++;
  }
  // Anche la distribuzione delle carte sul tabellone, con lo stesso caso da una parte e dall'altra.
  const r = semina(s), casi = Array.from({ length: 60 }, r), b = { ...creaPartita("d", "d", "singola", 0).bozza, extra: 1 + (s % 6), teschi: { centro: s % 2 === 0, a: s % 3 === 0, b: s % 5 === 0 } };
  let k = 0;
  righe.push(JSON.stringify({ disponi: { b, casi, out: C.disponi(p, b, () => casi[k++]) } }));
  writeFileSync(`${dove}partita-${String(s).padStart(3, "0")}.jsonl.gz`, gzipSync(righe.join("\n"), { level: 4 }));
}
const tutte = [...(await import("node:fs")).readFileSync(new URL("../../src/motore/partita.ts", import.meta.url), "utf8").matchAll(/^ {2}\| \{ a: "([^"]+)"/gm)].map((m) => m[1]);
const mai = tutte.filter((a) => !usate.has(a));
console.log(`${PARTITE} partite, ${mosse} mosse, ${usate.size} specie di azione su ${tutte.length}${mai.length ? `; mai uscite: ${mai.join(", ")}` : ""}.`);
console.log([...usate].sort((a, b) => a[1] - b[1]).slice(0, 12).map(([a, n]) => `${a} ${n}`).join(", "));
if (mai.length) process.exitCode = 1;
