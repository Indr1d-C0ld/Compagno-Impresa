import { useEffect, useRef, useState } from "react";
import { statoMappa } from "../motore/calcoli.ts";
import type { Missione, Partita } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Campo, Pannello, Scelta } from "./pezzi.tsx";
import { Compagnia } from "./Eroi.tsx";
import { Guida } from "./Guida.tsx";
import { ListaMostri } from "./Mostri.tsx";
import { Mappa } from "./Mappa.tsx";

export type Vista = "guida" | "mostri" | "mappa" | "diario";

export function Tavolo({ p, vista }: { p: Partita; vista: Vista }) {
  const i = p.impresa!;
  const m = statoMappa(i.stanze);
  // A ogni passo nuovo la guida torna in cima: sul telefono il prossimo gesto è sempre in vista.
  const chiave = [i.round, i.turno, i.fase, i.procedura?.tipo, !!i.duello, i.epilogo?.esito].join();
  const prima = useRef(chiave);
  useEffect(() => { if (prima.current !== chiave) { prima.current = chiave; window.scrollTo({ top: 0 }); } }, [chiave]);
  // Nel turno dei mostri la guida li elenca già: accanto serve prima la mappa.
  const mostri = <div className={vista === "mostri" ? "" : "solo-largo"}><ListaMostri p={p} /></div>;
  return (
    <main className="colonne">
      <aside className={`lato ${vista === "guida" ? "aperto" : ""}`} aria-label="Compagnia"><Compagnia p={p} /><div className="solo-largo"><Obiettivo p={p} /></div></aside>
      <div className={`lato guida-colonna ${vista === "guida" ? "aperto" : ""}`}><Guida key={chiave} p={p} /></div>
      <aside className={`lato ${vista !== "guida" ? "aperto" : ""}`} aria-label="Dungeon">
        {i.fase !== "mostri" && mostri}
        {p.opzioni.mappa && i.modo !== "libretto" && <div className={vista === "mappa" ? "" : "solo-largo"}>
          <Pannello titolo="Tabellone" icona="mappa"><Mappa p={p} /><p className="tenue sotto">{m.coperte.length ? `${m.coperte.length} stanze coperte, ${m.carte} carte. ` : m.esplorate.length ? "Tutto esplorato. " : "Nessuna carta segnata sulla mappa. "}Indizi {i.indizi} di 4.</p></Pannello></div>}
        {i.fase === "mostri" && mostri}
        <div className={vista === "diario" ? "pila" : "solo-largo"}><div className="solo-stretto"><Obiettivo p={p} /></div><Diario p={p} /></div>
      </aside>
    </main>
  );
}

function Obiettivo({ p }: { p: Partita }) {
  const m = p.impresa!.missione;
  const [apri, setApri] = useState(false);
  const cambia = (v: Partial<Missione>) => agisci({ a: "missione", v });
  return (
    <Pannello titolo={m.titolo} icona="indizio">
      <div className="pila stretta">
        {m.obiettivo && <p>{m.obiettivo}</p>}
        {m.secondaria && <p className="tenue">Secondaria: {m.secondaria}. {m.notaSecondaria}</p>}
        {m.secondaria && <Scelta nome="La diceria era" v={m.statoSecondaria} voci={[{ v: "aperta", t: "Chissà" }, { v: "vera", t: "Vera" }, { v: "falsa", t: "Falsa" }, { v: "compiuta", t: "Fatta" }]} onCambia={(statoSecondaria) => cambia({ statoSecondaria })} />}
        {apri ? <><Campo nome="Titolo" v={m.titolo} onCambia={(titolo) => cambia({ titolo })} /><Campo nome="Obiettivo" righe={2} v={m.obiettivo} onCambia={(obiettivo) => cambia({ obiettivo })} /><Campo nome="Secondaria" v={m.secondaria} onCambia={(secondaria) => cambia({ secondaria })} /></> : <button type="button" className="filo" style={{ alignSelf: "flex-start" }} onClick={() => setApri(true)}>Modifica</button>}
      </div>
    </Pannello>
  );
}

function Diario({ p }: { p: Partita }) {
  const [tutto, setTutto] = useState(false);
  const r = p.impresa!.registro.toReversed();
  return (
    <Pannello titolo="Diario" icona="diario">
      <ol className="diario">{(tutto ? r : r.slice(0, 24)).map((v) => <li key={v.n} className={v.tono === "passo" ? "passo-turno" : v.tono ?? ""}>{v.testo}</li>)}</ol>
      {!tutto && r.length > 24 && <button type="button" className="filo" onClick={() => setTutto(true)}>Mostra tutto</button>}
    </Pannello>
  );
}
