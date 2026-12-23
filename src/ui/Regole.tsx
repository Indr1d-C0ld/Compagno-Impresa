import { useState } from "react";
import regole from "../../dati/regole.json" with { type: "json" };
import { ARMERIA, CARTE_MAGIA, EVENTI, MOBILIO, MOSTRI } from "../motore/dati.ts";
import { Foglio, Icona, Img, Scelta } from "./pezzi.tsx";
import { dati } from "./Oggetti.tsx";

type Parte = "regole" | "mostri" | "mobili" | "magie" | "eventi" | "armi";
const senza = (s: string) => s.toLowerCase().normalize("NFD").replace(/\p{M}/gu, "");
/** Regole, mostri, mobili, magie ed eventi: tutto cercabile a partita in corso, senza muovere niente. */
export function Regole({ onChiudi }: { onChiudi: () => void }) {
  const [q, setQ] = useState("");
  const [parte, setParte] = useState<Parte>("regole");
  const parole = senza(q).split(/\s+/).filter(Boolean);
  const ok = (...t: (string | undefined)[]) => { const s = senza(t.filter(Boolean).join(" ")); return parole.every((w) => s.includes(w)); };
  const r = regole.filter((x) => ok(x.titolo, x.testo, x.gruppo));
  const m = MOSTRI.filter((x) => ok(x.nome));
  const a = MOBILIO.filter((x) => ok(x.nome, ...(x.esiti ?? []).map((e) => e.testo)));
  const s = CARTE_MAGIA.filter((x) => ok(x.nome, x.en, x.scuola, x.nota));
  const e = EVENTI.filter((x) => ok(x.nome, x.en, x.nota));
  const w = ARMERIA.filter((x) => ok(x.nome, x.nota));
  const conto = (n: number) => (parole.length ? ` ${n}` : "");
  return (
    <Foglio titolo="Regole e carte" icona="libro" onChiudi={onChiudi}>
      <label className="campo"><span className="nascosto">Cerca</span><input type="search" value={q} onChange={(x) => setQ(x.target.value)} placeholder="Cerca: fossa, Mente a zero, goblin…" autoComplete="off" /></label>
      <Scelta nome="Sezione" muto v={parte} onCambia={setParte} voci={[{ v: "regole", t: `Regole${conto(r.length)}` }, { v: "mostri", t: `Mostri${conto(m.length)}` }, { v: "mobili", t: `Mobili${conto(a.length)}` }]} />
      <Scelta nome="Sezione" muto v={parte} onCambia={setParte} voci={[{ v: "magie", t: `Magie${conto(s.length)}` }, { v: "eventi", t: `Eventi${conto(e.length)}` }, { v: "armi", t: `Armi${conto(w.length)}` }]} />
      <ul className="voci-regole">
        {parte === "regole" && r.map((x) => <li key={x.id}><h3>{x.titolo}</h3><p>{x.testo}</p><small className="tenue">{x.gruppo}. Fonte: {x.fonte}.</small></li>)}
        {parte === "mostri" && m.map((x) => <li key={x.id} className="riga"><Img da="ritratti" n={x.id} s={40} /><div style={{ flex: "1 1 10rem" }}><h3>{x.nome}</h3><span className="valori"><span>Movimento <b>{x.mv}</b></span><span>Attacco <b>{x.ad}</b></span><span>Difesa <b>{x.dd}</b></span><span>Corpo <b>{x.bp}</b></span><span>Mente <b>{x.mp}</b></span></span>{x.confermare && <small className="tenue">Da controllare sulla vostra carta.</small>}</div></li>)}
        {parte === "mobili" && a.map((x) => <li key={x.id}><details><summary className="riga"><Img da="arredi" n={x.id} s={40} /><h3>{x.nome}</h3></summary><ul>{(x.esiti ?? []).map((y) => <li key={y.da}><strong>{y.da === y.a ? y.da : `${y.da}-${y.a}`}</strong> {y.testo}</li>)}</ul>{x.invito && <p>{x.invito}</p>}</details></li>)}
        {parte === "magie" && s.map((x) => <li key={x.id}><h3 className="riga stretta"><Icona n={x.scuola} />{x.nome}</h3><p>{x.nota}</p><small className="tenue">{x.en}</small></li>)}
        {parte === "eventi" && e.map((x) => <li key={x.id}><h3>{x.nome}</h3><p>{x.nota}</p><small className="tenue">{x.en}</small></li>)}
        {parte === "armi" && w.map((x) => <li key={x.id}><h3>{x.nome}{x.costo ? `, ${x.costo} monete` : ""}</h3><p>{[dati(x), x.nota].filter(Boolean).join(". ")}</p>{x.confermare && <small className="tenue">Prezzo da controllare sulla vostra carta.</small>}</li>)}
      </ul>
    </Foglio>
  );
}
