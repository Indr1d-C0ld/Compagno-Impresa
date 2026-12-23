import { useState } from "react";
import type { Partita } from "../motore/tipi.ts";
import { agisci, chiudi, esporta, esportaDiario } from "../deposito/negozio.ts";
import { Campo, Foglio, Passo, Scelta, Spunta, Tasto } from "./pezzi.tsx";
import { useTaglia } from "./griglia.ts";

export function Opzioni({ p, onChiudi }: { p: Partita; onChiudi: () => void }) {
  const o = p.opzioni;
  const i = p.impresa;
  const imposta = (v: Partial<Partita["opzioni"]>) => agisci({ a: "opzioni", v });
  const [taglia, setTaglia] = useTaglia();
  const somma = o.dado.teschi + o.dado.bianchi + o.dado.neri;
  return (
    <Foglio titolo="Opzioni" icona="opzioni" onChiudi={onChiudi}>
      <Campo nome="Nome della partita" v={p.nome} onCambia={(nome) => agisci({ a: "rinomina", nome: nome.trim() || p.nome })} />
      <div>
        <Spunta v={o.dadiFisici} onCambia={(dadiFisici) => imposta({ dadiFisici })} nota="Li tirate voi e toccate il risultato">Usiamo i dadi veri</Spunta>
        <Spunta v={o.passoSicuro} onCambia={(passoSicuro) => imposta({ passoSicuro })} nota="Senza Zargon ogni dado vale 4">Niente dadi movimento senza mostri</Spunta>
        <Spunta v={o.mappa} onCambia={(mappa) => imposta({ mappa })}>Teniamo la mappa nell'app</Spunta>
        <Spunta v={o.astrale} onCambia={(astrale) => imposta({ astrale })} nota="Regola del mazzo Artefatti">Cacciatore Astrale</Spunta>
      </div>
      <Scelta nome="Pixel dello schermo" v={taglia} voci={[{ v: "fini", t: "Fini" }, { v: "medi", t: "Medi" }, { v: "grossi", t: "Grossi" }]} onCambia={setTaglia} />
      <details><summary className="filo">Il nostro dado da combattimento è diverso</summary>
        <div className="pila stretta">
          <Passo nome="Teschi" v={o.dado.teschi} max={6} onCambia={(teschi) => imposta({ dado: { ...o.dado, teschi } })} />
          <Passo nome="Scudi bianchi" v={o.dado.bianchi} max={6} onCambia={(bianchi) => imposta({ dado: { ...o.dado, bianchi } })} />
          <Passo nome="Scudi neri" v={o.dado.neri} max={6} onCambia={(neri) => imposta({ dado: { ...o.dado, neri } })} />
          {somma !== 6 && <p className="striscia">Le facce sono {somma}: devono essere 6.</p>}
        </div>
      </details>
      {i && !i.epilogo && <Fine onFatto={onChiudi} />}
      <div className="azioni">
        <Tasto icona="diario" onClick={() => esportaDiario(p)}>Salva il diario</Tasto>
        <Tasto icona="mappa" onClick={() => void esporta()}>Esporta la partita<small>Per un altro dispositivo</small></Tasto>
        <Tasto icona="porta" onClick={chiudi}>Alla soglia<small>La partita resta salvata</small></Tasto>
      </div>
    </Foglio>
  );
}

/** Chiudere l'impresa: si apre una scelta, perché da qui si passa a ricompense e città. */
export function Fine({ onFatto, filo }: { onFatto?: () => void; filo?: boolean }) {
  const [apri, setApri] = useState(false);
  const chiudiCon = (esito: "successo" | "fallita" | "ritirata") => { agisci({ a: "concludi", esito }); setApri(false); onFatto?.(); };
  return (
    <>
      {filo ? <button type="button" className="filo" onClick={() => setApri(true)}>Impresa finita?</button> : <Tasto icona="corona" onClick={() => setApri(true)}>Finisci l'impresa</Tasto>}
      {apri && <Foglio titolo="Com'è finita?" icona="corona" onChiudi={() => setApri(false)}>
        <Tasto tono="oro" icona="corona" onClick={() => chiudiCon("successo")}>Compiuta<small>Obiettivo raggiunto, si torna in città</small></Tasto>
        <Tasto icona="caduto" onClick={() => chiudiCon("fallita")}>Fallita<small>Non si può ritentare la stessa carta</small></Tasto>
        <Tasto icona="passi" onClick={() => chiudiCon("ritirata")}>Abbandonata<small>Uscite vivi, senza ricompensa</small></Tasto>
      </Foglio>}
    </>
  );
}
