import { useEffect, useRef, useState } from "react";
import { GRIGLIA, MOBILIO, STANZE, nomeStanza, numeroStanza, trova } from "../motore/dati.ts";
import type { Partita, Stanza } from "../motore/tipi.ts";
import { agisci } from "../deposito/negozio.ts";
import { Foglio, Icona, Img, Passo, Scelta, Spunta, Tasto, arte } from "./pezzi.tsx";
import { pixel } from "./griglia.ts";
import tav from "./tavolozza.json" with { type: "json" };

const T = tav as Record<string, string[]>;
const COL = 26, RIG = 19;
const LIMITI = Object.fromEntries(STANZE.map((s) => {
  let x0 = 99, y0 = 99, x1 = 0, y1 = 0;
  GRIGLIA.forEach((r, y) => [...r].forEach((c, x) => { if (c === s) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); } }));
  return [s, { x: x0, y: y0, w: x1 - x0 + 1, h: y1 - y0 + 1 }];
}));
/** Dove c'è posto per disegnare: nelle stanze a L solo le righe larghe quanto la stanza. */
const VANI = Object.fromEntries(STANZE.map((s) => {
  const l = LIMITI[s]!, piene = Array.from({ length: l.h }, (_, k) => l.y + k).filter((y) => [...GRIGLIA[y]!].filter((c) => c === s).length === l.w);
  return [s, { ...l, y: piene[0] ?? l.y, h: piene.length || l.h }];
}));
const caso = (x: number, y: number, k = 0) => { const n = Math.sin(x * 12.9898 + y * 78.233 + k * 37.7) * 43758.5453; return n - Math.floor(n); };

/** I toni della tavolozza come numeri pronti per la tela: 0xAABBGGRR. */
const TINTE = Object.fromEntries(Object.entries(T).map(([n, v]) => [n, v.map((c) => { const k = parseInt(c.slice(1), 16); return (0xff000000 | ((k & 255) << 16) | (k & 0xff00) | (k >> 16)) >>> 0; })])) as Record<string, number[]>;
/** Per stato: scala, tono medio, quanto è ruvida. */
const PIETRE: Record<string, [string, number, number]> = { ".": ["grigio", 5, 1], coperta: ["ferro", 3, .8], esplorata: ["osso", 6, 1], partenza: ["muschio", 6, 1], pietra: ["ferro", 1, 1.6] };

/** Il tabellone pixel per pixel: lastre consumate, muri in rilievo con la faccia in ombra, luce al centro delle stanze aperte. `C`: pixel per casella. */
function disegna(g: CanvasRenderingContext2D, stanze: Record<string, Stanza>, C: number) {
  const W = COL * C, H = RIG * C;
  const img = g.createImageData(W, H), P = new Uint32Array(img.data.buffer);
  const di = (x: number, y: number) => GRIGLIA[y]?.[x] ?? "";
  const zona = (x: number, y: number) => di(Math.floor(x / C), Math.floor(y / C));
  const t = Math.max(1, Math.round(C / 7)), faccia = Math.max(1, Math.round(C / 5));
  const M = new Uint8Array(W * H);
  // Un pixel è muro se entro `t` passi cambia stanza: metà di qua, metà di là.
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const z = zona(x, y);
    if (x < t || y < t || zona(x + t, y) !== z || zona(x, y + t) !== z || zona(x + t, y + t) !== z || (t > 1 && (zona(x - 1, y) !== z || zona(x, y - 1) !== z))) M[y * W + x] = 1;
  }
  const muro = (x: number, y: number) => x < 0 || y < 0 || x >= W || y >= H || M[y * W + x] === 1;
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const cx = Math.floor(x / C), cy = Math.floor(y / C), u = x - cx * C, v = y - cy * C, r = caso(x, y, 1) - .5;
    let scala = "grigio", tono: number;
    if (muro(x, y)) tono = !muro(x - 1, y) || !muro(x, y - 1) ? 12 : !muro(x + 1, y) || !muro(x, y + 1) ? 7 : 10 + Math.round(r * 1.4);
    else {
      const s = di(cx, cy), st = stanze[s], stato = s === "." ? "." : st!.stato;
      const [sc, medio, ruvida] = PIETRE[stato]!;
      scala = sc;
      tono = medio + (caso(cx, cy) - .5) * 1.8 * ruvida + r * 1.5 * ruvida;
      if (stato !== "pietra") { if (u === 0 || v === 0) tono += 1; if (u === C - 1 || v === C - 1) tono -= 2; if (C > 6 && caso(cx, cy, 9) > .72 && Math.abs(u - v - Math.floor(caso(cx, cy, 4) * 4) + 1) < 1 && v > 1 && v < C - 2) tono -= 2; }
      if (stato === "esplorata" || stato === "partenza") { const l = LIMITI[s]!; const q = Math.hypot((x / C - l.x - l.w / 2) / l.w, (y / C - l.y - l.h / 2) / l.h); tono += 2.4 - q * 6; }
      // Sotto un muro si vede la sua faccia, poi la sua ombra.
      let su = 0;
      for (let k = 1; k <= faccia + 1 && !su; k++) if (muro(x, y - k)) su = k;
      if (su && su <= faccia) { scala = "grigio"; tono = 5 - (su === faccia ? 2 : 0) + r; } else if (su || muro(x - 1, y)) tono -= 2;
    }
    P[y * W + x] = TINTE[scala]![Math.max(0, Math.min(15, Math.round(tono)))]!;
  }
  g.putImageData(img, 0, 0);

  const px = (x: number, y: number, w: number, h: number, c: string) => { g.fillStyle = c; g.fillRect(x, y, w, h); };
  const nero = T.ferro![0]!;
  for (const s of STANZE) {
    const l = VANI[s]!, st = stanze[s]!;
    const cx = Math.floor((l.x + l.w / 2) * C), cy = Math.floor((l.y + l.h / 2) * C) + 2;
    if (st.stato === "coperta") {
      const n = Math.min(st.carte, 6), w = Math.max(7, C + 1), h = Math.round(w * 1.4), spazio = l.w * C - 6 - w;
      const passo = n > 1 ? Math.max(2, Math.min(w - 2, Math.floor(spazio / (n - 1)))) : 0, x0 = cx - Math.floor((w + (n - 1) * passo) / 2), y0 = Math.min(cy - Math.floor(h / 2) + 2, (l.y + l.h) * C - h - t - 2);
      for (let k = 0; k < n; k++) {
        const X = x0 + k * passo, Y = y0 + (k % 2), m = X + (w >> 1), a = Y + (h >> 1);
        px(X - 1, Y - 1, w + 2, h + 2, nero); px(X, Y, w, h, T.blu![7]!); px(X, Y, w, 1, T.blu![12]!); px(X, Y, 1, h, T.blu![10]!); px(X, Y + h - 1, w, 1, T.blu![4]!); px(X + w - 1, Y + 1, 1, h - 1, T.blu![4]!);
        px(m, a - 2, 1, 5, T.oro![11]!); px(m - 1, a - 1, 3, 3, T.oro![11]!); px(m, a, 1, 1, T.oro![15]!); if (w > 8) px(m - 2, a, 5, 1, T.oro![9]!);
      }
    }
    if (st.stato === "esplorata" && st.arredi.length) {
      // Un forzierino per mobile: chiuso se è ancora da cercare, aperto e spento se è già visto.
      const n = Math.min(st.arredi.length, 4), X0 = cx - Math.floor((n * 8 - 1) / 2);
      st.arredi.slice(0, 4).forEach((a, k) => {
        const X = X0 + k * 8, Y = cy;
        px(X - 1, Y - 1, 9, 7, nero);
        if (a.cercato) { px(X, Y + 2, 7, 3, T.bruno![4]!); px(X, Y, 7, 1, T.bruno![5]!); } else { px(X, Y, 7, 5, T.bruno![8]!); px(X, Y, 7, 1, T.bruno![12]!); px(X, Y + 2, 7, 1, T.ferro![7]!); px(X + 3, Y + 2, 1, 2, T.oro![14]!); }
      });
    }
    if (st.stato === "partenza") {
      const w = Math.min(C * 2, 18), k = Math.max(2, Math.round(C / 3));
      for (let i = 0; i < 4; i++) { const X = cx - (w >> 1) + i, Y = cy + k - i * k, L = w - i * 2; px(X - 1, Y - 1, L + 2, k + 2, nero); px(X, Y, L, k, T.grigio![6 + i]!); px(X, Y, L, 1, T.grigio![12 + (i > 1 ? 1 : 0)]!); }
    }
    if (st.porta && st.stato === "coperta") {
      const X = (l.x + l.w) * C - 9 - t, Y = l.y * C + faccia + 1;
      px(X - 1, Y - 1, 8, 10, nero); px(X, Y, 6, 8, T.bruno![9]!); px(X, Y, 1, 8, T.bruno![12]!); px(X + 3, Y, 1, 8, T.bruno![6]!); px(X, Y + 1, 6, 1, T.ferro![10]!); px(X, Y + 6, 6, 1, T.ferro![9]!); px(X + 4, Y + 4, 1, 1, T.oro![15]!);
    }
  }
}

/** `si`: stanze che si possono toccare adesso; `prese`: già scelte. */
export function Tabellone({ stanze, si, prese, onScegli }: { stanze: Record<string, Stanza>; si?: string[]; prese?: string[]; onScegli?: (s: string) => void }) {
  const scatola = useRef<HTMLDivElement>(null);
  const tela = useRef<HTMLCanvasElement>(null);
  const [C, setC] = useState(0);
  useEffect(() => {
    const e = scatola.current;
    if (!e) return;
    // Caselle di pixel interi, e mai una mappa più alta dello schermo: i bottoni restano a portata.
    const f = () => { const u = pixel(); setC(Math.max(5, Math.min(16, Math.floor(Math.min((e.clientWidth / u + .5) / COL, Math.max(150, innerHeight / u - 165) / RIG))))); };
    const o = new ResizeObserver(f);
    o.observe(e);
    addEventListener("resize", f);
    addEventListener("taglia-pixel", f);
    return () => { o.disconnect(); removeEventListener("resize", f); removeEventListener("taglia-pixel", f); };
  }, []);
  useEffect(() => { const g = C && tela.current?.getContext("2d"); if (g) disegna(g, stanze, C); }, [stanze, C]);
  const rem = (n: number) => `${(n * C) / 10}rem`;
  return (
    <div ref={scatola} className="largo-mappa">
      {C > 0 && <div className="tabellone" style={{ width: rem(COL), height: rem(RIG) }}>
        <canvas ref={tela} width={COL * C} height={RIG * C} aria-hidden="true" />
        {STANZE.map((s) => {
          const l = LIMITI[s]!, st = stanze[s]!;
          const libera = si ? si.includes(s) : !!onScegli;
          const nome = `${nomeStanza(s)}: ${st.stato === "coperta" ? `${st.carte} ${st.carte === 1 ? "carta coperta" : "carte coperte"}${st.porta ? ", c'è una porta" : ""}` : st.stato === "esplorata" ? "esplorata" : st.stato === "partenza" ? "partenza" : "pietra"}`;
          return <button key={s} type="button" className={prese?.includes(s) ? "preso" : si && libera ? "si" : st.stato === "pietra" ? "pieno" : ""} disabled={!libera} aria-label={nome} onClick={() => onScegli?.(s)} style={{ left: rem(l.x), top: rem(l.y), width: rem(l.w), height: rem(l.h) }}>{numeroStanza(s)}</button>;
        })}
      </div>}
    </div>
  );
}

export function SceltaMobile({ onScegli, onChiudi, titolo = "Quale mobile?" }: { onScegli: (id: string) => void; onChiudi: () => void; titolo?: string }) {
  return (
    <Foglio titolo={titolo} icona="tesoro" onChiudi={onChiudi}>
      <div className="catalogo">{MOBILIO.map((m) => <button key={m.id} type="button" onClick={() => onScegli(m.id)}><Img da="arredi" n={m.id} s={40} /><span>{m.nome}</span></button>)}</div>
    </Foglio>
  );
}

function SchedaStanza({ p, s, onChiudi }: { p: Partita; s: string; onChiudi: () => void }) {
  const st = p.impresa!.stanze[s]!;
  const [nuovo, setNuovo] = useState(false);
  const cambia = (v: Partial<Stanza>) => agisci({ a: "stanza", id: s, v });
  return (
    <Foglio titolo={nomeStanza(s).replace(/^l/, "L")} icona="porta" onChiudi={onChiudi}>
      <Scelta nome="Com'è adesso" v={st.stato} voci={[{ v: "coperta", t: "Coperta" }, { v: "esplorata", t: "Esplorata" }, { v: "partenza", t: "Partenza" }, { v: "pietra", t: "Pietra" }]} onCambia={(stato) => cambia({ stato, carte: stato === "coperta" ? Math.max(1, st.carte) : 0 })} />
      {st.stato === "coperta" && <><Passo nome="Carte coperte" v={st.carte} min={1} max={6} onCambia={(carte) => cambia({ carte })} /><Spunta v={st.porta} onCambia={(porta) => cambia({ porta })}>C'è una porta che ci arriva</Spunta></>}
      {st.stato === "esplorata" && (
        <>
          <h3>Mobili</h3>
          <div className="catalogo">
            {st.arredi.map((a) => <button key={a.id} type="button" onClick={() => agisci({ a: "arredo-togli", stanza: s, id: a.id })} title="Tocca per toglierlo"><Img da="arredi" n={a.tipo} s={40} /><span>{trova(MOBILIO, a.tipo)?.nome}</span><small>{a.cercato ? "già cercato" : a.ancora ? "si può riprovare" : "da cercare"}</small></button>)}
            <button type="button" onClick={() => setNuovo(true)}><Icona n="piu" s={40} /><span>Aggiungi</span></button>
          </div>
          {st.cercata.length > 0 && <p>Tesori già cercati da {st.cercata.map((id) => p.eroi.find((e) => e.id === id)?.nome).filter(Boolean).join(", ")}.</p>}
          {st.cercata.length > 0 && <Tasto onClick={() => cambia({ cercata: [] })}>Azzera le ricerche</Tasto>}
        </>
      )}
      {nuovo && <SceltaMobile onScegli={(t) => { agisci({ a: "arredo", stanza: s, tipo: t }); setNuovo(false); }} onChiudi={() => setNuovo(false)} />}
    </Foglio>
  );
}

export function Mappa({ p }: { p: Partita }) {
  const [s, setS] = useState<string | null>(null);
  return <><Tabellone stanze={p.impresa!.stanze} onScegli={setS} />{s && <SchedaStanza p={p} s={s} onChiudi={() => setS(null)} />}</>;
}
export { arte };
