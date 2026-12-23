import eroi from "../../dati/eroi.json" with { type: "json" };
import mostri from "../../dati/mostri.json" with { type: "json" };
import armeria from "../../dati/armeria.json" with { type: "json" };
import tesori from "../../dati/tesori.json" with { type: "json" };
import incantesimi from "../../dati/incantesimi.json" with { type: "json" };
import campagna from "../../dati/campagna.json" with { type: "json" };
import mobilio from "../../dati/carte/mobilio.json" with { type: "json" };
import assaggi from "../../dati/carte/assaggi.json" with { type: "json" };
import eventi from "../../dati/carte/eventi.json" with { type: "json" };
import abilita from "../../dati/carte/abilita.json" with { type: "json" };
import type { Abilita, Articolo, Assaggio, Carta, Evento, Mobile, Scuola, TipoMostro } from "./tipi.ts";

export type Classe = { id: string; nome: string; bp: number; mp: number; dd: number; arma: string; scuole: number; disinnesca?: boolean; ritratto: string };

export const CLASSI = eroi as Classe[];
export const MOSTRI = mostri as TipoMostro[];
export const ARMERIA = armeria as Articolo[];
export const POZIONI = tesori.pozioni.map((p) => ({ ...p, tipo: "pozione" })) as unknown as Articolo[];
export const ARTEFATTI = tesori.artefatti.map((a) => ({ ...a, artefatto: true })) as unknown as Articolo[];
export const SCUOLE = incantesimi.map((s) => ({ id: s.scuola as Scuola, nome: s.nome }));
export const CARTE_MAGIA = incantesimi.flatMap((s) => s.carte.map((c) => ({ ...c, scuola: s.scuola }))) as Carta[];
export const CAMPAGNA = campagna;
export const MOBILIO = mobilio as unknown as Mobile[];
export const ASSAGGI = assaggi as unknown as Record<string, Assaggio>;
export const EVENTI = eventi as unknown as Evento[];
export const ABILITA = abilita as unknown as Abilita[];

export const trova = <T extends { id: string }>(lista: T[], id: string | undefined | null) => lista.find((x) => x.id === id);

/** Condizioni che bloccano un eroe: `danno` è ciò che perde con 1-2 sul dado di inizio turno. */
export const CONDIZIONI: Record<string, { nome: string; testo: string; danno?: "bp" | "mp"; scudo?: boolean; intoccabile?: boolean; indifeso?: boolean }> = {
  specchio: { nome: "Nello specchio", testo: "A inizio turno un dado: 1-2 perde 1 Corpo e resta dentro, 3-4 salta il turno, 5-6 è libero.", danno: "bp" },
  vergine: { nome: "Nella vergine di ferro", testo: "A inizio turno un dado: 1-2 perde 1 Corpo e resta dentro, 3-4 salta il turno, 5-6 è libero.", danno: "bp" },
  letto: { nome: "Sonno incantato", testo: "A inizio turno un dado: 1-2 perde 1 Mente e dorme ancora, 3-4 salta il turno, 5-6 si sveglia.", danno: "mp" },
  stasi: { nome: "In stasi", testo: "Invulnerabile. A inizio turno un dado: 1-2 perde 1 Mente, 3-4 salta il turno, 5-6 è libero.", danno: "mp", intoccabile: true },
  dardo: { nome: "Addormentato dal dardo", testo: "Non si difende. A inizio turno un dado combattimento: si sveglia con uno scudo bianco.", scudo: true, indifeso: true },
  dominato: { nome: "Fuori controllo", testo: "Per questo turno lo guida Zargon. Senza Zargon, attacca o avvicina l'eroe più vicino." },
  fossa: { nome: "Nella fossa", testo: "Attacca e si difende con un dado in meno (minimo 1). Al prossimo turno può uscirne." },
};

/** Tabellone 26×19. Lettere = stanze, punto = corridoio. */
export const GRIGLIA = [
  "..........................",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".GGGGHHHHCCC..DDDEEEEFFFF.",
  ".GGGGHHHHCCC..DDDIIIIJJJJ.",
  ".GGGGHHHH........IIIIJJJJ.",
  ".GGGGHHHH.KKKKKK.IIIIJJJJ.",
  ".GGGGHHHH.KKKKKK.IIIIJJJJ.",
  "..........KKKKKK..........",
  ".LLLLMMNN.KKKKKK.OOOOPPPP.",
  ".LLLLMMNN.KKKKKK.OOOOPPPP.",
  ".LLLLMMNN........OOOOPPPP.",
  ".LLLLRRRRSSS..TTTTOOOPPPP.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  "..........................",
];

export const STANZE = [...new Set(GRIGLIA.join("").replaceAll(".", ""))].sort();
export const CENTRALE = "K";
export const PICCOLE = ["M", "N"] as const;

const cella = (x: number, y: number) => GRIGLIA[y]?.[x] ?? "";

/** Stanze che condividono una parete, e stanze che toccano un corridoio. */
export const VICINE: Record<string, string[]> = {};
export const SUL_CORRIDOIO = new Set<string>();
for (const s of STANZE) VICINE[s] = [];
GRIGLIA.forEach((riga, y) => {
  [...riga].forEach((s, x) => {
    if (s === ".") return;
    for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) {
      const v = cella(x + dx, y + dy);
      if (v === ".") SUL_CORRIDOIO.add(s);
      else if (v && v !== s && !VICINE[s]!.includes(v)) VICINE[s]!.push(v);
    }
  });
});
for (const s of STANZE) VICINE[s]!.sort();

/** Centro di ogni stanza, in caselle. */
export const CENTRI: Record<string, { x: number; y: number }> = Object.fromEntries(
  STANZE.map((s) => {
    let n = 0, sx = 0, sy = 0;
    GRIGLIA.forEach((riga, y) => [...riga].forEach((c, x) => { if (c === s) { n++; sx += x; sy += y; } }));
    return [s, { x: sx / n + 0.5, y: sy / n + 0.5 }];
  }),
);
/** Numero mostrato al tavolo, da 1 a 22 in ordine di lettura. */
export const numeroStanza = (s: string) => STANZE.indexOf(s) + 1;
export const nomeStanza = (s: string) => (s === CENTRALE ? "la sala centrale" : `la stanza ${numeroStanza(s)}`);
