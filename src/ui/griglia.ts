import { useLayoutEffect, useState } from "react";

/**
 * Tutta l'app sta su una griglia sola, come uno schermo VGA: un pixel del disegno vale sempre `--px`,
 * un numero intero di pixel veri. Nel foglio di stile 1rem = 10 pixel del disegno.
 */
export type Taglia = "fini" | "medi" | "grossi";
const FATTORE: Record<Taglia, number> = { fini: .8, medi: 1, grossi: 1.34 };
const CHIAVE = "compagno:taglia-pixel";
const leggi = (): Taglia => { try { const t = localStorage.getItem(CHIAVE); return t === "fini" || t === "grossi" ? t : "medi"; } catch { return "medi"; } };
let taglia = leggi();
let passo = 2;

/** La larghezza in pixel del disegno decide la forma: a colonne, affiancata o da telefono. */
function misura(schermata: "soglia" | "tavolo") {
  const w = innerWidth, h = innerHeight, d = devicePixelRatio || 1;
  let base = (w < 600 ? 5 / 3 : Math.max(2, w / 960)) * FATTORE[taglia];
  // Il titolo è un quadro da 320×200: si ingrandisce finché ci sta, come faceva il modo 13h.
  if (schermata === "soglia" && w >= 600) base = Math.max(1, Math.floor((h > w ? w / 320 : Math.min(w / 472, h / 232)) * d) / d);
  const px = Math.max(1, Math.round(base * d)) / d;
  const largo = w / px;
  const r = document.documentElement;
  passo = px;
  // Un soffio in più: Chrome taglia i decimali, e 3,9999 pixel diventerebbero 3.
  r.style.fontSize = `${(px * 10 * d + .0002) / d}px`;
  const forma = largo >= 640 ? "largo ampio" : largo >= (schermata === "soglia" ? 460 : 500) ? "largo" : largo >= 215 ? "stretto" : "stretto piccolo";
  r.dataset.forma = schermata === "tavolo" && h / px < 250 && largo < 500 ? `${forma} basso` : forma;
  document.querySelectorAll<HTMLElement>(COLONNE).forEach(incastra);
}

/** Le griglie a colonne uguali. Il CSS le divide con la virgola e il testo cadrebbe a mezzo pixel. */
const COLONNE = ".griglia, .azioni, .schede, .compagnia, .catalogo, .scelta > div, .tappe, .somme, .scontro, .strumenti";

/** Porta le colonne a numeri pari di pixel del disegno; quel che avanza va alle prime, due pixel per una. */
function incastra(e: HTMLElement) {
  e.style.gridTemplateColumns = "";
  const s = getComputedStyle(e);
  if (s.display !== "grid") return;
  const u = passo * 2, colonne = s.gridTemplateColumns.split(" ").map(parseFloat).filter((n) => n > 0);
  if (!colonne.length || colonne.some(Number.isNaN)) return;
  const intere = colonne.map((n) => Math.floor(n / u + .02));
  let resto = Math.floor(colonne.reduce((a, n) => a + n, 0) / u + .02) - intere.reduce((a, n) => a + n, 0);
  e.style.gridTemplateColumns = intere.map((n) => `${(n + (resto-- > 0 ? 1 : 0)) / 5}rem`).join(" ");
}

/** Tiene in griglia anche ciò che compare dopo. ResizeObserver lavora prima che lo schermo sia dipinto: niente sfarfallii. */
export function sorveglia(radice: HTMLElement) {
  const larghe = new WeakMap<Element, number>();
  const o = new ResizeObserver((v) => v.forEach(({ target: e, contentRect: r }) => { if (larghe.get(e) !== r.width) { larghe.set(e, r.width); incastra(e as HTMLElement); } }));
  new MutationObserver((v) => {
    for (const m of v) if ((m.target as Element).matches(COLONNE)) incastra(m.target as HTMLElement);
    radice.querySelectorAll<HTMLElement>(COLONNE).forEach((e) => { if (!larghe.has(e)) { larghe.set(e, -1); o.observe(e); } });
  }).observe(radice, { childList: true, subtree: true });
}

/** Quanti pixel veri (CSS) vale adesso un pixel del disegno. */
export const pixel = () => passo;

export function useGriglia(schermata: "soglia" | "tavolo") {
  useLayoutEffect(() => {
    const f = () => misura(schermata);
    f();
    addEventListener("resize", f);
    addEventListener("taglia-pixel", f);
    return () => { removeEventListener("resize", f); removeEventListener("taglia-pixel", f); };
  }, [schermata]);
}

export function useTaglia(): [Taglia, (t: Taglia) => void] {
  const [t, setT] = useState(taglia);
  return [t, (n) => { taglia = n; setT(n); try { localStorage.setItem(CHIAVE, n); } catch { /* vale fino alla chiusura */ } dispatchEvent(new Event("taglia-pixel")); }];
}
