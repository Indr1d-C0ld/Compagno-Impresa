import { useState } from "react";
import { ARMERIA, ARTEFATTI, POZIONI } from "../motore/dati.ts";
import { vietatoA } from "../motore/calcoli.ts";
import type { Articolo, Eroe, TipoOggetto } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Campo, Foglio, Passo, Scelta, Spunta, Tasto } from "./pezzi.tsx";

/** Che cosa fa un oggetto, senza ripetere ciò che la sua nota dice già. */
export function dati(o: Partial<Articolo>): string {
  const v: string[] = [];
  if (o.dadi) v.push(`${o.dadi} ${o.dadi === 1 ? "dado" : "dadi"} d'attacco`);
  if (o.dd && !/dad[oi] difesa/.test(o.nota ?? "")) v.push(`+${o.dd} difesa`);
  if (o.valore && o.tipo === "tesoro") v.push(`vale ${o.valore}`);
  if (!o.nota) {
    if (o.diagonale) v.push("diagonale");
    if (o.distanza) v.push("a distanza");
    if (o.lancio) v.push("si lancia");
    if (o.dueMani) v.push("due mani");
    if (o.movMax != null) v.push(`movimento ${o.movMax} dado`);
  }
  return v.join(", ");
}

const SCAFFALI = [
  { v: "armeria", t: "Armeria" }, { v: "pozioni", t: "Pozioni" }, { v: "artefatti", t: "Artefatti" }, { v: "mano", t: "A mano" },
] as const;
type Scaffale = (typeof SCAFFALI)[number]["v"];

/** Aggiunge un oggetto trovato: dal catalogo o scritto dalla carta che avete in mano. */
export function AggiungiOggetto({ eroe, onChiudi, primo = "armeria", titolo }: { eroe: Eroe; onChiudi: () => void; primo?: Scaffale; titolo?: string }) {
  const [s, setS] = useState<Scaffale>(primo);
  const [x, setX] = useState<Articolo>({ id: "carta", nome: "", tipo: primo === "artefatti" ? "artefatto" : "altro", nota: "" });
  const lista = s === "armeria" ? ARMERIA : s === "pozioni" ? POZIONI : ARTEFATTI;
  const prendi = (o: Articolo) => { agisci({ a: "prendi", eroe: eroe.id, o }); onChiudi(); };
  return (
    <Foglio titolo={titolo ?? `Oggetto per ${eroe.nome}`} icona="zaino" onChiudi={onChiudi}>
      <Scelta nome="Scaffale" muto v={s} voci={[...SCAFFALI]} onCambia={setS} />
      {s !== "mano" ? (
        <ul className="elenco">{lista.map((o) => (
          <li key={o.id}>
            <div><strong>{o.nome}</strong><small>{[dati(o), o.nota].filter(Boolean).join(". ")}</small>{vietatoA(o, eroe) && <small>{eroe.nome} non può usarlo.</small>}</div>
            <Tasto piccolo onClick={() => prendi(o)}>Prendi</Tasto>
          </li>
        ))}</ul>
      ) : (
        <>
          <Campo nome="Nome sulla carta" v={x.nome} onCambia={(nome) => setX({ ...x, nome })} />
          <Scelta nome="Che cos'è" v={x.tipo} voci={([["arma", "Arma"], ["armatura", "Armatura"], ["artefatto", "Artefatto"], ["tesoro", "Tesoro"], ["altro", "Altro"]] as [TipoOggetto, string][]).map(([v, t]) => ({ v, t }))} onCambia={(tipo) => setX({ ...x, tipo })} />
          {x.tipo === "arma" && <Passo icona="attacco" nome="Dadi attacco" v={x.dadi ?? 1} max={9} onCambia={(d) => setX({ ...x, dadi: d })} />}
          {(x.tipo === "armatura" || x.tipo === "artefatto") && <Passo icona="difesa" nome="Dadi difesa in più" v={x.dd ?? 0} max={5} onCambia={(dd) => setX({ ...x, dd })} />}
          {(x.tipo === "arma" || x.tipo === "armatura") && <Spunta v={!!x.artefatto} onCambia={(artefatto) => setX({ ...x, artefatto })}>È un artefatto</Spunta>}
          {x.tipo === "tesoro" && <Campo nome="Valore in monete" numero v={x.valore ? String(x.valore) : ""} onCambia={(v) => setX({ ...x, valore: Math.max(0, parseInt(v, 10) || 0) })} />}
          <Campo nome="Che cosa fa" righe={2} v={x.nota ?? ""} onCambia={(nota) => setX({ ...x, nota })} />
          <Tasto tono="oro" largo disabled={!x.nome.trim()} onClick={() => prendi(x)}>Metti nello zaino</Tasto>
        </>
      )}
    </Foglio>
  );
}
