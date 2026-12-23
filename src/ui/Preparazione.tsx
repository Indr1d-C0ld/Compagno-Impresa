import { useState, type ReactNode } from "react";
import { CLASSI, SCUOLE, STANZE, nomeStanza, numeroStanza } from "../motore/dati.ts";
import { classe, contoMazzo, difficoltaDi, disponi, dopoChi, durataCampagna, famaMedia, inGioco, ordineDa, pianoDelMale, porteIniziali, statoMappa } from "../motore/calcoli.ts";
import { stanzaVuota } from "../motore/calcoli.ts";
import type { Bozza, Eroe, Partita, Scuola, Stile } from "../motore/tipi.ts";
import type { Ritocco } from "../motore/partita.ts";
import { agisci, chiudi } from "../deposito/negozio.ts";
import { Campo, casuale, Facce, Icona, Img, Pannello, Passo, Scelta, Spunta, Tasto, Tiro, minuscolo } from "./pezzi.tsx";
import { Tabellone } from "./Mappa.tsx";

type Tappa = "gioco" | "compagnia" | "campagna" | "impresa" | "mazzo" | "tabellone";
const NOMI: Record<Tappa, string> = { gioco: "Gioco", compagnia: "Compagnia", campagna: "Campagna", impresa: "Impresa", mazzo: "Mazzo", tabellone: "Tabellone" };
const imposta = (v: Ritocco) => agisci({ a: "bozza", v });

export function Preparazione({ p }: { p: Partita }) {
  const b = p.bozza!;
  const infinito = b.modo !== "libretto";
  const tappe: Tappa[] = ["gioco", "compagnia", ...(b.tipo === "campagna" ? ["campagna" as const] : []), "impresa", ...(infinito ? ["mazzo" as const] : []), ...(infinito && p.opzioni.mappa ? ["tabellone" as const] : [])];
  const k = Math.min(b.passo, tappe.length - 1);
  const t = tappe[k]!;
  const vivi = inGioco(p).filter((e) => e.stato === "attivo");
  const manca = t === "compagnia" ? (vivi.length ? magiaMancante(vivi) : "Serve almeno un eroe.") : null;
  const ultima = k === tappe.length - 1;
  return (
    <main className="preparazione">
      <nav className="tappe" aria-label="Preparazione">{tappe.map((x, n) => <Tasto key={x} piccolo premuto={x === t} onClick={() => imposta({ passo: n })}>{NOMI[x]}</Tasto>)}</nav>
      {t === "gioco" && <Gioco p={p} b={b} />}
      {t === "compagnia" && <Gruppo p={p} b={b} />}
      {t === "campagna" && <CampagnaNuova b={b} />}
      {t === "impresa" && <Impresa p={p} b={b} />}
      {t === "mazzo" && <Mazzo p={p} b={b} />}
      {t === "tabellone" && <Disposizione p={p} b={b} />}
      {manca && <p className="striscia">{manca}</p>}
      <div className="piede">
        <Tasto onClick={() => (k ? imposta({ passo: k - 1 }) : p.cronaca.length || p.campagna ? agisci({ a: "lascia-bozza" }) : chiudi())}>{k ? "Indietro" : p.cronaca.length || p.campagna ? "Torna in città" : "Esci"}</Tasto>
        {ultima ? <Tasto tono="oro" icona="porta" disabled={!vivi.length} onClick={() => agisci({ a: "entra" })}>Si entra nel dungeon</Tasto> : <Tasto tono="oro" disabled={!!manca} onClick={() => imposta({ passo: k + 1 })}>Avanti: {NOMI[tappe[k + 1]!]}</Tasto>}
      </div>
    </main>
  );
}

function magiaMancante(vivi: Eroe[]): string | null {
  const e = vivi.find((x) => classe(x).scuole > 0 && x.scuole.length < Math.min(classe(x).scuole, SCUOLE.length));
  return e ? `${e.nome} deve ancora scegliere gli incantesimi.` : null;
}

function Gioco({ p, b }: { p: Partita; b: Bozza }) {
  const mod = (k: keyof Bozza["moduli"]) => (v: boolean) => imposta({ moduli: { ...b.moduli, [k]: v } });
  return (
    <div className="schede">
      <Pannello titolo="Come si gioca" icona="libro">
        <div className="pila">
          <Scelta nome="Chi muove i mostri" v={b.modo === "libretto" ? "zargon" : b.modo} voci={[{ v: "solo", t: "Il gruppo", nota: "Senza Zargon" }, { v: "zargon", t: "Zargon", nota: "Un giocatore" }]} muto={b.modo === "libretto"} onCambia={(modo) => imposta({ modo })} />
          <Scelta nome="Quale dungeon" v={b.modo === "libretto" ? "libretto" : "infinito"} voci={[{ v: "infinito", t: "Infinito", nota: "Mazzo AxianQuest" }, { v: "libretto", t: "Libretto", nota: "Imprese ufficiali" }]} onCambia={(x) => imposta({ modo: x === "libretto" ? "libretto" : "solo" })} />
          <p className="tenue">{b.modo === "solo" ? "I mostri seguono un copione scritto sulla guida, dopo il turno del giocatore più anziano." : b.modo === "zargon" ? "Zargon dispone le carte e muove i mostri a fine round." : "La guida segue i turni e tiene i conti. Stanze, mostri e tesori li legge Zargon dal libretto."}</p>
        </div>
      </Pannello>
      <Pannello titolo="Mazzi sul tavolo" icona="evento">
        <Spunta v={b.moduli.mobilio} onCambia={mod("mobilio")} nota="Si cerca nei singoli mobili, con le loro tabelle">Mobilio</Spunta>
        <Spunta v={b.moduli.eventi} onCambia={mod("eventi")} nota="Un dado per round quando non ci sono mostri">Eventi del dungeon</Spunta>
        <Spunta v={b.moduli.artefatti} onCambia={mod("artefatti")} nota="Emporio in città e Cacciatore Astrale">Artefatti meravigliosi</Spunta>
        <Spunta v={b.moduli.abilita} onCambia={mod("abilita")} nota="Si imparano fra un'impresa e l'altra">Abilità eroiche</Spunta>
      </Pannello>
      <Pannello titolo="Dadi e aiuti" icona="dado">
        <Spunta v={p.opzioni.dadiFisici} onCambia={(dadiFisici) => agisci({ a: "opzioni", v: { dadiFisici } })} nota="Li tirate voi e toccate il risultato">Usiamo i dadi veri</Spunta>
        {b.modo === "solo" && <Spunta v={p.opzioni.passoSicuro} onCambia={(passoSicuro) => agisci({ a: "opzioni", v: { passoSicuro } })} nota="Più svelti: ogni dado movimento vale 4">Niente dadi movimento senza mostri</Spunta>}
        <Spunta v={p.opzioni.mappa} onCambia={(mappa) => agisci({ a: "opzioni", v: { mappa } })} nota="Ricorda carte, porte e mobili cercati">Teniamo la mappa nell'app</Spunta>
      </Pannello>
    </div>
  );
}

function Gruppo({ p, b }: { p: Partita; b: Bozza }) {
  const lista = inGioco(p).filter((e) => e.stato === "attivo");
  const d = difficoltaDi(p);
  const cambia = (id: string, v: Partial<Eroe>) => agisci({ a: "eroe", id, v });
  const prese = (io: string) => lista.filter((e) => e.id !== io).flatMap((e) => e.scuole);
  const inversa = (e: Eroe, s: Scuola) => {
    const max = classe(e).scuole;
    const nuove = e.scuole.includes(s) ? e.scuole.filter((x) => x !== s) : [...e.scuole, s].slice(-max);
    // L'elfo sceglie una scuola: il mago prende ciò che resta.
    const mago = lista.find((x) => x.classe === "mago");
    const altre = SCUOLE.map((x) => x.id).filter((x) => !nuove.includes(x));
    agisci({ a: "scuole", id: e.id, scuole: nuove }, ...(e.classe === "elfo" && mago ? [{ a: "scuole" as const, id: mago.id, scuole: altre }] : []));
  };
  return (
    <>
      <div className="schede">
        {lista.map((e) => (
          <Pannello key={e.id} oro={b.primo === e.id}>
            <div className="schedina"><Img da="ritratti" n={e.ritratto} s={40} />
              <div>
                <Campo nome={classe(e).nome} v={e.nome} onCambia={(nome) => cambia(e.id, { nome: nome.trim() || classe(e).nome })} />
                <p className="tenue">Corpo {e.bpMax}, Mente {e.mpMax}{e.fama ? `, Fama ${e.fama}` : ""}{e.oro ? `, ${e.oro} monete` : ""}</p>
              </div>
            </div>
            <div className="pila stretta sotto">
              <div className="giocatori" role="group" aria-label={`Chi gioca ${e.nome}`}><span>Giocatore</span>{[1, 2, 3, 4, 5].map((n) => <Tasto key={n} piccolo premuto={e.giocatore === n} title={`Giocatore ${n}`} onClick={() => cambia(e.id, { giocatore: n })}><span className={`pedina p${n}`} /></Tasto>)}</div>
              {classe(e).scuole > 0 && (
                <div className="riga stretta" role="group" aria-label={`Incantesimi di ${e.nome}`}><strong>{classe(e).scuole === 1 ? "Una scuola" : `${classe(e).scuole} scuole`}</strong>
                  {SCUOLE.map((s) => <Tasto key={s.id} piccolo icona={s.id} title={s.nome} premuto={e.scuole.includes(s.id)} disabled={!e.scuole.includes(s.id) && prese(e.id).includes(s.id) && e.classe !== "elfo"} onClick={() => inversa(e, s.id)} />)}
                </div>
              )}
              <div className="riga stretta">
                <Tasto piccolo premuto={b.primo === e.id} onClick={() => imposta({ primo: e.id })}>Comincia</Tasto>
                {b.modo === "solo" && <Tasto piccolo premuto={b.anziano === e.id} onClick={() => imposta({ anziano: e.id })}>Più anziano</Tasto>}
                {lista.length > 1 && <Tasto piccolo tono="piatto" icona="no" title={`Togli ${e.nome}`} onClick={() => agisci(p.cronaca.length ? { a: "eroe", id: e.id, v: { stato: "ritirato" } } : { a: "eroe-togli", id: e.id })} />}
              </div>
            </div>
          </Pannello>
        ))}
      </div>
      <Pannello titolo="Ordine di gioco" icona="turno">
        <div className="pila stretta">
          <p>{ordineDa(lista.map((e) => e.id), b.primo).map((id) => lista.find((e) => e.id === id)?.nome).join(", poi ")}. Chi comincia ha la cornice d'oro.</p>
          {b.modo === "solo" && <p className="tenue">I mostri agiscono dopo l'ultimo eroe del giocatore più anziano{lista.length ? `: dopo ${ultimoDellAnziano(p, b, lista)}` : ""}.</p>}
          {d.righe.length > 0 && <p className="tenue">Fama media {famaMedia(lista.map((e) => e.fama))}: {d.righe.join(" ")}</p>}
          <div className="riga"><Tasto icona="passi" onClick={() => imposta({ primo: lista[Math.floor(casuale() * lista.length)]!.id })}>Sorteggia chi comincia</Tasto>
            {lista.some((e) => e.giocatore !== 1) && <Tasto onClick={() => agisci(...lista.map((e) => ({ a: "eroe" as const, id: e.id, v: { giocatore: 1 } })))}>Gioco da solo</Tasto>}</div>
        </div>
      </Pannello>
      {lista.length < 6 && <Pannello titolo="Aggiungi un eroe" icona="piu"><div className="catalogo">{CLASSI.map((c) => <button key={c.id} type="button" onClick={() => agisci({ a: "eroe-nuovo", classe: c.id })}><Img da="ritratti" n={c.ritratto} s={40} /><span>{c.nome}</span></button>)}</div></Pannello>}
    </>
  );
}
function ultimoDellAnziano(p: Partita, b: Bozza, lista: Eroe[]) {
  const ordine = ordineDa(lista.map((e) => e.id), b.primo);
  const k = dopoChi({ ...p, impresa: { modo: b.modo, ordine, anziano: b.anziano } } as Partita);
  return lista.find((e) => e.id === ordine[k])?.nome;
}

const STILI: { v: Stile; t: string }[] = [{ v: "mischia", t: "Mischia" }, { v: "distanza", t: "Distanza" }, { v: "magia", t: "Magia" }];
function CampagnaNuova({ b }: { b: Bozza }) {
  const s = b.signore;
  const cambia = (v: Partial<Bozza["signore"]>) => imposta({ signore: v });
  return (
    <div className="schede">
      <Pannello titolo="Il Signore del Male" icona="corona">
        <div className="pila stretta"><p className="tenue">Pescate una carta Signore del Male e copiatela qui: servirà per la caccia finale.</p>
          <Campo nome="Nome" v={s.nome} onCambia={(nome) => cambia({ nome })} segnaposto="Dalla carta" />
          <Passo icona="passi" nome="Movimento" v={s.mv} max={15} onCambia={(mv) => cambia({ mv })} />
          <Passo icona="attacco" nome="Attacco" v={s.ad} max={15} onCambia={(ad) => cambia({ ad })} />
          <Passo icona="difesa" nome="Difesa" v={s.dd} max={15} onCambia={(dd) => cambia({ dd })} />
          <Passo icona="corpo" nome="Corpo" v={s.bp} min={1} max={30} onCambia={(bp) => cambia({ bp })} />
          <Passo icona="mente" nome="Mente" v={s.mp} max={15} onCambia={(mp) => cambia({ mp })} />
          <Scelta nome="Come combatte" v={s.stile} voci={STILI} onCambia={(stile) => cambia({ stile })} />
          {s.stile === "magia" && <Passo icona="fuoco" nome="Incantesimi" v={s.incantesimi} max={9} onCambia={(incantesimi) => cambia({ incantesimi })} />}
          <Campo nome="Regole speciali" righe={2} v={s.nota} onCambia={(nota) => cambia({ nota })} />
        </div>
      </Pannello>
      <div className="pila">
        <Pannello titolo="Il suo piano" icona="diario">
          <div className="pila stretta">{b.piano && <p>{b.piano}.</p>}
            <Tiro n={2} singoli testo={b.piano ? "Ritira 2 dadi" : "Tira 2 dadi"} tono={b.piano ? "" : "oro"} onFatto={({ v }) => imposta({ dadiPiano: [v[0]!, v[1]!], piano: pianoDelMale(v[0]!, v[1]!) })} />
            {b.dadiPiano && <Facce f={b.dadiPiano} />}</div>
        </Pannello>
        <Pannello titolo="Quante imprese" icona="campagna">
          <div className="pila stretta"><p>{b.totale ? `${b.totale} imprese per sventare il piano.` : "Un dado diviso due, più 6: da 7 a 9 imprese."}</p>
            <Tiro testo={b.totale ? "Ritira" : "Tira un dado"} tono={b.totale ? "" : "oro"} onFatto={({ somma }) => imposta({ totale: durataCampagna(somma) })} /></div>
        </Pannello>
      </div>
    </div>
  );
}

function Impresa({ p, b }: { p: Partita; b: Bozza }) {
  const m = b.missione;
  const cambia = (v: Partial<Bozza["missione"]>) => imposta({ missione: v });
  const infinito = b.modo !== "libretto";
  return (
    <div className="schede">
      <Pannello titolo={b.tipo === "caccia" ? "La caccia" : "L'impresa"} icona="mappa">
        <div className="pila stretta">
          <p className="tenue">{b.tipo === "caccia" ? "Usate la carta impresa del Signore Misterioso: al suo posto c'è l'ultimo Signore del Male." : infinito ? "Pescate una carta Impresa. Bastano poche parole: vi restano sott'occhio per tutta la partita." : "Scrivete quale impresa del libretto giocate."}</p>
          <Campo nome="Titolo" v={m.titolo} onCambia={(titolo) => cambia({ titolo })} />
          <Campo nome="Obiettivo" righe={2} v={m.obiettivo} onCambia={(obiettivo) => cambia({ obiettivo })} />
          <Campo nome="Ricompensa" v={m.ricompensa} onCambia={(ricompensa) => cambia({ ricompensa })} />
        </div>
      </Pannello>
      {infinito && <Pannello titolo="La missione secondaria" icona="indizio">
        <div className="pila stretta">
          <p className="tenue">Pescate anche una Missione secondaria. Nasce da dicerie: potrebbe rivelarsi falsa.</p>
          <Campo nome="Titolo" v={m.secondaria} onCambia={(secondaria) => cambia({ secondaria })} />
          <Campo nome="Da ricordare" righe={2} v={m.notaSecondaria} onCambia={(notaSecondaria) => cambia({ notaSecondaria })} />
        </div>
      </Pannello>}
      {p.campagna && b.tipo !== "caccia" && <Pannello titolo="Campagna" icona="campagna"><p>Impresa {p.campagna.fatte + 1} di {p.campagna.totale}, contro {minuscolo(p.campagna.signore.nome)}. {p.campagna.piano && `Il piano: ${p.campagna.piano.toLowerCase()}.`}</p></Pannello>}
    </div>
  );
}

const Riga = ({ n, children }: { n: number; children: ReactNode }) => <li><b>{n}</b><div className="pila stretta">{children}</div></li>;
function Mazzo({ p, b }: { p: Partita; b: Bozza }) {
  const c = contoMazzo(p, b);
  const teschio = (k: "centro" | "a" | "b") => (v: boolean) => imposta({ teschi: { ...b.teschi, [k]: v }, stanze: Object.fromEntries(STANZE.map((s) => [s, stanzaVuota()])), porte: [] });
  const dado = (k: "centro" | "a" | "b", nome: string, si: string) => (b.teschi[k] == null ? <Tiro tipo="combattimento" testo={nome} tono="" onFatto={({ f }) => teschio(k)(f[0] === "teschio")} /> : <p className="ritiro"><Icona n={b.teschi[k] ? "mostro" : "no"} /><span>{nome}: {b.teschi[k] ? si : "niente carte"}.</span><button type="button" className="filo" onClick={() => imposta({ teschi: { ...b.teschi, [k]: null } })}>Ritira</button></p>);
  return (
    <section className="carta">
      <h2>Il mazzo del dungeon, per {c.eroi} {c.eroi === 1 ? "eroe" : "eroi"}{c.eroi !== inGioco(p).filter((e) => e.stato === "attivo").length ? " (uno in più per la Fama)" : ""}</h2>
      <ol className="numeri">
        <Riga n={1}><p>Mettete da parte le 4 carte Indizio. Mescolate le altre carte Dungeon e contatene {c.base}.</p></Riga>
        <Riga n={2}>{b.extra == null ? <Tiro testo="Quante in più? Tira un dado" onFatto={({ somma }) => imposta({ extra: somma })} /> : <p className="ritiro"><Facce f={[b.extra]} /><span>{b.extra === 1 ? "Aggiungetene un'altra" : `Aggiungetene altre ${b.extra}`}, poi i 4 indizi. Mescolate: <strong>{c.totale} carte</strong>.</span><button type="button" className="filo" onClick={() => imposta({ extra: null })}>Ritira</button></p>}</Riga>
        <Riga n={3}><p>Il più anziano tira per le stanze speciali. Con un teschio ricevono carte coperte.</p>{dado("centro", "Sala centrale", `${c.eroi} carte`)}{dado("a", "Prima stanza piccola", "1 carta")}{dado("b", "Seconda stanza piccola", "1 carta")}</Riga>
        <Riga n={4}><p>{c.altre == null ? "Le carte restanti" : <>Restano <strong>{c.altre} carte</strong>: vanno</>} coperte nelle stanze che preferite, al massimo {c.perStanza} per stanza, mai nella sala centrale né nelle due piccole. Le stanze senza carte sono pietra.</p></Riga>
        {!p.opzioni.mappa && <Riga n={5}><p>Scegliete una stanza senza carte come partenza: eroi, scale e due porte chiuse, verso stanze con carte o verso il corridoio.</p></Riga>}
      </ol>
    </section>
  );
}

function Disposizione({ p, b }: { p: Partita; b: Bozza }) {
  const c = contoMazzo(p, b);
  const [modo, setModo] = useState<"carte" | "partenza">("carte");
  const m = statoMappa(b.stanze);
  const porte = porteIniziali(b.stanze);
  const speciali = new Set(["K", "M", "N"]);
  const distribuisci = () => { const stanze = disponi(p, b, casuale); const q = porteIniziali(stanze); imposta({ stanze, porte: [...q.filter((x) => x !== "corridoio").slice(0, 1), "corridoio", ...q.filter((x) => x !== "corridoio").slice(1)].filter((x) => q.includes(x)).slice(0, 2) }); };
  const tocca = (s: string) => {
    const st = b.stanze[s]!;
    const stanze = { ...b.stanze };
    if (modo === "partenza") {
      if (m.partenza) stanze[m.partenza] = stanzaVuota();
      stanze[s] = { ...stanzaVuota(), stato: "partenza" };
      setModo("carte");
      return imposta({ stanze, porte: [] });
    }
    if (st.stato === "partenza") return;
    const max = s === "K" ? c.eroi : speciali.has(s) ? 1 : c.perStanza;
    const n = (st.carte + 1) % (max + 1);
    stanze[s] = { ...stanzaVuota(), stato: n ? "coperta" : "pietra", carte: n };
    imposta({ stanze, porte: b.porte.filter((x) => x !== s) });
  };
  const resto = c.totale == null ? null : c.totale - m.carte;
  return (
    <>
      <Pannello titolo="Dove vanno le carte" icona="mappa">
        <div className="pila">
          <div className="riga"><Tasto tono={m.carte ? "" : "oro"} icona="dado" disabled={c.totale == null} onClick={distribuisci}>{m.carte ? "Ridistribuisci" : "Distribuisci tu"}</Tasto><Tasto premuto={modo === "partenza"} icona="passi" onClick={() => setModo(modo === "partenza" ? "carte" : "partenza")}>{m.partenza ? "Cambia partenza" : "Scegli la partenza"}</Tasto></div>
          {c.totale == null && <p className="tenue">Prima tirate il dado del mazzo, nella tappa precedente.</p>}
          <p aria-live="polite">{modo === "partenza" ? "Toccate la stanza da cui si parte." : `Toccate una stanza per aggiungere una carta, fino a ${c.perStanza}; ancora un tocco e si svuota.`} {resto != null && (resto > 0 ? `Restano ${resto} carte.` : resto === 0 ? "Carte tutte in campo." : `${-resto} carte di troppo.`)}</p>
          <Tabellone stanze={b.stanze} onScegli={tocca} />
        </div>
      </Pannello>
      {m.partenza && <Pannello titolo="Le due porte della partenza" icona="porta">
        <p className="tenue">{nomeStanza(m.partenza).replace(/^l/, "L")}: eroi, scale e due porte chiuse, verso stanze accanto con carte o verso il corridoio.</p>
        <div className="riga stretta">{porte.map((x) => <Tasto key={x} piccolo icona={x === "corridoio" ? "corridoio" : "porta"} premuto={b.porte.includes(x)} disabled={!b.porte.includes(x) && b.porte.length >= 2} onClick={() => imposta({ porte: b.porte.includes(x) ? b.porte.filter((y) => y !== x) : [...b.porte, x] })}>{x === "corridoio" ? "Corridoio" : `Stanza ${numeroStanza(x)}`}</Tasto>)}</div>
        {porte.length === 0 && <p>Questa stanza non ha accanto né carte né corridoio: scegliete un'altra partenza.</p>}
      </Pannello>}
    </>
  );
}
