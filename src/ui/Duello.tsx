import type { ReactNode } from "react";
import { contoDuello, haAbilita, type Conto } from "../motore/calcoli.ts";
import type { Duello as D, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Facce, Icona, Img, Passo, Spunta, Tasto, Tiro } from "./pezzi.tsx";
import { ritrattoMostro } from "./Mostri.tsx";

export const nuovoDuello = (v: Partial<D> & Pick<D, "att">): D => ({ dif: null, difesa: true, scelteA: {}, scelteD: {}, manA: 0, manD: 0, tiroA: null, tiroD: null, consuma: false, ...v });
const perc = (q: number) => `${Math.round(q * 100)}%`;

function Lato({ chi, volto, dadi, conto, titolo, children }: { chi: string; volto?: ReactNode; dadi: number; conto: Conto; titolo: string; children?: ReactNode }) {
  return (
    <div>
      {volto}
      <h3>{chi}</h3>
      <span className="dadi">{dadi}</span>
      <small>{dadi === 1 ? "dado" : "dadi"} {titolo}</small>
      <ul>{conto.voci.filter((v) => v.attiva && conto.voci.length > 1).map((v) => <li key={v.chiave}>{v.nome} {v.v > 0 ? "+" : "−"}{Math.abs(v.v)}</li>)}{conto.fisso && <li>{conto.fisso}</li>}</ul>
      {children}
    </div>
  );
}

const Volto = ({ n }: { n: string }) => <span className="volto"><Img da="ritratti" n={n} /></span>;

export function Duello({ p, d }: { p: Partita; d: D }) {
  const i = p.impresa!;
  const c = contoDuello(p, d);
  const cambia = (v: Partial<D>) => agisci({ a: "duello-cambia", v });
  const chiudi = () => agisci({ a: "duello", v: null });
  const attNome = d.att.nome ?? c.ae?.nome ?? c.am?.nome ?? "Attacco";
  const scelti = [...c.attacco.voci.filter((v) => v.scelta).map((v) => ({ v, lato: "scelteA" as const })), ...c.difesa.voci.filter((v) => v.scelta).map((v) => ({ v, lato: "scelteD" as const }))];

  if (!d.dif || (!c.de && !c.dm)) {
    const eroi = d.att.tipo !== "eroe";
    return (
      <section className="carta pila">
        <h2>{attNome} attacca. Chi?</h2>
        <div className="azioni">
          {eroi
            ? p.eroi.filter((e) => e.stato === "attivo").map((e) => <Tasto key={e.id} onClick={() => cambia({ dif: { tipo: "eroe", id: e.id } })}><span className="riga stretta"><Img da="ritratti" n={e.ritratto} s={24} />{e.nome}</span></Tasto>)
            : i.mostri.map((m) => <Tasto key={m.id} onClick={() => cambia({ dif: { tipo: "mostro", id: m.id } })}><span className="riga stretta"><Img da="ritratti" n={ritrattoMostro(m)} s={24} /><span>{m.nome}<small>Corpo {m.bp}/{m.bpMax}</small></span></span></Tasto>)}
        </div>
        <Tasto icona="annulla" onClick={chiudi}>Lascia perdere</Tasto>
      </section>
    );
  }

  const difeso = c.de?.nome ?? c.dm!.nome;
  const tirato = d.tiroA != null;
  const finito = tirato && (d.tiroD != null || c.dadiD === 0);
  const armi = c.ae?.zaino.filter((o) => o.tipo === "arma") ?? [];
  const abbattuto = c.ferite >= c.bp && c.ferite > 0;
  const astrale = c.am?.tipo === "astrale";
  return (
    <section className="carta pila" aria-label="Combattimento">
      <div className="scontro">
        <Lato chi={attNome} dadi={c.dadiA} conto={c.attacco} titolo="attacco" volto={c.ae || c.am ? <Volto n={c.ae ? c.ae.ritratto : ritrattoMostro(c.am!)} /> : <Icona n="trappola" s={40} />} />
        <Icona n="attacco" s={40} />
        <Lato chi={difeso} dadi={c.dadiD} conto={c.difesa} titolo="difesa" volto={<Volto n={c.de ? c.de.ritratto : ritrattoMostro(c.dm!)} />}><small>Corpo {c.bp}</small></Lato>
      </div>
      {!tirato && (
        <>
          <p className="mezzo">A segno {perc(c.previsione.aSegno)}, in media {c.previsione.media.toLocaleString("it", { minimumFractionDigits: 1, maximumFractionDigits: 1 })} ferite.{c.previsione.abbatte > 0 && ` ${c.de ? "Può cadere" : "Abbattuto"}: ${perc(c.previsione.abbatte)}.`}</p>
          {armi.length > 1 && d.att.dadi == null && (
            <div className="riga stretta" role="group" aria-label="Arma">{armi.map((o) => <Tasto key={o.id} piccolo premuto={c.w?.id === o.id} onClick={() => cambia({ arma: o.id })}>{o.nome} ({o.dadi})</Tasto>)}</div>
          )}
          {scelti.length > 0 && <div>{scelti.map(({ v, lato }) => <Spunta key={v.chiave} v={v.attiva} nota={v.nota} onCambia={(x) => cambia({ [lato]: { ...d[lato], [v.chiave]: x } })}>{v.nome} ({v.v > 0 ? "+" : "−"}{Math.abs(v.v)})</Spunta>)}</div>}
          <details><summary className="filo">Dadi in più o in meno</summary>
            <Passo icona="attacco" nome="Attacco" v={d.manA} min={-10} max={10} onCambia={(manA) => cambia({ manA })} />
            <Passo icona="difesa" nome="Difesa" v={d.manD} min={-10} max={10} onCambia={(manD) => cambia({ manD })} />
            <Spunta v={!d.difesa} onCambia={(x) => cambia({ difesa: !x })}>Il bersaglio non si difende</Spunta>
          </details>
          <Tiro n={c.dadiA} tipo="combattimento" icona="attacco" largo testo={`${attNome}: tira ${c.dadiA} ${c.dadiA === 1 ? "dado" : "dadi"}`} onFatto={({ f }) => cambia({ tiroA: f })} />
        </>
      )}
      {tirato && <div className="pila stretta" aria-live="polite"><small>Attacco: contano i teschi</small><Facce f={d.tiroA!} vale="teschio" /></div>}
      {tirato && !finito && <Tiro key="difesa" n={c.dadiD} tipo="combattimento" icona="difesa" largo testo={`${difeso}: difesa, ${c.dadiD} ${c.dadiD === 1 ? "dado" : "dadi"}`} onFatto={({ f }) => cambia({ tiroD: f })} />}
      {finito && (
        <>
          {d.tiroD && d.tiroD.length > 0 && <div className="pila stretta"><small>Difesa: contano gli scudi {c.para === "bianco" ? "bianchi" : "neri"}</small><Facce f={d.tiroD} vale={c.para} /></div>}
          <p className="esito" aria-live="polite">{c.schivata ? "Schivata!" : c.invulnerabile ? "È invulnerabile" : c.ferite === 0 ? "Nessuna ferita" : astrale ? `${c.ferite} ${c.ferite === 1 ? "artefatto distrutto" : "artefatti distrutti"}` : `${c.ferite} ${c.ferite === 1 ? "ferita" : "ferite"}${abbattuto ? (c.de ? ": è a zero!" : ": abbattuto!") : ""}`}</p>
          <Tasto tono="oro" icona="fiducia" largo onClick={() => agisci({ a: "ferite" })}>{c.ferite ? "Segna e continua" : "Continua"}</Tasto>
          <button type="button" className="filo" onClick={() => cambia({ tiroA: null, tiroD: null })}>Tira di nuovo{c.ae && haAbilita(c.ae, "reroll") ? " (abilità)" : ""}</button>
        </>
      )}
      {!tirato && <button type="button" className="filo" onClick={chiudi}>Lascia perdere</button>}
    </section>
  );
}
