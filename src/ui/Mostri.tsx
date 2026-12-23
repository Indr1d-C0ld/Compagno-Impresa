import { useState } from "react";
import { MOSTRI, trova } from "../motore/dati.ts";
import { copione, difficoltaDi, statMostro } from "../motore/calcoli.ts";
import { mostroDa, type NuovoMostro } from "../motore/partita.ts";
import type { Mostro, Partita, Stile } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Campo, Foglio, Icona, Img, Pannello, Passo, Scelta, Spunta, Tasto } from "./pezzi.tsx";

export const ritrattoMostro = (m: { tipo: string; signore?: boolean }) => (m.signore ? "signore" : trova(MOSTRI, m.tipo) ? m.tipo : "sconosciuto");
const STILI: { v: Stile; t: string }[] = [{ v: "mischia", t: "Mischia" }, { v: "distanza", t: "Distanza" }, { v: "magia", t: "Magia" }];

/** Catalogo da cui mettere in campo un mostro. `fisso`: quanti ne servono, senza chiederlo. */
export function PescaMostro({ p, fisso, subito, onFatto, onChiudi, titolo = "Mostri in campo" }: { p: Partita; fisso?: number; subito?: boolean; onFatto?: () => void; onChiudi: () => void; titolo?: string }) {
  const [n, setN] = useState(fisso ?? 1);
  const [m, setM] = useState<NuovoMostro | null>(null);
  const c = p.campagna;
  const metti = (x: NuovoMostro) => { agisci({ a: "mostro", m: x, n, subito: subito ?? false }); onFatto?.(); onChiudi(); };
  const cambia = (v: Partial<NuovoMostro>) => setM((x) => (x ? { ...x, ...v } : x));
  return (
    <Foglio titolo={titolo} icona="mostro" onChiudi={onChiudi}>
      {!m && (
        <>
          <p className="tenue">{difficoltaDi(p).righe.length > 0 ? "I ritocchi della Fama si aggiungono da soli." : "Toccate il mostro scritto sulla carta."}</p>
          <Passo nome="Quanti" v={n} min={1} max={12} onCambia={setN} />
          <div className="catalogo">
            {MOSTRI.filter((t) => t.id !== "astrale").map((t) => (
              <button key={t.id} type="button" onClick={() => (t.confermare ? setM(mostroDa(t.id)) : metti(mostroDa(t.id)))}>
                <Img da="ritratti" n={t.id} s={40} /><span>{t.nome}</span>
              </button>
            ))}
            {c && <button type="button" onClick={() => setM({ tipo: "signore", nome: c.signore.nome, mv: c.signore.mv, ad: c.signore.ad, dd: c.signore.dd, bpMax: c.signore.bp, mp: c.signore.mp, stile: c.signore.stile, incantesimi: c.signore.incantesimi, nota: c.signore.nota, signore: true })}><Img da="ritratti" n="signore" s={40} /><span>{c.signore.nome}</span></button>}
            <button type="button" onClick={() => setM(mostroDa("orco", { tipo: "altro", nome: "Mostro" }))}><Img da="ritratti" n="sconosciuto" s={40} /><span>Su misura</span></button>
          </div>
          <Tasto tono="piatto" icona="opzioni" onClick={() => setM(mostroDa("goblin"))}>Ritocca i valori prima</Tasto>
        </>
      )}
      {m && (
        <>
          <Campo nome="Nome" v={m.nome} onCambia={(nome) => cambia({ nome })} />
          <label className="campo"><span>Partite da</span>
            <select value={m.tipo} onChange={(e) => setM(mostroDa(e.target.value))}>
              {!trova(MOSTRI, m.tipo) && <option value={m.tipo}>{m.nome}</option>}
              {MOSTRI.map((t) => <option key={t.id} value={t.id}>{t.nome}</option>)}
            </select>
          </label>
          <Valori m={m} cambia={cambia} />
          <Passo nome="Quanti" v={n} min={1} max={12} onCambia={setN} />
          <Tasto tono="oro" largo onClick={() => metti(m)}>Metti in campo</Tasto>
        </>
      )}
    </Foglio>
  );
}

function Valori({ m, cambia }: { m: NuovoMostro; cambia: (v: Partial<NuovoMostro>) => void }) {
  return (
    <>
      <div className="schede stretta">
        <Passo icona="passi" nome="Movimento" v={m.mv} onCambia={(mv) => cambia({ mv })} />
        <Passo icona="attacco" nome="Attacco" v={m.ad} max={15} onCambia={(ad) => cambia({ ad })} />
        <Passo icona="difesa" nome="Difesa" v={m.dd} max={15} onCambia={(dd) => cambia({ dd })} />
        <Passo icona="corpo" nome="Corpo" v={m.bpMax} min={1} max={30} onCambia={(bpMax) => cambia({ bpMax })} />
        <Passo icona="mente" nome="Mente" v={m.mp} max={15} onCambia={(mp) => cambia({ mp })} />
        {m.stile === "magia" && <Passo icona="fuoco" nome="Incantesimi" v={m.incantesimi ?? 0} max={9} onCambia={(incantesimi) => cambia({ incantesimi })} />}
      </div>
      <Scelta nome="Come combatte" v={m.stile} voci={STILI} onCambia={(stile) => cambia({ stile })} />
      <Spunta v={!!m.nonMorto} onCambia={(nonMorto) => cambia({ nonMorto })}>Non morto</Spunta>
    </>
  );
}

export function SchedaMostro({ p, id, onChiudi }: { p: Partita; id: string; onChiudi: () => void }) {
  const m = p.impresa?.mostri.find((x) => x.id === id);
  if (!m) return null;
  const cambia = (v: Partial<Mostro>) => agisci({ a: "mostro-cambia", id, v });
  return (
    <Foglio titolo={m.nome} icona="mostro" onChiudi={onChiudi}>
      <Passo icona="corpo" nome={`Corpo adesso, su ${m.bpMax}`} v={m.bp} max={m.bpMax} onCambia={(bp) => { cambia({ bp }); if (bp <= 0) onChiudi(); }} />
      <div className="riga">
        <Spunta v={!!m.dorme} onCambia={(dorme) => cambia({ dorme })}>Dorme</Spunta>
        <Spunta v={!!m.salta} onCambia={(salta) => cambia({ salta })}>Salta il prossimo turno</Spunta>
      </div>
      <Campo nome="Nome" v={m.nome} onCambia={(nome) => cambia({ nome })} />
      <Valori m={m} cambia={cambia} />
      <Campo nome="Nota" v={m.nota ?? ""} righe={2} onCambia={(nota) => cambia({ nota })} />
      <div className="piede">
        <Tasto tono="rosso" icona="mostro" onClick={() => { cambia({ bp: 0 }); onChiudi(); }}>Abbattuto</Tasto>
        <Tasto icona="no" onClick={() => { agisci({ a: "mostro-via", id }); onChiudi(); }}>Togli senza abbatterlo</Tasto>
      </div>
    </Foglio>
  );
}

export function ValoriMostro({ p, m }: { p: Partita; m: Mostro }) {
  const s = statMostro(p, m);
  return (
    <span className="valori">
      <span>Movimento <b>{s.mv}</b></span><span>Attacco <b>{s.ad}</b></span><span>Difesa <b>{s.dd}</b></span><span>Corpo <b>{m.bp}/{m.bpMax}</b></span>{m.mp > 0 && <span>Mente <b>{m.mp}</b></span>}
    </span>
  );
}

export function ListaMostri({ p }: { p: Partita }) {
  const i = p.impresa!;
  const [apri, setApri] = useState<string | null>(null);
  const [nuovo, setNuovo] = useState(false);
  return (
    <Pannello titolo={i.mostri.length ? `Mostri: ${i.mostri.length}` : "Nessun mostro"} icona="mostro" extra={<Tasto icona="piu" piccolo title="Aggiungi mostri" onClick={() => setNuovo(true)} />}>
      {i.mostri.length === 0 ? <p className="tenue">Li aggiunge la guida quando aprite una stanza, oppure voi con il più.</p> : (
        <ul>{i.mostri.map((m) => (
          <li key={m.id} className="mostro">
            <span className={m.agito && i.fase === "mostri" ? "volto velo" : "volto"}><Img da="ritratti" n={ritrattoMostro(m)} s={40} /></span>
            <div className="riga" style={{ justifyContent: "space-between" }}><strong>{m.nome}</strong><Tasto icona="opzioni" piccolo title={`Scheda di ${m.nome}`} onClick={() => setApri(m.id)} /></div>
            <ValoriMostro p={p} m={m} />
            <span className="riga stretta">
              {m.dorme && <span className="gettone bene">Dorme</span>}{m.salta && <span className="gettone bene">Salta il turno</span>}{m.signore && <span className="gettone male">Signore del Male</span>}{m.nonMorto && <span className="gettone">Non morto</span>}
              {m.nota && <small className="tenue">{m.nota}</small>}
            </span>
          </li>
        ))}</ul>
      )}
      {apri && <SchedaMostro p={p} id={apri} onChiudi={() => setApri(null)} />}
      {nuovo && <PescaMostro p={p} onChiudi={() => setNuovo(false)} />}
    </Pannello>
  );
}

export function Copione({ m }: { m: Mostro }) {
  return <ol className="copione">{copione(m).map((r) => <li key={r}><small>{r}</small></li>)}</ol>;
}
export { Icona };
