import { useState, type ReactNode } from "react";
import { EVENTI, MOBILIO, VICINE, SUL_CORRIDOIO, nomeStanza, numeroStanza, trova } from "../motore/dati.ts";
import { difficoltaDi, disinnesca, disinnescoFallito, eroeDiTurno, statoMappa, tuttoRaggiungibile } from "../motore/calcoli.ts";
import type { Eroe, Partita, PortaCorridoio, Procedura } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Facce, Icona, Img, NOME_FACCIA, Passo, Tasto, Tiro } from "./pezzi.tsx";
import { SceltaMobile, Tabellone } from "./Mappa.tsx";
import { PescaMostro } from "./Mostri.tsx";
import { Assaggia, restano, Voci } from "./Effetti.tsx";
import { nuovoDuello } from "./Duello.tsx";

type Di<T extends Procedura["tipo"]> = Extract<Procedura, { tipo: T }>;
const cambia = (pr: Procedura) => agisci({ a: "procedura", v: pr });
const chiudi = () => agisci({ a: "procedura", v: null });
const Punto = ({ n, titolo, children }: { n: number; titolo: string; children?: ReactNode }) => <li><b>{n}</b><h3>{titolo}</h3>{children}</li>;

export function Trappola({ p, e }: { p: Partita; e: Eroe | undefined }) {
  const [esito, setEsito] = useState<{ f: "teschio" | "bianco" | "nero"; ok: boolean } | null>(null);
  const [dadi, setDadi] = useState(3);
  const come = e ? disinnesca(e) : null;
  const piu = difficoltaDi(p).trappole;
  return (
    <div className="pila stretta">
      {e && come && (esito
        ? <p className="riga"><Facce f={[esito.f]} />{esito.ok ? "Disinnescata: scartate la carta." : `Scatta! Con ${NOME_FACCIA[esito.f]} ${come === "nano" ? "il nano" : "chi usa gli attrezzi"} fallisce.`}</p>
        : <Tiro tipo="combattimento" icona="attrezzi" tono="" testo={`${e.nome} prova a disinnescarla`} onFatto={({ f }) => setEsito({ f: f[0]!, ok: !disinnescoFallito(come, f[0]!) })} />)}
      {e && !come && <small>{e.nome} non ha gli attrezzi: la trappola scatta.</small>}
      <div className="riga"><Passo nome="Attacca con" v={dadi} min={1} max={9} onCambia={setDadi} /><Tasto icona="trappola" onClick={() => agisci({ a: "duello", v: nuovoDuello({ att: { tipo: "altro", id: "", nome: "Trappola", dadi: dadi + piu } }) })}>Tira{piu ? ` (+${piu} Fama)` : ""}</Tasto></div>
    </div>
  );
}

export function ApriStanza({ p, pr }: { p: Partita; pr: Di<"stanza"> }) {
  const i = p.impresa!;
  const e = eroeDiTurno(p);
  const [mostri, setMostri] = useState(false);
  const [mobili, setMobili] = useState(false);
  const m = statoMappa(i.stanze);
  const infinito = i.modo !== "libretto";
  if (pr.passo === 0) {
    const con = m.coperte.filter((s) => i.stanze[s]!.porta);
    const si = con.length ? con : m.coperte;
    return (
      <section className="carta pila"><h2>Quale stanza si apre?</h2>
        <Tabellone stanze={i.stanze} si={si} onScegli={(s) => cambia({ ...pr, stanza: s, passo: 1 })} />
        <div className="riga"><Tasto onClick={() => cambia({ ...pr, passo: 1 })}>Non è segnata sulla mappa</Tasto><Tasto icona="annulla" onClick={chiudi}>Lascia perdere</Tasto></div>
      </section>
    );
  }
  const stanza = pr.stanza ? i.stanze[pr.stanza]! : null;
  const dopo = pr.stanza ? VICINE[pr.stanza]!.filter((s) => i.stanze[s]!.stato === "coperta") : m.coperte.filter((s) => !i.stanze[s]!.porta);
  const corridoio = !pr.stanza || SUL_CORRIDOIO.has(pr.stanza);
  const facolta = tuttoRaggiungibile(i) || m.coperte.every((s) => s === pr.stanza || i.stanze[s]!.porta);
  let n = 0;
  return (
    <section className="carta pila">
      <h2>{pr.stanza ? nomeStanza(pr.stanza).replace(/^l/, "L") : "Si apre una stanza"}{stanza && stanza.carte > 0 ? `: ${stanza.carte} ${stanza.carte === 1 ? "carta" : "carte"}` : ""}</h2>
      <ol className="numeri">
        {infinito && <Punto n={++n} titolo="Leggete le carte"><p>Voltate tutte le carte della stanza.{stanza && stanza.arredi.length > 0 ? ` Già segnati: ${stanza.arredi.map((a) => trova(MOBILIO, a.tipo)?.nome.toLowerCase()).join(", ")}.` : ""}</p></Punto>}
        <Punto n={++n} titolo="Mostri e mobili">
          <small>{infinito ? "Ovunque nella stanza, ma non davanti all'eroe. Se non c'è posto, i mobili vanno in una stanza coperta e i mostri nella stanza iniziale." : "Come indicato sulla mappa del libretto."}</small>
          <div className="riga">
            <Tasto icona="mostro" onClick={() => setMostri(true)}>Mostri{pr.mostri ? `: ${pr.mostri}` : ""}</Tasto>
            {pr.stanza && <Tasto icona="tesoro" onClick={() => setMobili(true)}>Mobili{stanza?.arredi.length ? `: ${stanza.arredi.length}` : ""}</Tasto>}
          </div>
        </Punto>
        {infinito && (
          <Punto n={++n} titolo="Una porta nuova">
            <p>{facolta ? "Facoltativa: ogni stanza con carte è già raggiungibile." : "Una porta chiusa verso una stanza accanto con carte, o verso il corridoio."}</p>
            <div className="riga stretta" role="group" aria-label="Porta nuova verso">
              {dopo.map((s) => <Tasto key={s} piccolo premuto={pr.porta === s} onClick={() => cambia({ ...pr, porta: pr.porta === s ? null : s })}>Stanza {numeroStanza(s)}</Tasto>)}
              {corridoio && <Tasto piccolo icona="corridoio" premuto={pr.porta === "corridoio"} onClick={() => cambia({ ...pr, porta: pr.porta === "corridoio" ? null : "corridoio" })}>Corridoio</Tasto>}
            </div>
          </Punto>
        )}
        <Punto n={++n} titolo="Trappole">
          <Passo icona="trappola" nome="Carte trappola" v={pr.trappole} max={6} onCambia={(trappole) => cambia({ ...pr, trappole })} />
          {pr.trappole > 0 && <Trappola key={pr.trappole} p={p} e={e} />}
        </Punto>
        {infinito && (
          <Punto n={++n} titolo="Indizi e scarti">
            <Passo icona="indizio" nome="Indizi trovati" v={i.indizi} max={4} onCambia={(v) => agisci({ a: "indizi", n: v - i.indizi })} />
            <p>Le altre carte vanno negli scarti, accanto al tabellone.</p>
          </Punto>
        )}
      </ol>
      <Tasto tono="oro" icona="fiducia" largo onClick={() => agisci({ a: "stanza-aperta" })}>{infinito && !pr.porta && !facolta ? "Riprendete, senza porta nuova" : "Fatto, si riprende"}</Tasto>
      <button type="button" className="filo" onClick={chiudi}>Lascia perdere</button>
      {mostri && <PescaMostro p={p} onChiudi={() => setMostri(false)} titolo="Che mostri ci sono?" />}
      {mobili && pr.stanza && <SceltaMobile titolo="Che mobili ci sono?" onScegli={(t) => { agisci({ a: "arredo", stanza: pr.stanza!, tipo: t }); setMobili(false); }} onChiudi={() => setMobili(false)} />}
    </section>
  );
}

export function ApriCorridoio({ p, pr }: { p: Partita; pr: Di<"corridoio"> }) {
  const i = p.impresa!;
  const m = statoMappa(i.stanze);
  const [mostro, setMostro] = useState<number | null>(null);
  const mappa = p.opzioni.mappa && m.coperte.length > 0;
  const facolta = tuttoRaggiungibile(i);
  const porta = (n: number, v: Partial<PortaCorridoio>) => cambia({ ...pr, porte: pr.porte.map((d, k) => (k === n ? { ...d, ...v } : d)) });
  const poni = (q: number) => cambia({ ...pr, porte: Array.from({ length: q }, (_, k) => pr.porte[k] ?? { stanza: null, tiro: null, errante: "" }) });
  const pronte = pr.porte.every((d) => d.tiro && (d.tiro !== "teschio" || d.errante) && (!mappa || d.stanza || m.senzaPorta.length < pr.porte.length));
  return (
    <section className="carta pila"><h2>Porta sul corridoio</h2>
      <ol className="numeri">
        <Punto n={1} titolo="Quante porte nuove?">
          <p>{facolta ? "Ogni stanza con carte ha già una porta: metterne altre è facoltativo." : "Una o due porte chiuse, ovunque lungo il corridoio, verso stanze con carte."}</p>
          <div className="riga stretta" role="group" aria-label="Porte nuove">{[...(facolta || m.coperte.length === 0 ? [0] : []), 1, 2].map((q) => <Tasto key={q} piccolo premuto={pr.porte.length === q} onClick={() => poni(q)}>{q === 0 ? "Nessuna" : q}</Tasto>)}</div>
        </Punto>
        {pr.porte.map((d, n) => (
          <Punto key={n} n={n + 2} titolo={pr.porte.length > 1 ? (n ? "Seconda porta" : "Prima porta") : "La porta"}>
            {mappa && (d.stanza ? <p className="riga">Porta alla stanza {numeroStanza(d.stanza)}. <button type="button" className="filo" onClick={() => porta(n, { stanza: null })}>Cambia</button></p>
              : <Tabellone stanze={i.stanze} si={m.senzaPorta.filter((s) => !pr.porte.some((x) => x.stanza === s))} onScegli={(s) => porta(n, { stanza: s })} />)}
            <p>Mettete anche un blocco di pietra nel corridoio, senza chiudere la strada verso le porte.</p>
            {!d.tiro ? <Tiro tipo="combattimento" testo="Tira: teschio, mostro errante" onFatto={({ f }) => porta(n, { tiro: f[0]! })} /> : (
              <div className="pila stretta">
                <p className="riga"><Facce f={[d.tiro]} />{d.tiro === "teschio" ? "Arriva un mostro errante." : "Nessun mostro errante."}</p>
                {d.tiro === "teschio" && (d.errante ? <p className="riga tenue"><Icona n="fiducia" />{d.errante === "mostro" ? "Mostro nel corridoio, vicino alla porta." : "Negli scarti non c'erano mostri."}</p> : (
                  <><small>Pescate dagli scarti finché esce un mostro e mettetelo nel corridoio, il più vicino possibile alla porta.</small>
                    <div className="riga"><Tasto icona="mostro" onClick={() => setMostro(n)}>Scegli il mostro</Tasto><Tasto onClick={() => porta(n, { errante: "vuoto" })}>Nessun mostro negli scarti</Tasto></div></>
                ))}
              </div>
            )}
          </Punto>
        ))}
      </ol>
      <Tasto tono="oro" icona="fiducia" largo disabled={!pronte} onClick={() => agisci({ a: "corridoio-fatto" })}>Fatto, si riprende</Tasto>
      <button type="button" className="filo" onClick={chiudi}>Lascia perdere</button>
      {mostro != null && <PescaMostro p={p} fisso={1} onFatto={() => porta(mostro, { errante: "mostro" })} onChiudi={() => setMostro(null)} titolo="Mostro errante" />}
    </section>
  );
}

export function CercaMobile({ p, pr }: { p: Partita; pr: Di<"mobile"> }) {
  const m = trova(MOBILIO, pr.mobile)!;
  const e = eroeDiTurno(p);
  const somma = pr.tiro == null ? null : pr.tiro + pr.bonus;
  const r = somma == null ? null : m.esiti?.find((x) => somma >= x.da && somma <= x.a);
  const ancora = pr.voci.some((x) => x.t === "ancora");
  const mancano = restano(pr.voci, pr.chiuse);
  const finito = m.soloAssaggio || pr.tiro != null;
  return (
    <section className="carta pila">
      <div className="capo"><Img da="arredi" n={m.id} /><div><h2>{m.nome}</h2><p>{e?.nome} {m.soloAssaggio ? "si avvicina." : "fruga."}</p></div></div>
      {!m.soloAssaggio && (pr.tiro == null ? <Tiro n={2} largo testo="Tira 2 dadi" onFatto={({ somma: t }) => agisci({ a: "mobile-tiro", tiro: t })} /> : <div className="riga"><span className="esito">{somma}</span><p style={{ flex: 1 }}><strong>{r?.testo ?? "Niente."}</strong></p></div>)}
      {pr.voci.length > 0 && <Voci p={p} voci={pr.voci} chiuse={pr.chiuse} fonte={m.nome} chi={e} />}
      {finito && m.assaggio && <><hr />{m.invito && <p>{m.invito}</p>}<Assaggia p={p} id={m.assaggio} /></>}
      {finito && <Tasto tono={mancano ? "" : "oro"} icona="fiducia" largo onClick={() => agisci({ a: "mobile-fatto", ancora })}>{mancano ? `Chiudi e salta ${mancano === 1 ? "l'effetto rimasto" : `i ${mancano} effetti rimasti`}` : "Fatto"}</Tasto>}
      {!finito && <button type="button" className="filo" onClick={chiudi}>Lascia perdere</button>}
    </section>
  );
}

export function Evento({ p, pr }: { p: Partita; pr: Di<"evento"> }) {
  const [cerca, setCerca] = useState("");
  const c = trova(EVENTI, pr.carta);
  if (!c) {
    const q = cerca.trim().toLowerCase();
    const lista = EVENTI.filter((x) => !q || x.nome.toLowerCase().includes(q) || x.en.toLowerCase().includes(q));
    return (
      <section className="carta pila"><h2>Evento! Pescate {pr.daPescare === 1 ? "una carta" : `la prima di ${pr.daPescare} carte`}</h2>
        <label className="campo"><span>Quale è uscita?</span><input value={cerca} onChange={(x) => setCerca(x.target.value)} placeholder="Nome italiano o inglese" autoComplete="off" /></label>
        <div className="azioni lunga">{lista.map((x) => <Tasto key={x.id} onClick={() => agisci({ a: "evento-carta", carta: x.id })}>{x.nome}<small>{x.en}</small></Tasto>)}</div>
        <Tasto onClick={() => agisci({ a: "evento-risolto" })}>La leggiamo noi, è fatta</Tasto>
      </section>
    );
  }
  const mancano = c.scelta && pr.chiuse.length ? 0 : restano(pr.voci, pr.chiuse);
  return (
    <section className="carta pila">
      <div className="capo"><Img da="icone" n="evento" s={40} /><div><h2>{c.nome}</h2><small>{c.en}</small></div></div>
      <p>{c.nota}</p>
      {p.impresa!.modo === "solo" && <small>Dove la carta fa scegliere Zargon, sceglie il giocatore più giovane.</small>}
      {pr.voci.length > 0 && <Voci p={p} voci={pr.voci} chiuse={pr.chiuse} fonte={c.nome} chi={eroeDiTurno(p)} scelta={c.scelta} />}
      <Tasto tono={mancano ? "" : "oro"} icona="fiducia" largo onClick={() => agisci({ a: "evento-risolto" })}>{mancano ? "Chiudi l'evento così" : pr.daPescare > 1 ? "Fatto, prossima carta" : "Evento risolto"}</Tasto>
      <button type="button" className="filo" onClick={() => agisci({ a: "evento-carta", carta: null })}>Non era questa carta</button>
    </section>
  );
}
