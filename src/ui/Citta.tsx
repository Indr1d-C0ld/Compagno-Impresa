import { useState } from "react";
import { ABILITA, ARMERIA, ARTEFATTI, CAMPAGNA, SCUOLE } from "../motore/dati.ts";
import { classe, costoAbilita, inGioco, ostacoli, vietatoA } from "../motore/calcoli.ts";
import type { Articolo, Eroe, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Campo, Foglio, Icona, Img, Pannello, Scelta, Segni, Tasto, Tiro, aChi, minuscolo } from "./pezzi.tsx";
import { dati } from "./Oggetti.tsx";
import { Monete, Zaino } from "./Eroi.tsx";

type Bottega = "armeria" | "zaino" | "abilita" | "emporio";
export function Citta({ p }: { p: Partita }) {
  const vivi = inGioco(p);
  const [id, setId] = useState(vivi[0]?.id ?? "");
  const [b, setB] = useState<Bottega>("armeria");
  const e = vivi.find((x) => x.id === id) ?? vivi[0];
  const c = p.campagna;
  const caduti = vivi.filter((x) => x.stato === "caduto");
  const settimi = vivi.filter((x) => x.fama >= 7 && x.stato === "attivo");
  const ultima = p.cronaca.at(-1);
  const finita = c && c.fatte >= c.totale;
  return (
    <main className="citta">
      <section className="carta pila">
        <div className="capo"><Img da="icone" n="citta" s={40} /><div><h1>In città</h1><p>{ultima ? `${ultima.titolo}: ${ultima.esito === "successo" ? "compiuta" : ultima.esito === "fallita" ? "fallita" : "abbandonata"} in ${ultima.round} round.` : ""} Punti e incantesimi sono tornati al massimo.</p></div></div>
        {c && <p>{finita ? `La campagna contro ${minuscolo(c.signore.nome)} è compiuta.` : `Campagna contro ${minuscolo(c.signore.nome)}: ${c.fatte} ${c.fatte === 1 ? "impresa compiuta" : "imprese compiute"} su ${c.totale}.`}{c.ritorni > 0 && ` È già tornato ${c.ritorni} ${c.ritorni === 1 ? "volta" : "volte"}: +${c.ritorni} Corpo.`}</p>}
        <div className="riga">
          {finita ? <>
            {c.caccia === "aperta" && <Tasto tono="oro" icona="mostro" onClick={() => agisci({ a: "prepara", tipo: "caccia" })}>Caccia {aChi(c.signore.nome)}</Tasto>}
            <Tasto tono={c.caccia === "aperta" ? "" : "oro"} icona="campagna" onClick={() => agisci({ a: "prepara", tipo: "campagna" })}>Nuova campagna</Tasto>
          </> : <Tasto tono="oro" icona="porta" onClick={() => agisci({ a: "prepara", tipo: c ? "prossima" : "singola" })}>Prossima impresa</Tasto>}
          {!c && <Tasto icona="campagna" onClick={() => agisci({ a: "prepara", tipo: "campagna" })}>Comincia una campagna</Tasto>}
        </div>
        {settimi.map((x) => <div key={x.id} className="avviso bene"><Icona n="fama" /><div className="pila stretta"><p>{x.nome} ha 7 Fama: si ritira con tutti gli onori, e artefatti e tesori vanno nelle sue sale.{c?.caccia === "aperta" ? " Può restare solo per la caccia al Signore di questa campagna." : ""}</p><Tasto onClick={() => agisci({ a: "ritira", eroe: x.id })}>{x.nome} si ritira</Tasto></div></div>)}
        {caduti.map((x) => <div key={x.id} className="avviso"><Icona n="caduto" /><div className="pila stretta"><p>{x.nome} è caduto. Oro ed equipaggiamento sono andati a chi li ha raccolti; le abilità sono perdute.</p><div className="riga"><Tasto onClick={() => agisci({ a: "rimpiazza", eroe: x.id, torna: false })}>Nuovo {classe(x).nome.toLowerCase()}</Tasto><Tasto onClick={() => agisci({ a: "rimpiazza", eroe: x.id, torna: true })}>Torna in vita</Tasto></div></div></div>)}
      </section>

      <div className="compagnia">{vivi.map((x) => (
        <button key={x.id} type="button" className={`eroe ${e?.id === x.id ? "tocca" : ""} ${x.stato === "caduto" ? "giu" : ""}`} onClick={() => setId(x.id)} aria-pressed={e?.id === x.id}>
          <Img da="ritratti" n={x.ritratto} s={40} /><span className="nome">{x.nome}</span><span className="riga stretta"><Icona n="moneta" />{x.oro}</span>
        </button>
      ))}</div>

      {e && e.stato === "attivo" && (
        <Pannello titolo={e.nome} icona="moneta" extra={<span className="tinta-oro">{e.oro} monete</span>}>
          <div className="pila">
            <Scelta nome="Bottega" muto v={b} voci={[{ v: "armeria", t: "Armeria" }, { v: "abilita", t: "Abilità" }, { v: "emporio", t: "Emporio" }, { v: "zaino", t: "Zaino" }]} onCambia={setB} />
            {b === "armeria" && <Armeria e={e} />}
            {b === "abilita" && <Maestri e={e} />}
            {b === "emporio" && <Emporio p={p} e={e} />}
            {b === "zaino" && <><p className="riga tenue"><Segni tipo="cuore" n={e.bp} max={e.bpMax} /><Segni tipo="goccia" n={e.mp} max={e.mpMax} /> Fama {e.fama}. {e.stat.imprese} imprese, {e.stat.uccisioni} mostri abbattuti.</p><Monete e={e} /><Zaino p={p} e={e} />{classe(e).scuole > 0 && <Cambia e={e} />}</>}
          </div>
        </Pannello>
      )}
    </main>
  );
}

const Cambia = ({ e }: { e: Eroe }) => <p className="tenue">Incantesimi: {e.scuole.map((s) => SCUOLE.find((x) => x.id === s)?.nome.toLowerCase()).join(", ")}. Si cambiano preparando la prossima impresa.</p>;

function Armeria({ e }: { e: Eroe }) {
  const daVendere = e.zaino.filter((o) => o.valore && !(o.artefatto || o.tipo === "artefatto"));
  return (
    <>
      <ul className="elenco">{ARMERIA.filter((o) => o.costo).map((o) => (
        <li key={o.id}><div><strong>{o.nome}</strong><small>{[dati(o), o.nota].filter(Boolean).join(". ")}</small>{vietatoA(o, e) && <small>{e.nome} non può usarlo.</small>}{o.confermare && <small>Prezzo da controllare sulla vostra carta.</small>}</div>
          <Tasto piccolo tono={e.oro >= o.costo! && !vietatoA(o, e) ? "oro" : ""} disabled={e.oro < o.costo!} onClick={() => agisci({ a: "compra", eroe: e.id, o, prezzo: o.costo! })}>{o.costo}</Tasto></li>
      ))}</ul>
      {daVendere.length > 0 && <><h3>Da vendere</h3><ul className="elenco">{daVendere.map((o) => <li key={o.id}><div><strong>{o.nome}</strong><small>{o.tipo === "tesoro" ? "Vale il prezzo pieno" : "Metà del prezzo"}</small></div><Tasto piccolo onClick={() => agisci({ a: "vendi", eroe: e.id, oggetto: o.id, prezzo: o.valore! })}>Vendi a {o.valore}</Tasto></li>)}</ul></>}
    </>
  );
}

const CAT = { avventura: "Avventura", battaglia: "Battaglia", sapienza: "Sapienza" };
function Maestri({ e }: { e: Eroe }) {
  const [cat, setCat] = useState<keyof typeof CAT>("avventura");
  const [mano, setMano] = useState<string | null>(null);
  const costo = costoAbilita(e);
  const gratis = e.tomi > 0;
  const frena = !gratis && e.imparato;
  return (
    <>
      <p>{gratis ? `${e.nome} ha ${e.tomi === 1 ? "un'abilità gratis" : `${e.tomi} abilità gratis`}.` : e.imparato ? `${e.nome} ha già imparato qualcosa in questa sosta: se ne riparla dopo la prossima impresa.` : costo == null ? `${e.nome} conosce già tre abilità.` : `La prossima abilità costa ${costo} monete. Una per sosta, tre in tutto, due per categoria.`}</p>
      {e.abilita.length > 0 && <ul className="elenco">{e.abilita.map((a) => <li key={a.id}><div><strong>{a.nome}</strong><small>{a.nota}</small></div><Tasto piccolo onClick={() => agisci({ a: "dimentica", eroe: e.id, id: a.id })}>Dimentica</Tasto></li>)}</ul>}
      <Scelta nome="Categoria" muto v={cat} voci={(Object.keys(CAT) as (keyof typeof CAT)[]).map((v) => ({ v, t: CAT[v] }))} onCambia={setCat} />
      <ul className="elenco">{ABILITA.filter((a) => a.cat === cat && !e.abilita.some((x) => x.id === a.id)).map((a) => {
        const no = ostacoli(e, a);
        const caro = !gratis && (costo == null || e.oro < costo);
        return <li key={a.id}><div><strong>{a.nome}</strong><small>{a.nota}</small>{no.length > 0 && <small>{no.join(". ")}.</small>}</div><Tasto piccolo tono={no.length || caro || frena ? "" : "oro"} disabled={no.length > 0 || caro || frena} onClick={() => agisci({ a: "impara", eroe: e.id, id: a.id, nome: a.nome, nota: a.nota, prezzo: gratis ? 0 : costo!, tomo: gratis })}>{gratis ? "Gratis" : costo ?? "Impara"}</Tasto></li>;
      })}</ul>
      <Tasto icona="piu" onClick={() => setMano("")}>Un'abilità che non è in elenco</Tasto>
      {mano != null && <AMano e={e} prezzo={gratis ? 0 : costo ?? 0} tomo={gratis} onChiudi={() => setMano(null)} />}
    </>
  );
}
function AMano({ e, prezzo, tomo, onChiudi }: { e: Eroe; prezzo: number; tomo: boolean; onChiudi: () => void }) {
  const [nome, setNome] = useState("");
  const [nota, setNota] = useState("");
  return <Foglio titolo="Abilità scritta a mano" icona="abilita" onChiudi={onChiudi}><Campo nome="Nome" v={nome} onCambia={setNome} /><Campo nome="Che cosa fa" righe={3} v={nota} onCambia={setNota} /><Tasto tono="oro" disabled={!nome.trim() || e.oro < prezzo} onClick={() => { agisci({ a: "impara", eroe: e.id, id: `mia-${nome.trim().toLowerCase()}`, nome: nome.trim(), nota, prezzo, tomo }); onChiudi(); }}>{prezzo ? `Impara per ${prezzo}` : "Impara"}</Tasto></Foglio>;
}

function Emporio({ p, e }: { p: Partita; e: Eroe }) {
  const { compra, vende } = CAMPAGNA.emporio;
  const [x, setX] = useState<Articolo>({ id: "carta", nome: "", tipo: "artefatto", nota: "", artefatto: true });
  const suoi = e.zaino.filter((o) => o.artefatto || o.tipo === "artefatto");
  return (
    <>
      <p>La strega dell'Emporio Arcano espone tanti artefatti quanti ne dice un dado: ognuno costa {compra} monete. Ricompra i vostri a {vende}.</p>
      {p.emporio == null ? <Tiro testo="Quanti artefatti ha oggi?" onFatto={({ somma }) => agisci({ a: "emporio", pezzi: somma })} /> : <p><strong>{p.emporio > 0 ? `In vetrina ${p.emporio === 1 ? "resta un artefatto" : `ci sono ${p.emporio} artefatti`}: pescateli dal mazzo.` : "Vetrina vuota fino alla prossima sosta."}</strong></p>}
      {p.emporio != null && p.emporio > 0 && (
        <div className="pila stretta">
          <Campo nome="Artefatto scelto" v={x.nome} onCambia={(nome) => { const a = ARTEFATTI.find((y) => y.nome.toLowerCase() === nome.trim().toLowerCase()); setX(a ? { ...a } : { ...x, nome }); }} segnaposto="Nome sulla carta" />
          <Campo nome="Che cosa fa" righe={2} v={x.nota ?? ""} onCambia={(nota) => setX({ ...x, nota })} />
          <Tasto tono="oro" icona="artefatto" disabled={!x.nome.trim() || e.oro < compra} onClick={() => { agisci({ a: "compra", eroe: e.id, o: { ...x, costo: undefined, artefatto: true }, prezzo: compra }, { a: "emporio", pezzi: p.emporio! - 1 }); setX({ id: "carta", nome: "", tipo: "artefatto", nota: "", artefatto: true }); }}>Compra per {compra}</Tasto>
          {e.oro < compra && <small className="tenue">A {e.nome} mancano {compra - e.oro} monete.</small>}
        </div>
      )}
      {suoi.length > 0 && <ul className="elenco">{suoi.map((o) => <li key={o.id}><div><strong>{o.nome}</strong><small>{o.nota}</small></div><Tasto piccolo onClick={() => agisci({ a: "vendi", eroe: e.id, oggetto: o.id, prezzo: vende })}>Vendi a {vende}</Tasto></li>)}</ul>}
      <p className="tenue">Attenzione: con due o più artefatti nel gruppo, la prima ferita di ogni impresa può richiamare il Cacciatore Astrale.</p>
    </>
  );
}
