import { useEffect, useRef, useState } from "react";
import { apri, elimina, esporta, importa, nuova, type Stato } from "../deposito/negozio.ts";
import { Foglio, Img, Pannello, Tasto } from "./pezzi.tsx";
import tav from "./tavolozza.json" with { type: "json" };

const quando = (t: number) => new Intl.DateTimeFormat("it", { weekday: "long", day: "numeric", month: "long", hour: "2-digit", minute: "2-digit" }).format(t);
const BASE = import.meta.env.BASE_URL;
const rgb = (c: string) => [parseInt(c.slice(1, 3), 16), parseInt(c.slice(3, 5), 16), parseInt(c.slice(5, 7), 16)] as const;

/**
 * Il quadro del titolo, 320×200. Le fiamme e la luce oltre la porta si muovono come nei giochi DOS:
 * i pixel stanno fermi, girano i colori della tavolozza.
 */
function Quadro() {
  const tela = useRef<HTMLCanvasElement>(null);
  useEffect(() => {
    const g = tela.current?.getContext("2d", { willReadFrequently: true });
    if (!g) return;
    let ferma = 0;
    let via = false;
    const im = new Image();
    im.onload = () => {
      if (via) return;
      g.drawImage(im, 0, 0);
      if (matchMedia("(prefers-reduced-motion: reduce)").matches) return;
      const q = g.getImageData(0, 0, 320, 200), d = q.data;
      const vivi: { k: number; scala: (readonly [number, number, number])[]; tono: number; fase: number; onda: number; ampio: number }[] = [];
      for (const [nome, passo, ampio] of [["fuoco", .55, 2.2], ["gelo", .16, 1.3]] as const) {
        const scala = tav[nome].map(rgb), chi = new Map(scala.map(([r, v, b], i) => [(r << 16) | (v << 8) | b, i]));
        for (let y = 0; y < 200; y++) for (let x = 0; x < 320; x++) {
          const k = (y * 320 + x) * 4, tono = chi.get((d[k]! << 16) | (d[k + 1]! << 8) | d[k + 2]!);
          if (tono !== undefined && tono > 3) vivi.push({ k, scala, tono, fase: y * (nome === "fuoco" ? .75 : .22) + Math.sin(x * 12.9 + y * 78.2) * .9, onda: passo, ampio });
        }
      }
      let n = 0;
      ferma = window.setInterval(() => {
        if (document.hidden) return;
        n++;
        for (const v of vivi) { const c = v.scala[Math.max(3, Math.min(15, Math.round(v.tono + Math.sin(v.fase + n * v.onda) * v.ampio)))]!; d[v.k] = c[0]; d[v.k + 1] = c[1]; d[v.k + 2] = c[2]; }
        g.putImageData(q, 0, 0);
      }, 90);
    };
    im.src = `${BASE}arte/soglia.png`;
    return () => { via = true; clearInterval(ferma); };
  }, []);
  return <div className="quadro"><canvas ref={tela} width={320} height={200} role="img" aria-label="Quattro eroi davanti al portone del dungeon, alla luce delle torce" /></div>;
}

export function Soglia({ s, onRegole }: { s: Stato; onRegole: () => void }) {
  const file = useRef<HTMLInputElement>(null);
  const [errore, setErrore] = useState<string | null>(null);
  const [via, setVia] = useState<string | null>(null);
  const tolta = s.schede.find((x) => x.id === via);
  const giorno = () => new Intl.DateTimeFormat("it", { day: "numeric", month: "long" }).format(Date.now());
  return (
    <main className="soglia">
      <div className="titolo"><h1><img className="insegna" src={`${BASE}arte/insegna.png`} alt="Compagno d'Impresa" draggable={false} /></h1></div>
      <Quadro />
      <div className="menu">
        {s.schede.length === 0 && <p className="motto">Tiene i turni, i mostri e i conti mentre voi giocate a HeroQuest con i mazzi AxianQuest.</p>}
        {s.schede.length > 0 && <Pannello titolo="Si riprende da qui" icona="turno" oro>
          <ul className="elenco">{s.schede.map((x) => (
            <li key={x.id}>
              <button type="button" className="salvata" onClick={() => void apri(x.id)}><span className="facce">{x.ritratti.slice(0, 4).map((r, k) => <Img key={k} da="ritratti" n={r} s={24} />)}</span><span className="nomi"><strong>{x.nome}</strong><small>{x.dove}</small><small>{quando(x.aggiornata)}</small></span></button>
              <Tasto icona="opzioni" piccolo tono="piatto" title={`Gestisci ${x.nome}`} onClick={() => setVia(x.id)} />
            </li>
          ))}</ul>
        </Pannello>}
        <div className="griglia">
          <Tasto tono="oro" icona="porta" onClick={() => nuova("singola", `Impresa del ${giorno()}`)}>Nuova impresa<small>Una serata, un dungeon</small></Tasto>
          <Tasto tono="oro" icona="campagna" onClick={() => nuova("campagna", `Campagna del ${giorno()}`)}>Nuova campagna<small>Da 7 a 9 imprese, con Fama e ricompense</small></Tasto>
          <Tasto icona="libro" onClick={onRegole}>Regole e carte</Tasto>
          <Tasto icona="mappa" onClick={() => file.current?.click()}>Importa una partita</Tasto>
        </div>
        <input ref={file} type="file" accept=".json,application/json" hidden onChange={(e) => { const f = e.target.files?.[0]; e.target.value = ""; setErrore(null); if (f) importa(f).catch((x: Error) => setErrore(x.message)); }} />
        {errore && <p className="striscia" role="alert">{errore}</p>}
      </div>
      <p className="tenue nota">Opera di appassionati, non ufficiale. HeroQuest è di Hasbro; AxianQuest è di Giuseppe Rotondo, Axian Spice. Per giocare servono la scatola e i mazzi.</p>
      {tolta && <Foglio titolo={tolta.nome} icona="opzioni" onChiudi={() => setVia(null)}>
        <p>{tolta.dove}. Ultima mossa {quando(tolta.aggiornata)}.</p>
        <Tasto icona="mappa" onClick={() => { void esporta(tolta.id); setVia(null); }}>Esporta su file</Tasto>
        <Tasto tono="rosso" icona="no" onClick={() => { void elimina(tolta.id); setVia(null); }}>Elimina per sempre</Tasto>
      </Foglio>}
    </main>
  );
}
