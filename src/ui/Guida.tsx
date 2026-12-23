import { useState, type ReactNode } from "react";
import { CONDIZIONI, MOBILIO, nomeStanza, trova } from "../motore/dati.ts";
import { arma, artefattiDi, bloccati, contoAttacco, contoMovimento, dopoChi, eroeDiTurno, inGioco, ricompensa, statoMappa, vivo } from "../motore/calcoli.ts";
import { avvisi, type Avviso } from "../motore/partita.ts";
import type { Eroe, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Facce, Foglio, Icona, Img, Segni, Tasto, Tiro, aChi } from "./pezzi.tsx";
import { Bevi, Magie, SchedaEroe, Stati, UsaAbilita } from "./Eroi.tsx";
import { Copione, PescaMostro, ritrattoMostro, ValoriMostro } from "./Mostri.tsx";
import { ApriCorridoio, ApriStanza, CercaMobile, Evento, Trappola } from "./Procedure.tsx";
import { Duello, nuovoDuello } from "./Duello.tsx";
import { SceltaMobile } from "./Mappa.tsx";
import { AggiungiOggetto } from "./Oggetti.tsx";
import { Fine } from "./Opzioni.tsx";

export function Guida({ p }: { p: Partita }) {
  const i = p.impresa!;
  if (i.epilogo) return <Epilogo p={p} />;
  const a = avvisi(p);
  if (i.duello) return <Duello p={p} d={i.duello} />;
  if (a.length) return <Urgente p={p} a={a[0]!} altri={a.length - 1} />;
  const pr = i.procedura;
  if (pr?.tipo === "stanza") return <ApriStanza p={p} pr={pr} />;
  if (pr?.tipo === "corridoio") return <ApriCorridoio p={p} pr={pr} />;
  if (pr?.tipo === "mobile") return <CercaMobile p={p} pr={pr} />;
  if (pr?.tipo === "evento") return <Evento p={p} pr={pr} />;
  return i.fase === "mostri" ? <FaseMostri p={p} /> : <Turno p={p} />;
}

/* ---------- Cose che non possono aspettare ---------- */

function Urgente({ p, a, altri }: { p: Partita; a: Avviso; altri: number }) {
  const [magie, setMagie] = useState(false);
  const vivi = p.eroi.filter(vivo);
  let corpo: ReactNode;
  if (a.t === "morente") {
    const e = a.eroe;
    const pozioni = e.zaino.filter((o) => o.tipo === "pozione" && o.effetti?.some((x) => x.t === "bp" || x.t === "tutto"));
    const cure = e.magie.some((m) => !m.usata && /guarigione/.test(m.id));
    corpo = (
      <>
        <div className="capo"><Img da="ritratti" n={e.ritratto} /><div><h1>{e.nome}</h1><p>È a zero Corpo. {pozioni.length || cure ? "Può salvarsi subito, con ciò che ha addosso." : "Non ha pozioni né cure proprie: cade."}</p></div></div>
        {pozioni.map((o) => <div key={o.id} className="riga"><strong style={{ flex: 1 }}>{o.nome}</strong><Bevi e={e} o={o} /></div>)}
        {cure && <Tasto icona="libro" onClick={() => setMagie(true)}>Lancia una cura su di sé</Tasto>}
        <Tasto tono="rosso" icona="caduto" largo onClick={() => agisci({ a: "cade", eroe: e.id })}>{e.nome} è caduto</Tasto>
        <button type="button" className="filo" onClick={() => agisci({ a: "eroe", id: e.id, v: { bp: 1, stato: "attivo" }, nota: "salvato" })}>Si salva in un altro modo, con 1 Corpo</button>
        {magie && <Magie p={p} e={e} soloCure onChiudi={() => setMagie(false)} />}
      </>
    );
  } else if (a.t === "eredita") {
    const e = a.eroe;
    corpo = (
      <>
        <h2>Chi raccoglie le cose di {e.nome}?</h2>
        <p>{[...e.zaino.map((o) => o.nome.toLowerCase()), ...(e.oro ? [`${e.oro} monete`] : [])].join(", ")}. Le può prendere un eroe nella stessa stanza o nello stesso corridoio; altrimenti vanno perse.</p>
        <div className="azioni">{vivi.map((x) => <Tasto key={x.id} onClick={() => agisci({ a: "eredita", eroe: e.id, a_: x.id })}><span className="riga stretta"><Img da="ritratti" n={x.ritratto} s={24} />{x.nome}</span></Tasto>)}</div>
        <Tasto onClick={() => agisci({ a: "eredita", eroe: e.id, a_: null })}>Nessuno, sono perdute</Tasto>
      </>
    );
  } else if (a.t === "astrale") {
    const n = inGioco(p).reduce((t, e) => t + artefattiDi(e), 0);
    corpo = (
      <>
        <div className="capo"><Img da="ritratti" n="astrale" /><div><h2>Il Cacciatore Astrale fiuta la magia</h2><p>Prima ferita dell'impresa, e avete {n} artefatti. Due dadi: con {n} o meno arriva.</p></div></div>
        <Tiro n={2} largo testo="Tira 2 dadi" onFatto={({ somma }) => agisci({ a: "astrale", valore: somma })} />
        <small>Se arriva, sta accanto a chi ha più artefatti e attacca subito. I suoi teschi non parati distruggono artefatti, non Corpo.</small>
      </>
    );
  } else if (a.t === "bottino") {
    corpo = <><h2>Bottino di {a.eroe.nome}</h2><p>{a.fonte} aveva con sé delle monete.</p><Tiro n={Number(a.dado.split("d")[0]) || 1} largo testo={`Tira ${a.dado.split("d")[0]} dadi`} onFatto={({ somma }) => agisci({ a: "bottino", id: a.id, valore: somma })} /></>;
  } else {
    const m = a.mostro;
    corpo = (
      <>
        <div className="capo"><Img da="ritratti" n={ritrattoMostro(m)} /><div><h2>{m.nome} attacca subito!</h2><ValoriMostro p={p} m={m} /></div></div>
        <Tasto tono="oro" icona="attacco" largo onClick={() => agisci({ a: "duello", v: nuovoDuello({ att: { tipo: "mostro", id: m.id }, ...(vivi.length === 1 ? { dif: { tipo: "eroe", id: vivi[0]!.id } } : {}) }) })}>Attacca</Tasto>
        <Tasto onClick={() => agisci({ a: "mostro-cambia", id: m.id, v: { subito: false } })}>Non può raggiungere nessuno</Tasto>
      </>
    );
  }
  return <section className="carta pila" aria-live="polite">{corpo}{altri > 0 && <small>Poi {altri === 1 ? "c'è un'altra cosa" : `ci sono altre ${altri} cose`} da sbrigare.</small>}</section>;
}

/* ---------- Turno di un eroe ---------- */

function chiViene(p: Partita): string {
  const i = p.impresa!;
  if (i.turno === dopoChi(p) && i.fase === "eroe") { if (i.mostri.length) return "i mostri"; if (i.moduli.eventi) return "il tiro eventi"; }
  for (let k = 1; k <= i.ordine.length; k++) { const e = p.eroi.find((x) => x.id === i.ordine[(i.turno + k) % i.ordine.length]); if (vivo(e)) return e.nome; }
  return "nessuno";
}

function Turno({ p }: { p: Partita }) {
  const i = p.impresa!;
  const e = eroeDiTurno(p)!;
  const [apri, setApri] = useState<"magie" | "tesoro" | "mobile" | "segreta" | "trappola" | "abilita" | "zaino" | "altro" | null>(null);
  const mov = contoMovimento(p, e);
  const w = arma(e);
  const blocco = e.cond.find((c) => CONDIZIONI[c.id]?.danno || CONDIZIONI[c.id]?.scudo);
  const dominato = e.cond.some((c) => c.id === "dominato");
  const m = statoMappa(i.stanze);
  const infinito = i.modo !== "libretto";
  const magiePronte = e.magie.filter((x) => !x.usata).length;
  const attacca = () => agisci({ a: "duello", v: nuovoDuello({ att: { tipo: "eroe", id: e.id }, consuma: true, ...(i.mostri.length === 1 ? { dif: { tipo: "mostro", id: i.mostri[0]!.id } } : {}) }) });

  if (blocco && !(i.azione && i.mov === "fatto")) {
    const c = CONDIZIONI[blocco.id]!;
    return (
      <section className="carta pila">
        <div className="capo"><Img da="ritratti" n={e.ritratto} /><div><h1>{e.nome}</h1><h2>{c.nome}</h2></div></div>
        <p>{c.testo}</p>
        <Tiro largo tipo={c.scudo ? "combattimento" : "d6"} testo="Tira il dado" onFatto={({ v, f, somma }) => agisci({ a: "condizione", eroe: e.id, cond: blocco.id, dado: c.scudo ? 0 : v[0] ?? somma, ...(c.scudo ? { faccia: f[0] } : {}) })} />
        <button type="button" className="filo" onClick={() => agisci({ a: "condizione-via", eroe: e.id, cond: blocco.id })}>Un compagno lo ha liberato</button>
      </section>
    );
  }
  return (
    <section className="carta pila">
      <div className="capo">
        <Img da="ritratti" n={e.ritratto} />
        <div className="pila stretta"><h1>{e.nome}</h1><span className="riga stretta"><span className="gettone"><Segni tipo="cuore" n={e.bp} max={e.bpMax} /></span><span className="gettone"><Segni tipo="goccia" n={e.mp} max={e.mpMax} /></span></span><Stati e={e} /></div>
      </div>
      {dominato && <p className="avviso"><Icona n="mostro" /><span>{CONDIZIONI.dominato!.testo}</span></p>}
      {bloccati(i) && i.mostri.length === 0 && infinito && p.opzioni.mappa && <p className="avviso"><Icona n="cerca" /><span>Nessuna porta nota porta avanti: chi cerca porte segrete ne trova di sicuro una.</span></p>}

      <div className={`tappa ${i.mov === "fatto" ? "fatta" : ""}`}>
        <span className="segno"><Icona n={i.mov === "fatto" ? "fiducia" : "passi"} /></span>
        <h3>Movimento</h3>
        {i.mov === "da-fare" && (mov.sicuro
          ? <div className="pila stretta"><Tasto icona="passi" tono="oro" onClick={() => agisci({ a: "mov-tira", dadi: Array<number>(mov.dadi).fill(4) })}>Muove di {mov.dadi * 4 + mov.bonus} caselle</Tasto><small>{mov.nota}</small></div>
          : <div className="pila stretta"><Tiro n={mov.dadi} icona="passi" testo={`Tira ${mov.dadi} ${mov.dadi === 1 ? "dado" : "dadi"}${mov.bonus ? ` (+${mov.bonus})` : ""}`} onFatto={({ v }) => agisci({ a: "mov-tira", dadi: v })} />{mov.voci.length > 1 && <small>{mov.voci.slice(1).map((v) => `${v.nome} ${v.v > 0 ? "+" : "−"}${Math.abs(v.v)}`).join(", ")}</small>}</div>)}
        {i.mov === "in-corso" && (
          <div className="pila stretta">
            <div className="resto"><output aria-label="Caselle rimaste"><span>{i.residuo}</span></output><div className="riga stretta">{[1, 2, 3].map((n) => <Tasto key={n} piccolo disabled={i.residuo < n} title={`Togli ${n}`} onClick={() => agisci({ a: "mov-passi", n: -n })}>−{n}</Tasto>)}</div><Tasto onClick={() => agisci({ a: "mov-fine" })}>Si ferma qui</Tasto></div>
            {i.tiroMov.length > 0 && !mov.sicuro && i.tiroMov.every((x) => x <= 6) && <Facce f={i.tiroMov} />}
          </div>
        )}
      </div>

      <div className={`tappa ${i.azione ? "fatta" : ""}`}>
        <span className="segno"><Icona n={i.azione ? "fiducia" : "azione"} /></span>
        <h3>{i.doppio && !i.azione ? "Azione, con due attacchi" : "Un'azione"}</h3>
        {i.azione ? i.mostri.length > 0 && <button type="button" className="filo" style={{ justifySelf: "start" }} onClick={() => agisci({ a: "duello", v: nuovoDuello({ att: { tipo: "eroe", id: e.id } }) })}>Attacca ancora, per un'abilità o un artefatto</button> : (
          <div className="azioni">
            <Tasto icona="attacco" tono={i.mostri.length ? "oro" : ""} disabled={!i.mostri.length} onClick={attacca}>Attacca<small>{w?.nome ?? "A mani nude"}, {contoAttacco(p, e, w).totale} {contoAttacco(p, e, w).totale === 1 ? "dado" : "dadi"}</small></Tasto>
            {e.magie.length > 0 && <Tasto icona="libro" disabled={!magiePronte} onClick={() => setApri("magie")}>Incantesimo<small>{magiePronte} pronti</small></Tasto>}
            {i.moduli.mobilio && <Tasto icona="cerca" onClick={() => setApri("mobile")}>Cerca in un mobile</Tasto>}
            <Tasto icona="tesoro" disabled={i.mostri.length > 0 && !p.opzioni.mappa} onClick={() => setApri("tesoro")}>Cerca tesori</Tasto>
            <Tasto icona="porta" onClick={() => setApri("segreta")}>Porte segrete</Tasto>
            <Tasto icona="trappola" onClick={() => setApri("trappola")}>{infinito ? "Trappola nota" : "Trappole"}</Tasto>
            <Tasto icona="dado" onClick={() => agisci({ a: "azione", testo: "azione speciale." })}>Altro</Tasto>
          </div>
        )}
      </div>

      <div className="tappa">
        <span className="segno"><Icona n="porta" /></span>
        <h3>Quando vuole, gratis</h3>
        <div className="azioni">
          <Tasto icona="porta" onClick={() => agisci({ a: "porta-stanza" })}>Apre una stanza</Tasto>
          {infinito && <Tasto icona="corridoio" onClick={() => agisci({ a: "porta-corridoio" })}>Porta sul corridoio{p.opzioni.mappa && i.porteCorridoio > 0 && <small>{i.porteCorridoio} da aprire</small>}</Tasto>}
          <Tasto icona="zaino" onClick={() => setApri("zaino")}>Pozioni e oggetti</Tasto>
          {e.abilita.length > 0 && <Tasto icona="abilita" onClick={() => setApri("abilita")}>Abilità</Tasto>}
          {infinito && <Tasto icona="indizio" disabled={i.indizi >= 4} onClick={() => agisci({ a: "indizi", n: 1 })}>Indizio trovato<small>{i.indizi} di 4</small></Tasto>}
        </div>
      </div>
      <Tasto tono={i.azione && i.mov === "fatto" ? "oro" : ""} icona="turno" largo onClick={() => agisci({ a: "turno-fine" })}>Fine turno, poi {chiViene(p)}</Tasto>
      <Fine filo />

      {apri === "magie" && <Magie p={p} e={e} onChiudi={() => setApri(null)} />}
      {apri === "abilita" && <UsaAbilita p={p} e={e} onChiudi={() => setApri(null)} />}
      {apri === "zaino" && <SchedaEroe p={p} id={e.id} primo="zaino" onChiudi={() => setApri(null)} />}
      {apri === "mobile" && <DoveCerca p={p} onChiudi={() => setApri(null)} />}
      {apri === "tesoro" && <Tesoro p={p} e={e} onChiudi={() => setApri(null)} />}
      {apri === "segreta" && <Segreta p={p} bloccato={bloccati(i)} senza={m.senzaPorta} onChiudi={() => setApri(null)} />}
      {apri === "trappola" && <Foglio titolo="Trappola" icona="trappola" onChiudi={() => setApri(null)}>
        <p>{infinito ? "Se un indizio ha svelato una trappola dietro una porta, chi sta accanto alla porta può provare a disinnescarla prima di aprire. Se fallisce, scatta e la porta si apre." : "Si cercano senza mostri in vista. Chi ha gli attrezzi, o il nano, può disinnescare una trappola trovata."}</p>
        <Trappola p={p} e={e} />
        <Tasto icona="fiducia" onClick={() => { agisci({ a: "azione", testo: infinito ? "si occupa di una trappola." : "cerca trappole." }); setApri(null); }}>{infinito ? "Segna l'azione" : "Ha cercato trappole: segna l'azione"}</Tasto>
      </Foglio>}
    </section>
  );
}

function DoveCerca({ p, onChiudi }: { p: Partita; onChiudi: () => void }) {
  const i = p.impresa!;
  const [altro, setAltro] = useState<string | null | undefined>(undefined);
  const stanze = Object.entries(i.stanze).filter(([, s]) => s.arredi.length > 0);
  const [dove, setDove] = useState<string | null>(null);
  if (altro !== undefined) return <SceltaMobile onChiudi={onChiudi} onScegli={(t) => { agisci({ a: "cerca-mobile", stanza: dove, arredo: null, mobile: t }); onChiudi(); }} />;
  const esplorate = Object.entries(i.stanze).filter(([, s]) => s.stato === "esplorata" || s.stato === "partenza");
  return (
    <Foglio titolo="Cerca in un mobile" icona="cerca" onChiudi={onChiudi}>
      <p>L'eroe deve starci accanto. Ogni mobile si cerca una volta sola.</p>
      {stanze.map(([s, st]) => (
        <div key={s} className="pila stretta"><h3>{nomeStanza(s).replace(/^l/, "L")}</h3>
          <div className="catalogo">{st.arredi.map((a) => <button key={a.id} type="button" disabled={a.cercato} className={a.cercato ? "velo" : ""} onClick={() => { agisci({ a: "cerca-mobile", stanza: s, arredo: a.id, mobile: a.tipo }); onChiudi(); }}><Img da="arredi" n={a.tipo} s={40} /><span>{trova(MOBILIO, a.tipo)?.nome}</span>{a.cercato && <small>già cercato</small>}</button>)}</div>
        </div>
      ))}
      <h3>Un mobile non segnato</h3>
      {esplorate.length > 0 && <label className="campo"><span>In quale stanza</span><select value={dove ?? ""} onChange={(x) => setDove(x.target.value || null)}><option value="">Non la segno</option>{esplorate.map(([s]) => <option key={s} value={s}>{nomeStanza(s).replace(/^l/, "L")}</option>)}</select></label>}
      <Tasto icona="piu" onClick={() => setAltro(null)}>Scegli il mobile</Tasto>
    </Foglio>
  );
}

function Tesoro({ p, e, onChiudi }: { p: Partita; e: Eroe; onChiudi: () => void }) {
  const i = p.impresa!;
  const [fatto, setFatto] = useState(false);
  const [oggetto, setOggetto] = useState(false);
  const [mostro, setMostro] = useState(false);
  const [stanza, setStanza] = useState<string | null>(null);
  const stanze = Object.entries(i.stanze).filter(([, s]) => s.stato === "esplorata" || s.stato === "partenza");
  const s = stanza ? i.stanze[stanza] : null;
  const gia = s ? (i.moduli.mobilio ? s.cercata.length > 0 : s.cercata.includes(e.id)) : false;
  const oro = (n: number) => { agisci({ a: "eroe", id: e.id, v: { oro: e.oro + n }, nota: "tesoro" }); onChiudi(); };
  if (oggetto) return <AggiungiOggetto eroe={e} primo="pozioni" onChiudi={onChiudi} />;
  if (mostro) return <PescaMostro p={p} fisso={1} subito titolo="Mostro errante" onChiudi={onChiudi} />;
  return (
    <Foglio titolo="Cerca tesori" icona="tesoro" onChiudi={onChiudi}>
      {!fatto ? (
        <>
          <p>Solo in una stanza, senza mostri. {i.moduli.mobilio ? "Con il mazzo Mobilio ogni stanza si cerca una volta sola, per tutto il gruppo." : "Ogni eroe può cercare una volta per stanza."}</p>
          {i.mostri.length > 0 && <p className="tenue">Ci sono ancora mostri in campo: controllate che non siano in questa stanza.</p>}
          {stanze.length > 0 && <label className="campo"><span>In quale stanza</span><select value={stanza ?? ""} onChange={(x) => setStanza(x.target.value || null)}><option value="">Non la segno</option>{stanze.map(([k, x]) => <option key={k} value={k}>{nomeStanza(k).replace(/^l/, "L")}{x.cercata.length ? " (già cercata)" : ""}</option>)}</select></label>}
          {gia && <p className="tenue">Questa stanza è già stata cercata.</p>}
          <Tasto tono="oro" icona="tesoro" largo disabled={gia} onClick={() => { agisci({ a: "cerca-tesoro", stanza }); setFatto(true); }}>Cerca e pesca una carta tesoro</Tasto>
        </>
      ) : (
        <>
          <p>Pescate una carta tesoro. Che cosa c'è scritto?</p>
          <div className="riga stretta">{[10, 15, 20, 25, 35, 50, 100].map((n) => <Tasto key={n} piccolo icona="moneta" onClick={() => oro(n)}>{n}</Tasto>)}</div>
          <div className="azioni">
            <Tasto icona="pozione" onClick={() => setOggetto(true)}>Una pozione o un oggetto</Tasto>
            <Tasto icona="mostro" onClick={() => setMostro(true)}>Mostro errante<small>Attacca subito</small></Tasto>
            <Tasto icona="trappola" onClick={() => { agisci({ a: "eroe", id: e.id, v: { bp: Math.max(0, e.bp - 1) }, nota: "trappola nel tesoro" }); onChiudi(); }}>Trappola<small>−1 Corpo</small></Tasto>
            <Tasto icona="no" onClick={onChiudi}>Niente</Tasto>
          </div>
        </>
      )}
    </Foglio>
  );
}

function Segreta({ p, bloccato, senza, onChiudi }: { p: Partita; bloccato: boolean; senza: string[]; onChiudi: () => void }) {
  const infinito = p.impresa!.modo !== "libretto";
  const trova_ = (stanza: string | null) => { agisci({ a: "porta-segreta", stanza, trovata: true }); onChiudi(); };
  return (
    <Foglio titolo="Porte segrete" icona="porta" onChiudi={onChiudi}>
      <p>{infinito ? "Nel dungeon infinito se ne trova una, sempre, ma solo se non c'è altro modo di raggiungere stanze inesplorate o di tornare all'inizio. La mette chi ha cercato." : "Si cercano senza mostri in vista. Guardate la mappa del libretto."}</p>
      {infinito && p.opzioni.mappa && <p className="avviso"><Icona n="mappa" /><span>{bloccato ? "Secondo la mappa siete bloccati: la porta c'è." : "Secondo la mappa c'è ancora una porta da aprire: non si trova niente."}</span></p>}
      {senza.length > 0 && <><strong>Porta verso</strong><div className="riga stretta">{senza.map((s) => <Tasto key={s} piccolo onClick={() => trova_(s)}>{nomeStanza(s)}</Tasto>)}</div></>}
      <div className="riga"><Tasto icona="corridoio" onClick={() => trova_(null)}>Trovata, sul corridoio</Tasto><Tasto icona="no" onClick={() => { agisci({ a: "porta-segreta", stanza: null, trovata: false }); onChiudi(); }}>Niente</Tasto></div>
    </Foglio>
  );
}

/* ---------- Turno dei mostri ---------- */

function FaseMostri({ p }: { p: Partita }) {
  const i = p.impresa!;
  const anziano = p.eroi.find((e) => e.id === i.anziano);
  const attesa = i.mostri.filter((m) => !m.agito);
  const vivi = p.eroi.filter(vivo);
  if (!i.evento.chiuso)
    return (
      <section className="carta pila">
        <div className="capo"><Img da="icone" n="evento" s={40} /><div><h1>Eventi</h1><p>Nessun mostro in campo: un dado, una volta per round. Con {i.soglia === 6 ? "6" : `${i.soglia} o più`} si {i.cartePerEvento > 1 ? `pescano ${i.cartePerEvento} carte` : "pesca una carta"}.</p></div></div>
        <Tiro largo testo="Tira per gli eventi" onFatto={({ somma }) => agisci({ a: "evento-tiro", n: somma })} />
      </section>
    );
  return (
    <section className="carta pila">
      <div className="capo"><Img da="icone" n="mostro" s={40} /><div><h1>{i.mostri.length ? "I mostri" : "Tutto tace"}</h1><p>{i.mostri.length ? (i.modo === "solo" ? `Li muove chi guida ${anziano?.nome}, uno per volta, nell'ordine che preferisce.` : "Li muove Zargon.") : i.evento.tiro ? `Il dado ha fatto ${i.evento.tiro}: nessun evento.` : "Nessun mostro in campo."}</p></div></div>
      {i.urlo && <p className="avviso bene">Urlo minaccioso: ogni mostro si difende con un dado in meno.</p>}
      <ul className="numeri">{i.mostri.map((m) => (
        <li key={m.id} className="volti">
          <b className={m.agito ? "velo" : ""}><Img da="ritratti" n={ritrattoMostro(m)} s={40} /></b>
          <h3>{m.nome}</h3>
          <ValoriMostro p={p} m={m} />
          {m.agito ? <p className="riga tenue"><Icona n="fiducia" />Ha agito</p> : m.dorme || m.salta ? (
            <div className="riga"><p>{m.dorme ? "Dorme: salta il turno." : "Salta questo turno."}</p>{m.dorme && m.mp > 0 && <small>Se la carta lo prevede, provi a svegliarsi.</small>}<Tasto piccolo onClick={() => agisci({ a: "mostro-agito", id: m.id })}>Avanti</Tasto></div>
          ) : (
            <>
              {i.modo === "solo" && attesa.find((x) => x.stile === m.stile)?.id === m.id && <Copione m={m} />}
              <div className="riga stretta">
                <Tasto piccolo icona="attacco" onClick={() => agisci({ a: "duello", v: nuovoDuello({ att: { tipo: "mostro", id: m.id }, ...(vivi.length === 1 ? { dif: { tipo: "eroe", id: vivi[0]!.id } } : {}) }) })}>Attacca</Tasto>
                {m.stile === "magia" && m.incantesimi > 0 && <Tasto piccolo icona="fuoco" onClick={() => agisci({ a: "mostro-cambia", id: m.id, v: { incantesimi: m.incantesimi - 1 } }, { a: "mostro-agito", id: m.id })}>Lancia, ne ha {m.incantesimi}</Tasto>}
                <Tasto piccolo icona="passi" onClick={() => agisci({ a: "mostro-agito", id: m.id })}>Solo movimento</Tasto>
              </div>
            </>
          )}
        </li>
      ))}</ul>
      <Tasto tono={attesa.length ? "" : "oro"} icona="turno" largo onClick={() => agisci({ a: "mostri-fine" })}>{attesa.length ? `Passa oltre, ${attesa.length === 1 ? "uno non ha" : `${attesa.length} non hanno`} agito` : "Avanti"}</Tasto>
    </section>
  );
}

/* ---------- Fine impresa ---------- */

function Epilogo({ p }: { p: Partita }) {
  const i = p.impresa!;
  const ep = i.epilogo!;
  const c = p.campagna;
  const vinta = ep.esito === "successo";
  const [oggetto, setOggetto] = useState<string | null>(null);
  const attivi = inGioco(p).filter((e) => e.stato === "attivo");
  const caccia = ep.caccia && c;
  const premiata = ep.finale || (caccia && c.caccia === "vinta");
  const r = ep.ricompensa != null ? ricompensa(ep.ricompensa) : null;
  return (
    <section className="carta pila">
      <div className="capo"><Img da="icone" n={vinta ? "corona" : "caduto"} s={40} /><div><h1>{vinta ? "Vittoria!" : ep.esito === "ritirata" ? "Ritirata" : "Sconfitta"}</h1><p>{i.missione.titolo}, {i.round} round, {i.uccisi.length} {i.uccisi.length === 1 ? "mostro abbattuto" : "mostri abbattuti"}, {i.indizi} indizi.</p></div></div>
      {vinta && i.missione.ricompensa && <p className="avviso bene">Ricompensa dell'impresa: {i.missione.ricompensa}</p>}
      {vinta && attivi.length > 0 && <Spartisci eroi={attivi} />}
      {i.missione.secondaria && <p>Missione secondaria: {i.missione.secondaria} ({{ aperta: "non risolta", vera: "era vera", falsa: "era una diceria falsa", compiuta: "compiuta" }[i.missione.statoSecondaria]}).</p>}
      {c && !caccia && <p>{vinta ? `Campagna: ${c.fatte} ${c.fatte === 1 ? "impresa" : "imprese"} su ${c.totale}.` : `Nessun secondo tentativo: per avanzare serve un'impresa nuova. Restate a ${c.fatte} su ${c.totale}.`}</p>}
      {ep.finale && <p className="avviso bene"><Icona n="fama" /><span>Campagna compiuta: +1 Fama a ogni eroe ancora in piedi. In città potrete dare la caccia {c && aChi(c.signore.nome)}.</span></p>}
      {caccia && c.caccia === "aperta" && (
        <div className="pila stretta"><h2>{c.signore.nome} è caduto?</h2>
          <p>Chi ha dato il colpo di grazia diventa Flagello e guadagna 1 Fama.</p>
          <div className="azioni">{attivi.map((e) => <Tasto key={e.id} tono={i.signoreUcciso === e.id ? "oro" : ""} onClick={() => agisci({ a: "caccia-esito", vinta: true, eroe: e.id })}><span className="riga stretta"><Img da="ritratti" n={e.ritratto} s={24} />{e.nome}</span></Tasto>)}</div>
          <Tasto icona="no" onClick={() => agisci({ a: "caccia-esito", vinta: false })}>È fuggito: tornerà con +1 Corpo</Tasto>
        </div>
      )}
      {premiata && (r == null ? <div className="pila stretta"><h2>Ricompensa di campagna</h2><Tiro largo testo="Tira il più anziano" onFatto={({ somma }) => agisci({ a: "ricompensa", dado: somma })} /></div> : (
        <div className="pila stretta"><h2>Ricompensa: {ep.ricompensa}</h2><p>{r.testo}</p>
          {(r.tipo === "mente" || r.tipo === "corpo") && attivi.map((e) => ep.premi[e.id] ? <p key={e.id}>{e.nome}: {ep.premi[e.id]}{ep.premi[e.id] === 6 ? `, +1 ${r.tipo === "mente" ? "Mente" : "Corpo"} massimo!` : ", niente di più."}</p> : <Tiro key={e.id} testo={`Dado di ${e.nome}`} onFatto={({ somma }) => agisci({ a: "premio", eroe: e.id, dado: somma })} />)}
          {r.tipo === "equipaggiamento" && <div className="azioni">{attivi.map((e) => <Tasto key={e.id} icona="zaino" onClick={() => setOggetto(e.id)}>Oggetto per {e.nome}</Tasto>)}</div>}
          {r.tipo === "abilita" && <><p>In città ognuno potrà imparare un'abilità gratis. Chi preferisce l'artefatto lo aggiunga qui.</p><div className="azioni">{attivi.map((e) => <Tasto key={e.id} icona="artefatto" disabled={!!ep.premi[e.id]} onClick={() => { agisci({ a: "premio", eroe: e.id, dado: 1 }); setOggetto(e.id); }}>Artefatto per {e.nome}</Tasto>)}</div></>}
        </div>
      ))}
      <Tasto tono="oro" icona="citta" largo disabled={(premiata && r == null) || !!(caccia && c.caccia === "aperta" && vinta)} onClick={() => agisci({ a: "citta" })}>Si torna in città</Tasto>
      {oggetto && <AggiungiOggetto eroe={p.eroi.find((e) => e.id === oggetto)!} primo={r?.tipo === "abilita" ? "artefatti" : "armeria"} onChiudi={() => setOggetto(null)} />}
    </section>
  );
}

/** Le monete promesse dall'impresa, date a tutti con un gesto invece che eroe per eroe. */
function Spartisci({ eroi }: { eroi: Eroe[] }) {
  const [v, setV] = useState("");
  const n = parseInt(v, 10) || 0;
  return (
    <div className="riga stretta">
      <Icona n="moneta" /><input className="quanto" aria-label="Monete a testa" inputMode="numeric" placeholder="Monete" value={v} onChange={(x) => setV(x.target.value.replace(/\D/g, "").slice(0, 5))} />
      <Tasto disabled={!n} onClick={() => { agisci(...eroi.map((e) => ({ a: "eroe" as const, id: e.id, v: { oro: e.oro + n }, nota: "ricompensa" }))); setV(""); }}>{n ? `${n} a testa` : "A testa"}</Tasto>
      <small>Per dividere o dare ad altri, dopo, usate le schede degli eroi.</small>
    </div>
  );
}
