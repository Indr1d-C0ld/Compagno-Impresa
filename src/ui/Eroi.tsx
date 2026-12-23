import { useState } from "react";
import { ABILITA, CONDIZIONI, trova } from "../motore/dati.ts";
import { arma, carteDi, classe, contoDifesa, eroeDiTurno, vietatoA, vivo } from "../motore/calcoli.ts";
import type { Eroe, Oggetto, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Campo, Foglio, Icona, Img, Passo, Scelta, Segni, Tasto, Tiro } from "./pezzi.tsx";
import { AggiungiOggetto, dati } from "./Oggetti.tsx";
import { ritrattoMostro } from "./Mostri.tsx";
import { descrivi } from "./Effetti.tsx";

const MOD = { ad: "attacco", dd: "difesa", mov: "movimento" };
const DUR = { impresa: "per l'impresa", attacco: "prossimo attacco", difesa: "prossima difesa", ferita: "fino a una ferita" };

export function Stati({ e, tocca }: { e: Eroe; tocca?: boolean }) {
  if (!e.mods.length && !e.cond.length && e.mp > 0) return null;
  return (
    <span className="riga stretta">
      {e.mp <= 0 && <span className="gettone male">Mente a zero</span>}
      {e.cond.map((c) => <span key={c.id} className="gettone male" title={CONDIZIONI[c.id]?.testo}>{c.nome}{tocca && <button type="button" aria-label={`Togli ${c.nome}`} onClick={() => agisci({ a: "condizione-via", eroe: e.id, cond: c.id })}>×</button>}</span>)}
      {e.mods.map((m) => <span key={m.id} className={`gettone ${m.v > 0 ? "bene" : "male"}`} title={`${m.fonte}, ${DUR[m.durata]}`}>{m.v > 0 ? "+" : "−"}{Math.abs(m.v)} {MOD[m.cosa]}{tocca && <><small>{DUR[m.durata]}</small><button type="button" aria-label={`Togli ${m.fonte}`} onClick={() => agisci({ a: "mod-via", eroe: e.id, mod: m.id })}>×</button></>}</span>)}
    </span>
  );
}

export function Compagnia({ p }: { p: Partita }) {
  const [apri, setApri] = useState<string | null>(null);
  const i = p.impresa;
  const t = eroeDiTurno(p);
  const lista = i ? i.ordine.map((id) => p.eroi.find((e) => e.id === id)).filter((e): e is Eroe => !!e) : p.eroi;
  return (
    <>
      <div className="compagnia">
        {lista.map((e) => (
          <button key={e.id} type="button" className={`eroe ${t?.id === e.id && i?.fase === "eroe" ? "tocca" : ""} ${e.stato === "attivo" || e.stato === "morente" ? "" : "giu"}`} onClick={() => setApri(e.id)} aria-label={`${e.nome}, Corpo ${e.bp} su ${e.bpMax}, Mente ${e.mp} su ${e.mpMax}. Apri la scheda`}>
            <span className={`pedina p${e.giocatore}`} />
            <Img da="ritratti" n={e.ritratto} s={40} />
            <span className="nome">{e.nome}</span>
            {e.stato === "caduto" ? <span className="riga stretta"><Icona n="caduto" />Caduto</span> : <span className="punti"><Segni tipo="cuore" n={e.bp} max={e.bpMax} /><Segni tipo="goccia" n={e.mp} max={e.mpMax} /></span>}
          </button>
        ))}
      </div>
      {apri && <SchedaEroe p={p} id={apri} onChiudi={() => setApri(null)} />}
    </>
  );
}

type Pagina = "stato" | "zaino" | "magie" | "abilita";
export function SchedaEroe({ p, id, onChiudi, primo = "stato" }: { p: Partita; id: string; onChiudi: () => void; primo?: Pagina }) {
  const e = p.eroi.find((x) => x.id === id);
  const [pag, setPag] = useState<Pagina>(primo);
  if (!e) return null;
  const cambia = (v: Partial<Eroe>) => agisci({ a: "eroe", id, v });
  const pagine: { v: Pagina; t: string }[] = [{ v: "stato", t: "Stato" }, { v: "zaino", t: "Zaino" }, ...(e.magie.length ? [{ v: "magie" as const, t: "Magie" }] : []), { v: "abilita", t: "Abilità" }];
  const w = arma(e);
  return (
    <Foglio titolo={e.nome} icona="corpo" onChiudi={onChiudi}>
      <Scelta nome="Pagina" muto v={pag} voci={pagine} onCambia={setPag} />
      {pag === "stato" && (
        <>
          <div className="schedina"><Img da="ritratti" n={e.ritratto} s={40} /><div>
            <p className="tenue">{classe(e).nome}{e.titolo ? `, ${e.titolo}` : ""}. Attacca con {w ? `${w.nome.toLowerCase()} (${w.dadi} ${w.dadi === 1 ? "dado" : "dadi"})` : "le mani (1 dado)"}, si difende con {contoDifesa(e).totale}.</p>
            <Stati e={e} tocca />
          </div></div>
          <Passo icona="corpo" nome={`Corpo, su ${e.bpMax}`} v={e.bp} max={e.bpMax} onCambia={(bp) => cambia({ bp })} />
          <Passo icona="mente" nome={`Mente, su ${e.mpMax}`} v={e.mp} max={e.mpMax} onCambia={(mp) => cambia({ mp })} />
          <Monete e={e} />
          <Campo nome="Note" righe={2} v={e.note} onCambia={(note) => cambia({ note })} />
          <details><summary className="filo">Correggi la scheda</summary>
            <div className="pila stretta">
              <Campo nome="Nome" v={e.nome} onCambia={(nome) => cambia({ nome: nome.trim() || e.nome })} />
              <Passo nome="Corpo massimo" v={e.bpMax} min={1} max={20} onCambia={(bpMax) => cambia({ bpMax })} />
              <Passo nome="Mente massima" v={e.mpMax} min={1} max={20} onCambia={(mpMax) => cambia({ mpMax })} />
              <Passo nome="Dadi difesa di base" v={e.dd} max={9} onCambia={(dd) => cambia({ dd })} />
              <Passo nome="Fama" v={e.fama} max={9} onCambia={(fama) => cambia({ fama })} />
              {e.stato === "caduto" && <Tasto icona="corpo" onClick={() => cambia({ stato: "attivo", eredita: false, bp: 1 })}>Riporta in gioco</Tasto>}
            </div>
          </details>
        </>
      )}
      {pag === "zaino" && <Zaino p={p} e={e} />}
      {pag === "magie" && <ul className="elenco">{carteDi(e).map(({ carta, usata }) => (
        <li key={carta.id}><div><strong className="riga stretta"><Icona n={carta.scuola} />{carta.nome}</strong><small>{carta.nota}</small></div>
          <Tasto piccolo premuto={usata} onClick={() => cambia({ magie: e.magie.map((m) => (m.id === carta.id ? { ...m, usata: !usata } : m)) })}>{usata ? "Usata" : "Pronta"}</Tasto></li>
      ))}</ul>}
      {pag === "abilita" && <>{e.abilita.length === 0 && <p className="tenue">Nessuna abilità. Si imparano in città con le monete, dal mazzo Abilità Eroiche.</p>}
        <ul className="elenco">{e.abilita.map((a) => <li key={a.id}><div><strong>{a.nome}</strong><small>{a.nota}</small></div>{trova(ABILITA, a.id)?.unaVolta && <Tasto piccolo premuto={a.usata} onClick={() => cambia({ abilita: e.abilita.map((x) => (x.id === a.id ? { ...x, usata: !a.usata } : x)) })}>{a.usata ? "Usata" : "Pronta"}</Tasto>}</li>)}</ul></>}
    </Foglio>
  );
}

export function Monete({ e }: { e: Eroe }) {
  const [v, setV] = useState("");
  const n = Math.max(0, parseInt(v, 10) || 0);
  const fai = (s: number) => { agisci({ a: "eroe", id: e.id, v: { oro: Math.max(0, e.oro + s * n) } }); setV(""); };
  return (
    <div className="riga stretta"><Icona n="moneta" /><strong className="cresce">{e.oro} monete</strong>
      <input aria-label="Monete da aggiungere o togliere" inputMode="numeric" value={v} onChange={(x) => setV(x.target.value.replace(/\D/g, ""))} placeholder="Quante" className="quanto" />
      <Tasto piccolo disabled={!n} onClick={() => fai(1)} title="Aggiungi le monete">+</Tasto><Tasto piccolo disabled={!n} onClick={() => fai(-1)} title="Togli le monete">−</Tasto>
    </div>
  );
}

export function Zaino({ p, e }: { p: Partita; e: Eroe }) {
  const [aggiungi, setAggiungi] = useState(false);
  const [passa, setPassa] = useState<Oggetto | null>(null);
  const altri = p.eroi.filter((x) => x.id !== e.id && x.stato !== "caduto" && x.stato !== "ritirato");
  return (
    <>
      <ul className="elenco">{e.zaino.map((o) => (
        <li key={o.id}>
          <div><strong>{o.nome}</strong><small>{[dati(o), o.nota].filter(Boolean).join(". ")}</small>{vietatoA(o, e) && <small>{e.nome} non può usarlo, ma può passarlo.</small>}</div>
          <div className="riga stretta">
            {(o.tipo === "arma" || o.tipo === "armatura") && !vietatoA(o, e) && <Tasto piccolo premuto={!!o.inUso} onClick={() => agisci({ a: "impugna", eroe: e.id, oggetto: o.id })}>{o.inUso ? "In uso" : "Usa"}</Tasto>}
            {o.tipo === "pozione" && p.impresa && <Bevi e={e} o={o} />}
            <Tasto piccolo icona="zaino" title={`Passa o lascia ${o.nome}`} onClick={() => setPassa(o)} />
          </div>
        </li>
      ))}</ul>
      {e.zaino.length === 0 && <p className="tenue">Zaino vuoto.</p>}
      <Tasto icona="piu" onClick={() => setAggiungi(true)}>Aggiungi un oggetto</Tasto>
      {aggiungi && <AggiungiOggetto eroe={e} onChiudi={() => setAggiungi(false)} />}
      {passa && <Foglio titolo={passa.nome} icona="zaino" onChiudi={() => setPassa(null)}>
        <p>Si passa a un eroe vicino.</p>
        <div className="azioni">{altri.map((x) => <Tasto key={x.id} onClick={() => { agisci({ a: "passa", da: e.id, a_: x.id, oggetto: passa.id }); setPassa(null); }}><span className="riga stretta"><Img da="ritratti" n={x.ritratto} s={24} />{x.nome}</span></Tasto>)}</div>
        <Tasto tono="rosso" onClick={() => { agisci({ a: "togli", eroe: e.id, oggetto: passa.id }); setPassa(null); }}>Lascialo per sempre</Tasto>
      </Foglio>}
    </>
  );
}

export function Bevi({ e, o }: { e: Eroe; o: Oggetto }) {
  const dado = o.effetti?.find((x) => x.dado);
  if (dado) return <Tiro testo="Bevi" icona="pozione" onFatto={({ somma }) => agisci({ a: "bevi", eroe: e.id, oggetto: o.id, valore: somma })} />;
  return <Tasto piccolo icona="pozione" onClick={() => agisci({ a: "bevi", eroe: e.id, oggetto: o.id })}>Bevi</Tasto>;
}

/** Scelta e lancio di un incantesimo, con i dadi di resistenza del mostro. */
export function Magie({ p, e, onChiudi, soloCure }: { p: Partita; e: Eroe; onChiudi: () => void; soloCure?: boolean }) {
  const [carta, setCarta] = useState<string | null>(null);
  const [b, setB] = useState<string | null>(null);
  const c = carteDi(e).find((x) => x.carta.id === carta)?.carta;
  const i = p.impresa!;
  const m = b ? i.mostri.find((x) => x.id === b) : undefined;
  const lancia = (bersaglio: string | null, dadi?: number[]) => { agisci({ a: "lancia", eroe: e.id, carta: carta!, bersaglio, ...(dadi ? { dadi } : {}) }); onChiudi(); };
  const nd = m && c ? (c.tipo === "sonno" ? m.mp : c.tipo === "danno" ? c.dadi ?? 0 : 0) : 0;
  return (
    <Foglio titolo={c ? c.nome : `Incantesimi di ${e.nome}`} icona={c?.scuola ?? "libro"} onChiudi={onChiudi}>
      {!c && <ul className="elenco">{carteDi(e).filter((x) => !soloCure || x.carta.tipo === "cura").map(({ carta: x, usata }) => (
        <li key={x.id}><div><strong className="riga stretta"><Icona n={x.scuola} />{x.nome}</strong><small>{x.nota}</small></div><Tasto piccolo tono={usata ? "" : "oro"} disabled={usata} onClick={() => setCarta(x.id)}>{usata ? "Usato" : "Lancia"}</Tasto></li>
      ))}</ul>}
      {c && !m && (
        <>
          <p>{c.nota}</p>
          <strong>{c.bersaglio === "mostro" ? "Su quale mostro?" : "Su quale eroe?"}</strong>
          <div className="azioni">
            {c.bersaglio === "eroe" ? p.eroi.filter((x) => x.stato === "attivo" || (x.stato === "morente" && c.tipo === "cura")).map((x) => <Tasto key={x.id} onClick={() => lancia(x.id)}><span className="riga stretta"><Img da="ritratti" n={x.ritratto} s={24} /><span>{x.nome}<small>Corpo {x.bp}/{x.bpMax}</small></span></span></Tasto>)
              : i.mostri.map((x) => <Tasto key={x.id} onClick={() => (c.tipo === "danno" || (c.tipo === "sonno" && x.mp > 0) ? setB(x.id) : c.tipo === "sonno" ? undefined : lancia(x.id))} disabled={c.tipo === "sonno" && x.mp === 0}><span className="riga stretta"><Img da="ritratti" n={ritrattoMostro(x)} s={24} /><span>{x.nome}<small>{c.tipo === "sonno" ? (x.mp ? `Mente ${x.mp}` : "Senza Mente: immune") : `Corpo ${x.bp}/${x.bpMax}`}</small></span></span></Tasto>)}
          </div>
          {c.bersaglio === "mostro" && i.mostri.length === 0 && <p className="tenue">Nessun mostro in campo.</p>}
          {(c.tipo === "nota" || c.tipo === "salta") && <Tasto onClick={() => lancia(null)}>Lancia senza bersaglio</Tasto>}
          <Tasto icona="annulla" onClick={() => setCarta(null)}>Un altro incantesimo</Tasto>
        </>
      )}
      {c && m && <><p>{m.nome} prova a resistere: {c.tipo === "sonno" ? "si salva con almeno un 6." : "ogni 5 o 6 toglie una ferita."}</p><Tiro n={nd} singoli largo testo={`${m.nome}: tira ${nd} ${nd === 1 ? "dado" : "dadi"}`} onFatto={({ v }) => lancia(m.id, v)} /></>}
    </Foglio>
  );
}

/** Abilità da usare nel turno: segna l'uso e applica l'effetto a chi scegliete. */
export function UsaAbilita({ p, e, onChiudi }: { p: Partita; e: Eroe; onChiudi: () => void }) {
  const [chi, setChi] = useState<string | null>(null);
  const pronte = e.abilita.map((a) => ({ a, d: trova(ABILITA, a.id) })).filter(({ d }) => d);
  const usa = (id: string, su: string) => {
    const d = trova(ABILITA, id)!;
    agisci({ a: "abilita-usa", eroe: e.id, id }, ...(d.effetti ?? []).map((x) => ({ a: "effetto" as const, eroi: [x.chi === "scegli" ? su : e.id], e: x, fonte: d.nome })));
    onChiudi();
  };
  return (
    <Foglio titolo={`Abilità di ${e.nome}`} icona="abilita" onChiudi={onChiudi}>
      <ul className="elenco">{pronte.map(({ a, d }) => (
        <li key={a.id}><div><strong>{a.nome}</strong><small>{a.nota}</small>{d!.effetti && <small>{d!.effetti.map(descrivi).join(". ")}</small>}</div>
          {d!.unaVolta ? <Tasto piccolo tono={a.usata ? "" : "oro"} disabled={a.usata} onClick={() => (d!.effetti?.some((x) => x.chi === "scegli") ? setChi(a.id) : usa(a.id, e.id))}>{a.usata ? "Usata" : "Usa"}</Tasto> : <small>Sempre attiva</small>}</li>
      ))}</ul>
      {chi && <><strong>Per chi?</strong><div className="azioni">{p.eroi.filter(vivo).map((x) => <Tasto key={x.id} onClick={() => usa(chi, x.id)}><span className="riga stretta"><Img da="ritratti" n={x.ritratto} s={24} />{x.nome}</span></Tasto>)}</div></>}
    </Foglio>
  );
}
