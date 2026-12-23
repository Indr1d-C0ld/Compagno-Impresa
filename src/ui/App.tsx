import { useEffect, useState } from "react";
import { annulla, cosaAnnullo, esporta, puoAnnullare, puoRipetere, ripeti, useStato } from "../deposito/negozio.ts";
import { Icona, Regolazioni, Tasto, useSchermoAcceso } from "./pezzi.tsx";
import { Soglia } from "./Soglia.tsx";
import { Preparazione } from "./Preparazione.tsx";
import { Tavolo, type Vista } from "./Tavolo.tsx";
import { Citta } from "./Citta.tsx";
import { Regole } from "./Regole.tsx";
import { Opzioni } from "./Opzioni.tsx";
import { Rete } from "./Rete.tsx";
import { useGriglia } from "./griglia.ts";
import { useVersioneNuova } from "./versione.ts";

export function App() {
  const s = useStato();
  const { p } = s;
  const [vista, setVista] = useState<Vista>("guida");
  const [foglio, setFoglio] = useState<"regole" | "opzioni" | null>(null);
  const nuova = useVersioneNuova();
  useSchermoAcceso(p?.luogo === "dungeon");
  useGriglia(p ? "tavolo" : "soglia");
  const i = p?.impresa;
  const procedura = `${i?.fase}${i?.turno}${i?.procedura?.tipo}${!!i?.duello}`;
  useEffect(() => setVista("guida"), [procedura, p?.luogo]);
  useEffect(() => setFoglio(null), [p?.id]);

  const regole = foglio === "regole" && <Regole onChiudi={() => setFoglio(null)} />;
  const strisce = (
    <>
      {s.guasto && <div className="striscia" role="alert"><span>Il salvataggio non riesce ({s.guasto}). Esportate la partita prima di chiudere.</span>{p && <Tasto piccolo onClick={() => void esporta()}>Esporta</Tasto>}</div>}
      {nuova && <div className="striscia nuova"><span>C'è una versione nuova dell'app.</span><Tasto piccolo onClick={() => nuova.postMessage("aggiorna")}>Aggiorna</Tasto></div>}
    </>
  );
  if (!s.pronto) return null;
  if (!p) return <>{strisce}<Soglia s={s} onRegole={() => setFoglio("regole")} />{regole}</>;
  const linguette: { v: Vista; t: string; i: string; n?: number }[] = [
    { v: "guida", t: "Guida", i: "azione" }, { v: "mostri", t: "Mostri", i: "mostro", n: i?.mostri.length }, ...(p.opzioni.mappa && i?.modo !== "libretto" ? [{ v: "mappa" as const, t: "Mappa", i: "mappa" }] : []), { v: "diario", t: "Diario", i: "diario" },
  ];
  return (
    <Regolazioni.Provider value={p.opzioni}>
      <div className="tavolo">
        {strisce}
        <header className="testata">
          <div className="dove"><h1>{p.luogo === "dungeon" ? i?.missione.titolo : p.nome}</h1><small>{p.luogo === "dungeon" ? `Round ${i?.round}${p.campagna && !i?.caccia ? `, impresa ${Math.min(p.campagna.totale, p.campagna.fatte + (i?.epilogo ? 0 : 1))} di ${p.campagna.totale}` : ""}. ${i?.registro.at(-1)?.testo ?? ""}` : p.luogo === "citta" ? "In città" : "Preparazione"}</small></div>
          <Tasto icona="libro" tono="piatto" title="Regole e carte" onClick={() => setFoglio("regole")} />
          <Tasto icona="opzioni" tono="piatto" title="Opzioni" onClick={() => setFoglio("opzioni")} />
        </header>
        <div style={{ flex: 1 }}><Rete passo={p}>
          {p.luogo === "preparazione" && p.bozza && <Preparazione p={p} />}
          {p.luogo === "dungeon" && i && <Tavolo p={p} vista={vista} />}
          {p.luogo === "citta" && <Citta p={p} />}
        </Rete></div>
        <nav className="strumenti" aria-label="Strumenti">
          {p.luogo === "dungeon" && linguette.map((l) => <button key={l.v} type="button" className="linguetta" aria-current={vista === l.v} onClick={() => { setVista(l.v); window.scrollTo({ top: 0 }); }}><Icona n={l.i} />{!!l.n && <span className="conto">{l.n}</span>}<span>{l.t}</span></button>)}
          <button type="button" className="linguetta sempre" disabled={!puoAnnullare(s)} onClick={annulla} title={puoAnnullare(s) ? `Annulla: ${cosaAnnullo(s)}` : "Niente da annullare"}><Icona n="annulla" /><span>Annulla</span>{puoAnnullare(s) && <small className="solo-largo">{cosaAnnullo(s)}</small>}</button>
          {puoRipetere(s) && <button type="button" className="linguetta sempre" onClick={ripeti}><span style={{ transform: "scaleX(-1)" }}><Icona n="annulla" /></span><span>Ripeti</span></button>}
        </nav>
        {foglio === "opzioni" && <Opzioni p={p} onChiudi={() => setFoglio(null)} />}
        {regole}
      </div>
    </Regolazioni.Provider>
  );
}
