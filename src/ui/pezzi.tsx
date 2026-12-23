import { createContext, useContext, useEffect, useId, useRef, useState, type ReactNode } from "react";
import { createPortal } from "react-dom";
import { facciaDa } from "../motore/calcoli.ts";
import type { Faccia, Opzioni } from "../motore/tipi.ts";
import { OPZIONI } from "../motore/partita.ts";

const BASE = import.meta.env.BASE_URL;
export const arte = (cartella: string, nome: string) => `${BASE}arte/${cartella}/${nome}.png`;

/** Le misure in cui ogni disegno esiste davvero: la prima è quella solita e non ha numero nel nome. Un disegno non si scala mai. */
type Lati = { ritratti: 64 | 40 | 24; arredi: 64 | 40; icone: 16 | 40; dadi: 24 | 16; segni: 7 };
const SOLITO: { [K in keyof Lati]: Lati[K] } = { ritratti: 64, arredi: 64, icone: 16, dadi: 24, segni: 7 };
export function Img<K extends keyof Lati>({ da, n, s = SOLITO[da], alt = "" }: { da: K; n: string; s?: Lati[K]; alt?: string }) {
  return <img className="px" src={arte(da, s === SOLITO[da] ? n : `${n}-${s}`)} style={{ width: `${s / 10}rem`, height: `${s / 10}rem` }} alt={alt} draggable={false} />;
}
export const Icona = ({ n, s }: { n: string; s?: 16 | 40 }) => <Img da="icone" n={n} s={s} />;

/** Dado, somma e opzioni valgono per tutta la partita aperta. */
export const Regolazioni = createContext<Opzioni>(OPZIONI);
export const useOpzioni = () => useContext(Regolazioni);

export function Tasto({ icona, children, tono = "", onClick, disabled, title, piccolo, largo, premuto }: {
  icona?: string; children?: ReactNode; tono?: "" | "oro" | "rosso" | "piatto"; onClick?: () => void; disabled?: boolean; title?: string; piccolo?: boolean; largo?: boolean; premuto?: boolean;
}) {
  return (
    <button type="button" className={`tasto ${tono} ${piccolo ? "piccolo" : ""} ${largo ? "largo" : ""}`} onClick={onClick} disabled={disabled} title={title} aria-label={children ? undefined : title} aria-pressed={premuto}>
      {icona && <Icona n={icona} />}
      {children != null && <span>{children}</span>}
    </button>
  );
}

export function Pannello({ titolo, icona, children, extra, oro }: { titolo?: ReactNode; icona?: string; children: ReactNode; extra?: ReactNode; oro?: boolean }) {
  return (
    <section className={`pannello ${oro ? "oro" : ""}`}>
      {titolo && <header>{icona && <Icona n={icona} />}<h2>{titolo}</h2>{extra}</header>}
      {children}
    </section>
  );
}

/** Finestra sopra il tavolo. Usa <dialog>: Esc, tasto indietro e lettura dello schermo funzionano da soli. */
export function Foglio({ titolo, onChiudi, children, icona }: { titolo: ReactNode; onChiudi: () => void; children: ReactNode; icona?: string }) {
  const r = useRef<HTMLDialogElement>(null);
  const id = useId();
  useEffect(() => { const d = r.current; if (d && !d.open) d.showModal(); return () => d?.close(); }, []);
  // Fuori dalla carta che lo apre: altrimenti ne erediterebbe l'inchiostro scuro su fondo scuro.
  return createPortal(
    <dialog ref={r} className="foglio" aria-labelledby={id} onCancel={(e) => { e.preventDefault(); onChiudi(); }} onClick={(e) => { if (e.target === r.current) onChiudi(); }}>
      <div className="dentro">
        <header>{icona && <Icona n={icona} />}<h2 id={id}>{titolo}</h2><Tasto icona="no" tono="piatto" title="Chiudi" onClick={onChiudi} /></header>
        <div className="corpo">{children}</div>
      </div>
    </dialog>,
    document.body,
  );
}

export function Segni({ tipo, n, max }: { tipo: "cuore" | "goccia"; n: number; max: number }) {
  const nome = tipo === "cuore" ? "Corpo" : "Mente";
  return (
    <span className={`segni ${tipo}`} role="img" aria-label={`${nome} ${n} su ${max}`}>
      <b>{n}</b>
      {max <= 12 && <span className="fila">{Array.from({ length: max }, (_, k) => <Img key={k} da="segni" n={`${tipo}-${k < n ? "pieno" : "vuoto"}`} />)}</span>}
    </span>
  );
}

export function Passo({ v, min = 0, max = 99, onCambia, nome, icona }: { v: number; min?: number; max?: number; onCambia: (v: number) => void; nome: string; icona?: string }) {
  return (
    <div className="passo" role="group" aria-label={nome}>
      {icona && <Icona n={icona} />}
      <span className="nome">{nome}</span>
      <button type="button" className="tasto piccolo" disabled={v <= min} onClick={() => onCambia(v - 1)} aria-label={`${nome}: meno uno`}>−</button>
      <output><span>{v}</span></output>
      <button type="button" className="tasto piccolo" disabled={v >= max} onClick={() => onCambia(v + 1)} aria-label={`${nome}: più uno`}>+</button>
    </div>
  );
}

export function Scelta<T extends string>({ nome, v, voci, onCambia, muto }: { nome: string; v: T; voci: { v: T; t: ReactNode; nota?: string }[]; onCambia: (v: T) => void; muto?: boolean }) {
  return (
    <div className="scelta" role="group" aria-label={nome}>
      {!muto && <span className="nome">{nome}</span>}
      <div>{voci.map((x) => <button key={x.v} type="button" className="tasto" aria-pressed={v === x.v} onClick={() => onCambia(x.v)}><span>{x.t}{x.nota && <small>{x.nota}</small>}</span></button>)}</div>
    </div>
  );
}

export function Spunta({ v, onCambia, children, nota }: { v: boolean; onCambia: (v: boolean) => void; children: ReactNode; nota?: string }) {
  return (
    <label className="spunta">
      <input type="checkbox" checked={v} onChange={(e) => onCambia(e.target.checked)} />
      <span className="casella" aria-hidden="true">{v && <Icona n="fiducia" />}</span>
      <span>{children}{nota && <small>{nota}</small>}</span>
    </label>
  );
}

/** Campo di testo che salva quando si esce: scrivere non riempie la cronologia di Annulla. */
export function Campo({ nome, v, onCambia, righe, segnaposto, numero }: { nome: string; v: string; onCambia: (v: string) => void; righe?: number; segnaposto?: string; numero?: boolean }) {
  const [t, setT] = useState(v);
  const scritto = useRef(v);
  useEffect(() => { if (v !== scritto.current) { scritto.current = v; setT(v); } }, [v]);
  const salva = () => { if (t !== scritto.current) { scritto.current = t; onCambia(t); } };
  const dopo = useRef(salva);
  dopo.current = salva;
  useEffect(() => () => dopo.current(), []);
  const c = { value: t, placeholder: segnaposto, onBlur: salva, onChange: (e: { target: { value: string } }) => setT(e.target.value) };
  return <label className="campo"><span>{nome}</span>{righe ? <textarea rows={righe} {...c} /> : <input {...c} inputMode={numero ? "numeric" : undefined} autoComplete="off" onKeyDown={(e) => { if (e.key === "Enter") e.currentTarget.blur(); }} />}</label>;
}

/* ---------- Dadi ---------- */

export const NOME_FACCIA: Record<Faccia, string> = { teschio: "teschio", bianco: "scudo bianco", nero: "scudo nero" };
export function Facce({ f, vale, s }: { f: (Faccia | number)[]; vale?: Faccia; s?: 24 | 16 }) {
  return <span className="facce">{f.map((x, k) => <span key={k} className={vale && x !== vale ? "velo" : ""}><Img da="dadi" n={String(x)} s={s} alt={typeof x === "number" ? String(x) : NOME_FACCIA[x]} /></span>)}</span>;
}

/** Un nome che comincia con l'articolo, dentro una frase. */
export const minuscolo = (n: string) => n.replace(/^(Il|Lo|La|L'|I|Gli|Le)(?=[ A-Z])/, (a) => a.toLowerCase());
/** «a» davanti a un nome: al Re, alla Regina, agli Spettri. */
const PREPOSIZIONI: Record<string, string> = { Il: "al", Lo: "allo", La: "alla", "L'": "all'", I: "ai", Gli: "agli", Le: "alle" };
export const aChi = (n: string) => { const a = n.match(/^(Il|Lo|La|L'|I|Gli|Le)(?=[ A-Z])/)?.[0]; return a ? PREPOSIZIONI[a] + n.slice(a.length) : `a ${n}`; };

const calma = () => matchMedia("(prefers-reduced-motion: reduce)").matches;
/** Da 1 a 6 senza sbilanciamenti. */
export function d6(): number {
  const b = new Uint8Array(1);
  do crypto.getRandomValues(b); while (b[0]! >= 252);
  return (b[0]! % 6) + 1;
}
export const casuale = () => { const b = new Uint32Array(1); crypto.getRandomValues(b); return b[0]! / 2 ** 32; };

export type EsitoTiro = { v: number[]; f: Faccia[]; somma: number };
/**
 * Un tiro, con i dadi dell'app o con quelli veri. `singoli`: servono i valori uno per uno, non la somma.
 */
export function Tiro({ n = 1, tipo = "d6", testo, onFatto, tono = "oro", singoli, largo, icona = "dado" }: {
  n?: number; tipo?: "d6" | "combattimento"; testo: ReactNode; onFatto: (r: EsitoTiro) => void; tono?: "" | "oro"; singoli?: boolean; largo?: boolean; icona?: string;
}) {
  const op = useOpzioni();
  const [mano, setMano] = useState(op.dadiFisici);
  const [gira, setGira] = useState<number | null>(null);
  const [scelti, setScelti] = useState<number[]>([]);
  const [conto, setConto] = useState({ teschio: 0, bianco: 0, nero: 0 });
  const vivo = useRef(true);
  useEffect(() => { vivo.current = true; return () => { vivo.current = false; }; }, []);
  useEffect(() => setMano(op.dadiFisici), [op.dadiFisici]);
  const consegna = (v: number[]) => onFatto({ v, f: v.map((x) => facciaDa(x, op.dado)), somma: v.reduce((a, b) => a + b, 0) });

  const tira = () => {
    const v = Array.from({ length: n }, d6);
    navigator.vibrate?.(12);
    if (calma()) return consegna(v);
    let k = 0;
    setGira(0);
    const t = setInterval(() => {
      if (!vivo.current) return clearInterval(t);
      if (++k < 6) return setGira(k);
      clearInterval(t);
      setGira(null);
      consegna(v);
    }, 70);
  };

  if (n <= 0) return <Tasto tono={tono} onClick={() => consegna([])} largo={largo}>{testo}: nessun dado</Tasto>;
  if (gira != null) return <div className="tiro gira" aria-live="polite" aria-label="I dadi rotolano">{Array.from({ length: Math.min(n, 10) }, (_, k) => <Img key={k} da="dadi" n={`giro${(gira + k) % 4}`} />)}</div>;
  if (!mano)
    return (
      <div className="tiro">
        <Tasto icona={icona} tono={tono} onClick={tira} largo={largo}>{testo}</Tasto>
        <button type="button" className="filo" onClick={() => setMano(true)}>Dadi veri</button>
      </div>
    );
  let corpo: ReactNode;
  if (tipo === "combattimento") {
    const tot = conto.teschio + conto.bianco + conto.nero;
    corpo = (
      <>
        <div className="conta">{(["teschio", "bianco", "nero"] as const).map((f) => (
          <button key={f} type="button" disabled={tot >= n} onClick={() => {
            const c = { ...conto, [f]: conto[f] + 1 };
            if (tot + 1 < n) return setConto(c);
            setConto({ teschio: 0, bianco: 0, nero: 0 });
            const facce = (["teschio", "bianco", "nero"] as const).flatMap((x) => Array<Faccia>(c[x]).fill(x));
            onFatto({ v: [], f: facce, somma: 0 });
          }} aria-label={NOME_FACCIA[f]}><Img da="dadi" n={f} /><b>{conto[f]}</b></button>
        ))}</div>
        <small>{tot ? <>Toccati {tot} di {n}. <button type="button" className="filo" onClick={() => setConto({ teschio: 0, bianco: 0, nero: 0 })}>Ricomincia</button></> : `Toccate le facce uscite: ${n === 1 ? "un dado" : `${n} dadi`}.`}</small>
      </>
    );
  } else if (n === 1 || singoli) {
    corpo = (
      <>
        <div className="conta">{[1, 2, 3, 4, 5, 6].map((x) => (
          <button key={x} type="button" aria-label={String(x)} onClick={() => { const s = [...scelti, x]; if (s.length >= n) { setScelti([]); consegna(s); } else setScelti(s); }}><Img da="dadi" n={String(x)} /></button>
        ))}</div>
        {n > 1 && <small>{scelti.length ? `Finora ${scelti.join(", ")}. Ne mancano ${n - scelti.length}.` : `Toccate i ${n} valori usciti.`}</small>}
      </>
    );
  } else corpo = <><div className="somme">{Array.from({ length: n * 5 + 1 }, (_, k) => n + k).map((x) => <button key={x} type="button" className="tasto piccolo" onClick={() => consegna([x])}>{x}</button>)}</div><small>Somma dei {n} dadi.</small></>;
  return <div className="tiro mano" role="group" aria-label={typeof testo === "string" ? testo : "Dadi veri"}><strong>{testo}</strong>{corpo}<button type="button" className="filo" onClick={() => setMano(false)}>Tira l'app</button></div>;
}

/** Schermo sempre acceso mentre si gioca. */
export function useSchermoAcceso(si: boolean) {
  useEffect(() => {
    if (!si || !("wakeLock" in navigator)) return;
    let blocco: WakeLockSentinel | null = null;
    let finito = false;
    const chiedi = async () => { try { const b = await navigator.wakeLock.request("screen"); if (finito) void b.release(); else blocco = b; } catch { /* batteria scarica o permesso negato: si gioca lo stesso */ } };
    const torna = () => { if (document.visibilityState === "visible") void chiedi(); };
    void chiedi();
    document.addEventListener("visibilitychange", torna);
    return () => { finito = true; document.removeEventListener("visibilitychange", torna); void blocco?.release(); };
  }, [si]);
}
