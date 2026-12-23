import { useState } from "react";
import { ASSAGGI, CARTE_MAGIA, CLASSI, CONDIZIONI, MOBILIO, MOSTRI, nomeStanza, trova } from "../motore/dati.ts";
import { classe, contoDifesa, disinnesca, eroeDiTurno, leggiDado } from "../motore/calcoli.ts";
import type { Effetto, Eroe, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { casuale, Icona, Img, Tasto, Tiro } from "./pezzi.tsx";
import { PescaMostro } from "./Mostri.tsx";
import { AggiungiOggetto } from "./Oggetti.tsx";

const segno = (n: number) => (n > 0 ? `+${n}` : `−${Math.abs(n)}`);
const DURATA = { impresa: "per tutta l'impresa", attacco: "al prossimo attacco", difesa: "alla prossima difesa", ferita: "fino alla prossima ferita" };
export function descrivi(e: Effetto): string {
  const v = e.dado ? `${e.dado.replace("1d6", "un dado").replace("2d6", "due dadi").replace("3d6", "tre dadi")}${e.per && e.per > 1 ? ` × ${e.per}` : ""}` : "";
  switch (e.t) {
    case "bp": return e.v == null ? `Recupera ${v} di Corpo` : `${segno(e.v)} Corpo`;
    case "mp": return e.v == null ? `Recupera ${v} di Mente` : `${segno(e.v)} Mente`;
    case "tutto": return "Recupera tutto il Corpo e tutta la Mente";
    case "oro": return e.v ? `${segno(e.v)} monete` : `Monete: ${v}`;
    case "meta-oro": return "Perde metà delle monete";
    case "fata": return "Paga 100 monete e torna in piena forma";
    case "valore": return `${e.nome}: vale ${e.v ?? v} monete in città`;
    case "oggetto": return "Mette l'oggetto nello zaino";
    case "mod": return `${segno(e.v ?? 0)} dado ${e.cosa === "ad" ? "attacco" : e.cosa === "dd" ? "difesa" : "movimento"} ${DURATA[e.durata ?? "impresa"]}`;
    case "max": return `${segno(e.v ?? 1)} al massimo di ${e.cosa === "bp" ? "Corpo" : "Mente"}, per sempre`;
    case "magia": return `Recupera ${e.dado ? `${v} di incantesimi` : e.v === 1 ? "un incantesimo" : `${e.v} incantesimi`}${e.scuola ? ` di ${e.scuola}` : ""}`;
    case "cond": return CONDIZIONI[e.id ?? ""]?.nome ?? "Condizione";
    case "tomo": return "Un tomo: in città un'abilità gratis";
    case "patto": return `Cede 1 Mente massima per ${{ corpo: "+1 Corpo massimo e guarigione", oro: "1000 monete", abilita: "un'abilità", artefatto: "un artefatto" }[e.dono ?? ""] ?? "un dono"}`;
    case "doppio": return "Due attacchi in questo turno";
    case "mostro": return `${e.n && e.n > 1 ? `${e.n} × ` : ""}${e.nome ?? trova(MOSTRI, e.id)?.nome} in campo${e.taglia ? `, taglia ${e.taglia}` : ""}`;
    case "soglia": return `Eventi con ${e.v === 6 ? "6" : `${e.v} o più`}${(e.carte ?? 1) > 1 ? `, ${e.carte} carte per volta` : ""}`;
    case "carneficina": return "+1 dado attacco a tutti fino a fine impresa";
    case "fine": return "Il turno finisce qui";
    case "pesca": return e.n === 1 ? "Pescate un'altra carta" : `Pescate altre ${e.n} carte`;
    case "mobile": return `Compare: ${trova(MOBILIO, e.id)?.nome.toLowerCase()}`;
    case "ancora": return "Al prossimo turno si può cercare di nuovo.";
    case "errante": return e.n === 1 ? "Mostro errante" : `${e.n} mostri erranti`;
    case "rivela": return "Guardate le carte di una stanza vicina, poi rimettetele coperte.";
    case "porta": return "Mettete una porta nuova";
    case "carta": return `Pescate ${e.n === 1 ? "una carta" : `${e.n} carte`} ${e.mazzo === "artefatti" ? "artefatto (senza quel mazzo, due equipaggiamenti)" : "equipaggiamento"}`;
    case "schiera": return "Tanti mostri quanti sono gli eroi";
    case "attacco": return `${e.nome} attacca con ${e.dadi} dadi${e.difesa ? "" : ", senza difesa"}`;
    case "prova": return `${e.nome}: serve ${e.min} o più`;
    case "bivio": return `Un dado: con ${e.min} o più va bene`;
    case "tabella": return `Si tira sulla tabella: ${trova(MOBILIO, e.id)?.nome.toLowerCase()}`;
    case "assaggio": return ASSAGGI[e.id ?? ""]?.nome ?? "Assaggiare";
    case "scudo": return `Tira la difesa: ${e.serve === 1 ? "serve uno scudo bianco" : `servono ${e.serve} scudi bianchi`}`;
    case "mente": return "Un dado per ogni Punto Mente: serve almeno un 6";
    default: return "";
  }
}

const DI_GRUPPO = new Set(["mostro", "soglia", "carneficina", "fine", "pesca", "mobile"]);
const conBonus = (e: Eroe, b: Effetto["bonus"]) => (typeof b === "number" ? b : b ? Math.max(b[e.classe] ?? 0, disinnesca(e) === "attrezzi" ? b.attrezzi ?? 0 : 0) : 0);

/** Risolve uno per uno gli effetti di una carta o di un mobile. */
export function Voci({ p, voci, chiuse, fonte, chi, scelta }: { p: Partita; voci: Effetto[]; chiuse: number[]; fonte: string; chi?: Eroe; scelta?: boolean }) {
  const fatta = scelta && chiuse.length > 0;
  return (
    <ul className="pila stretta">
      {voci.map((e, n) => {
        const chiusa = chiuse.includes(n) || fatta;
        return (
          <li key={n} className="pila stretta">
            {e.testo && <p>{e.testo}</p>}
            {e.t !== "nota" && (chiusa ? (fatta && !chiuse.includes(n) ? null : <p className="riga tenue"><Icona n="fiducia" /> {descrivi(e)}</p>) : <Voce p={p} e={e} n={n} fonte={fonte} chi={chi} />)}
          </li>
        );
      })}
    </ul>
  );
}
export const restano = (voci: Effetto[], chiuse: number[]) => voci.filter((e, n) => !chiuse.includes(n) && e.t !== "ancora" && e.t !== "nota").length;

function Voce({ p, e, n, fonte, chi }: { p: Partita; e: Effetto; n: number; fonte: string; chi?: Eroe }) {
  const i = p.impresa!;
  const vivi = p.eroi.filter((x) => x.stato === "attivo");
  const base = e.su ? vivi.filter((x) => e.su!.includes(x.id)) : e.chi === "tutti" || e.chi === "stanza" ? vivi : e.chi === "scegli" || e.chi === "caso" || e.chi === "stesso" ? [] : chi && chi.stato === "attivo" ? [chi] : [];
  const [presi, setPresi] = useState<string[]>(base.map((x) => x.id));
  const [apri, setApri] = useState<"mostro" | "oggetto" | null>(null);
  const chiudi = () => agisci({ a: "fonte-chiudi", n });
  if (e.t === "ancora") return <p className="avviso bene">{descrivi(e)}</p>;
  if (e.soloSenzaZargon && i.modo === "zargon") return <p className="tenue">Con Zargon al tavolo questa parte non vale.</p>;
  const scelti = vivi.filter((x) => presi.includes(x.id));
  const uno = scelti[0];
  const molti = e.chi === "stanza" || e.chi === "tutti";
  const applica = (valore?: number) => agisci({ a: "effetto", eroi: presi, e, valore, fonte, chiudi: n });

  if (DI_GRUPPO.has(e.t)) return <Tasto icona={e.t === "mostro" ? "mostro" : e.t === "mobile" ? "tesoro" : "evento"} onClick={() => agisci({ a: "effetto", eroi: [], e, fonte, chiudi: n })} largo>{descrivi(e)}</Tasto>;
  if (e.t === "rivela") return <div className="riga"><p style={{ flex: "1 1 10rem" }}>{descrivi(e)}</p><Tasto icona="fiducia" onClick={chiudi}>Fatto</Tasto></div>;
  if (e.t === "porta") {
    const m = Object.entries(i.stanze).filter(([, s]) => s.stato === "coperta" && !s.porta).map(([k]) => k);
    return (
      <div className="pila stretta"><strong>{descrivi(e)}. Dove porta?</strong>
        <div className="riga">{m.map((k) => <Tasto key={k} piccolo onClick={() => agisci({ a: "stanza", id: k, v: { porta: true } }, { a: "fonte-chiudi", n })}>{nomeStanza(k).replace("la stanza ", "")}</Tasto>)}<Tasto piccolo onClick={chiudi}>{m.length ? "Altrove" : "Fatto"}</Tasto></div>
      </div>
    );
  }
  if (e.t === "errante" || e.t === "schiera") {
    const q = e.t === "schiera" ? vivi.length : e.n ?? 1;
    return (
      <div className="pila stretta"><strong>{descrivi(e)}</strong>
        {e.t === "errante" && <small>Pescate dagli scarti finché esce un mostro. Se non ce ne sono, nessuno arriva.</small>}
        <div className="riga"><Tasto icona="mostro" onClick={() => setApri("mostro")}>{q > 1 ? `Scegli ${q} mostri` : "Scegli il mostro"}</Tasto><Tasto onClick={chiudi}>Nessuno</Tasto></div>
        {apri && <PescaMostro p={p} fisso={q} subito onFatto={chiudi} onChiudi={() => setApri(null)} titolo="Mostro errante" />}
      </div>
    );
  }

  const Bersagli = (
    <div className="riga stretta" role="group" aria-label="A chi">
      {vivi.map((x) => (
        <button key={x.id} type="button" className="tasto piccolo" aria-pressed={presi.includes(x.id)} onClick={() => setPresi(molti ? (presi.includes(x.id) ? presi.filter((y) => y !== x.id) : [...presi, x.id]) : [x.id])}><Img da="ritratti" n={x.ritratto} s={24} /><span>{x.nome}</span></button>
      ))}
      {e.chi === "caso" && <Tasto piccolo icona="dado" onClick={() => setPresi([vivi[Math.floor(casuale() * vivi.length)]!.id])}>A caso</Tasto>}
    </div>
  );
  const testa = <><strong>{descrivi(e)}{!molti && uno ? `: ${uno.nome}` : ""}</strong>{e.domanda && <small>{e.domanda}</small>}{(molti || !e.su) && Bersagli}</>;
  const manca = scelti.length === 0;

  if (e.t === "carta")
    return <div className="pila stretta">{testa}<div className="riga"><Tasto icona="zaino" disabled={manca} onClick={() => setApri("oggetto")}>Scrivi la carta</Tasto><Tasto icona="fiducia" onClick={chiudi}>Fatto</Tasto></div>{apri && uno && <AggiungiOggetto eroe={uno} primo={e.mazzo === "artefatti" ? "artefatti" : "armeria"} onChiudi={() => setApri(null)} />}</div>;
  if (e.t === "attacco")
    return (
      <div className="pila stretta"><strong>{descrivi(e)}</strong>
        <div className="riga stretta">{(e.chi === "stanza" || e.chi === "caso" || e.chi === "scegli" ? vivi : base).map((x) => <Tasto key={x.id} piccolo icona="attacco" onClick={() => agisci({ a: "duello", v: { att: { tipo: "altro", id: "", nome: e.nome, dadi: e.dadi }, dif: { tipo: "eroe", id: x.id }, difesa: !!e.difesa, scelteA: {}, scelteD: {}, manA: 0, manD: 0, tiroA: null, tiroD: null, consuma: false } })}>{x.nome}</Tasto>)}</div>
        <Tasto icona="fiducia" onClick={chiudi}>Attacchi finiti</Tasto>
      </div>
    );
  if (e.t === "prova" && uno) {
    const b = conBonus(uno, e.bonus);
    return <div className="pila stretta">{testa}<Tiro testo={`Prova${b ? ` (+${b})` : ""}`} onFatto={({ somma }) => {
      const ok = somma + b >= (e.min ?? 5);
      const testo = `${e.nome}: ${somma}${b ? ` + ${b}` : ""}, ${ok ? "riuscito." : "fallito."}`;
      agisci({ a: "voci", chiudi: n, aggiungi: [{ ...((ok ? e.ok : e.ko) ?? { t: "nota" }), testo, su: [uno.id] }] });
    }} /></div>;
  }
  if (e.t === "bivio")
    return <div className="pila stretta">{testa}{manca ? <Tasto onClick={chiudi}>Nessuno</Tasto> : <Tiro testo="Tira il dado" onFatto={({ somma }) => {
      const r = somma >= (e.min ?? 4) ? e.sopra : somma === e.mezzo ? undefined : e.sotto;
      agisci({ a: "voci", chiudi: n, aggiungi: [{ ...(r ?? { t: "nota" }), testo: `Tiro ${somma}${r ? "." : ": nessun effetto."}`, su: [uno!.id] }] });
    }} />}</div>;
  if (e.t === "tabella") {
    const m = trova(MOBILIO, e.id)!;
    const b = typeof e.bonus === "number" ? e.bonus : 0;
    return <div className="pila stretta"><strong>{descrivi(e)}</strong><Tiro n={2} testo={`Tira due dadi${b ? ` (+${b})` : ""}`} onFatto={({ somma }) => {
      const t = Math.min(12, somma + b);
      const r = m.esiti?.find((x) => t >= x.da && t <= x.a);
      agisci({ a: "voci", chiudi: n, aggiungi: esito(`${m.nome}, ${t}: ${r?.testo ?? "niente."}`, r?.effetti, chi ? [chi.id] : undefined) });
    }} /></div>;
  }
  if (e.t === "assaggio") return <Assaggia p={p} id={e.id ?? ""} n={n} chi={uno} />;
  if (e.t === "scudo" || e.t === "mente") {
    if (scelti.length > 1) return <div className="pila stretta">{testa}<Tasto icona="dado" onClick={() => agisci({ a: "voci", chiudi: n, aggiungi: scelti.map((x) => ({ ...e, chi: undefined, su: [x.id] })) })}>Tirate uno per volta</Tasto></div>;
    if (!uno) return <div className="pila stretta">{testa}</div>;
    const q = e.t === "scudo" ? contoDifesa(uno).totale : uno.mp;
    return <div className="pila stretta">{testa}<Tiro n={q} singoli tipo={e.t === "scudo" ? "combattimento" : "d6"} testo={`${uno.nome}: ${q} ${q === 1 ? "dado" : "dadi"}`} onFatto={({ v, f }) => {
      const ok = e.t === "scudo" ? f.filter((x) => x === "bianco").length >= (e.serve ?? 1) : v.includes(6);
      agisci({ a: "voci", chiudi: n, aggiungi: [{ ...(ok ? { t: "nota" } : e.ko ?? { t: "nota" }), testo: `${uno.nome} ${ok ? "si salva." : "non si salva."}`, su: [uno.id] }] });
    }} /></div>;
  }

  // Tutto il resto cambia punti, monete, zaino o condizioni degli eroi scelti.
  const [nd] = leggiDado(e.dado ?? "0d6");
  const scudi = e.evita ? vivi.flatMap((x) => x.magie.filter((m) => !m.usata && (e.evita === "qualsiasi" || trova(CARTE_MAGIA, m.id)?.scuola === e.evita)).map((m) => ({ x, m }))) : [];
  return (
    <div className="pila stretta">{testa}
      <div className="riga">
        {e.dado ? <Tiro n={nd} testo={`Tira ${nd === 1 ? "un dado" : `${nd} dadi`}`} onFatto={({ somma }) => (e.ripetibile ? agisci({ a: "effetto", eroi: presi, e, valore: somma, fonte }) : applica(somma))} /> : <Tasto tono="oro" icona="fiducia" disabled={manca} onClick={() => applica()}>Applica</Tasto>}
        <Tasto onClick={chiudi}>{e.ripetibile ? "Finito" : "Non vale"}</Tasto>
      </div>
      {scudi.length > 0 && <div className="riga stretta"><small>Oppure sacrificate:</small>{scudi.map(({ x, m }) => <Tasto key={x.id + m.id} piccolo onClick={() => agisci({ a: "scarta-magia", eroe: x.id, carta: m.id, fonte }, { a: "fonte-chiudi", n })}>{trova(CARTE_MAGIA, m.id)?.nome}<small>{x.nome}</small></Tasto>)}</div>}
    </div>
  );
}

const esito = (testo: string, eff: Effetto[] | undefined, su?: string[]): Effetto[] => (eff?.length ? eff.map((x, k) => ({ ...x, ...(k === 0 ? { testo } : {}), ...(su && !x.chi ? { su } : {}) })) : [{ t: "nota", testo }]);

/** Mangiare, bere, assaggiare: sceglie chi, tira, e le conseguenze finiscono fra le voci. */
export function Assaggia({ p, id, n, chi }: { p: Partita; id: string; n?: number; chi?: Eroe }) {
  const a = ASSAGGI[id];
  const vivi = p.eroi.filter((x) => x.stato === "attivo");
  const [c, setC] = useState(chi?.id ?? eroeDiTurno(p)?.id ?? vivi[0]?.id);
  const e = vivi.find((x) => x.id === c);
  if (!a) return null;
  const b = e ? a.bonus?.[classe(e).id] ?? 0 : 0;
  const [nd] = leggiDado(a.dado);
  return (
    <div className="pila stretta"><strong>{a.nome}: chi osa?</strong>
      <div className="riga stretta">{vivi.map((x) => <button key={x.id} type="button" className="tasto piccolo" aria-pressed={c === x.id} onClick={() => setC(x.id)}><Img da="ritratti" n={x.ritratto} s={24} /><span>{x.nome}</span></button>)}</div>
      {a.bonus && <small>+1 a {Object.keys(a.bonus).map((k) => trova(CLASSI, k)?.nome.toLowerCase()).join(" e ")}. Ognuno può servirsi quante volte vuole.</small>}
      <div className="riga">
        {e && <Tiro n={nd} testo={`${nd === 1 ? "Tira un dado" : `Tira ${nd} dadi`}${b ? ` (+${b})` : ""}`} onFatto={({ somma }) => {
          const t = somma + b;
          const r = a.esiti.find((x) => t >= x.da && t <= x.a);
          agisci({ a: "voci", ...(n != null && !a.ripetibile ? { chiudi: n } : {}), aggiungi: esito(`${e.nome}, ${t}: ${r?.testo ?? "niente."}`, r?.effetti, [e.id]) });
        }} />}
        {n != null && <Tasto onClick={() => agisci({ a: "fonte-chiudi", n })}>{a.ripetibile ? "Basta così" : "Nessuno"}</Tasto>}
      </div>
    </div>
  );
}
