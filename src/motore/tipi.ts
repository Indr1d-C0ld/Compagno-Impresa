/** Tipi del motore. Nessuna dipendenza dall'interfaccia: lo stesso modello servirà all'app Android. */

export type Faccia = "teschio" | "bianco" | "nero";
export type Stile = "mischia" | "distanza" | "magia";
export type Scuola = "fuoco" | "acqua" | "terra" | "aria";
export type CosaMod = "ad" | "dd" | "mov";
export type Durata = "impresa" | "attacco" | "difesa" | "ferita";
export type Bersagli = "eroe" | "stanza" | "tutti" | "caso" | "scegli" | "stesso";

/** Un effetto di carta, mobile o pozione. I campi usati dipendono da `t`. */
export type Effetto = {
  t: string;
  v?: number;
  n?: number;
  id?: string;
  nome?: string;
  dado?: string;
  per?: number;
  cosa?: CosaMod | "bp" | "mp";
  durata?: Durata;
  chi?: Bersagli;
  mazzo?: "equipaggiamento" | "artefatti";
  bonus?: number | Record<string, number>;
  min?: number;
  mezzo?: number;
  ok?: Effetto;
  ko?: Effetto;
  sotto?: Effetto;
  sopra?: Effetto;
  serve?: number;
  dadi?: number;
  difesa?: boolean;
  evita?: Scuola | "qualsiasi";
  scuola?: Scuola;
  bp?: number;
  taglia?: number;
  tagliaDado?: string;
  carte?: number;
  dono?: string;
  domanda?: string;
  ripetibile?: boolean;
  soloSenzaZargon?: boolean;
  /** Racconto da mostrare sopra l'effetto, ed eroi già decisi: servono alle conseguenze di una prova. */
  testo?: string;
  su?: string[];
};

export type Esito = { da: number; a: number; testo: string; effetti?: Effetto[] };
export type Mobile = { id: string; nome: string; esiti?: Esito[]; assaggio?: string; invito?: string; soloAssaggio?: boolean };
export type Assaggio = { nome: string; dado: string; bonus?: Record<string, number>; ripetibile?: boolean; esiti: Esito[] };
export type Evento = { id: string; nome: string; en: string; nota: string; effetti?: Effetto[]; scelta?: boolean };

export type Requisiti = { bpMin?: number; bpMax?: number; mpMin?: number; magia?: boolean; scuola?: Scuola; disinnesca?: boolean };
export type Abilita = {
  id: string; nome: string; en: string; cat: "avventura" | "battaglia" | "sapienza"; req: Requisiti; nota: string; quando: string;
  mod?: { cosa: CosaMod; v: number }; modDifesa?: number; auto?: string; unaVolta?: boolean; effetti?: Effetto[]; max?: { bp?: number; mp?: number };
};

export type TipoOggetto = "arma" | "armatura" | "pozione" | "attrezzo" | "artefatto" | "tesoro" | "altro";
export type Articolo = {
  id: string; nome: string; tipo: TipoOggetto; costo?: number; dadi?: number; dd?: number; posto?: string; diagonale?: boolean; distanza?: boolean;
  lancio?: boolean; dueMani?: boolean; movMax?: number; vietato?: string[]; solo?: string[]; confermare?: boolean; nota?: string;
  controNonMorti?: number; mpMax?: number; effetti?: Effetto[]; valore?: number; artefatto?: boolean;
};
export type Oggetto = Omit<Articolo, "id" | "costo" | "confermare"> & { id: string; rif?: string; inUso?: boolean };

export type Carta = {
  id: string; nome: string; en: string; bersaglio: "mostro" | "eroe"; tipo: "danno" | "mod" | "cura" | "sonno" | "nota" | "attacco" | "vento" | "salta";
  danno?: number; dadi?: number; cura?: number; mod?: { cosa: CosaMod; v: number; durata: Durata }; nota: string; scuola: Scuola;
};

export type TipoMostro = {
  id: string; nome: string; mv: number; ad: number; dd: number; bp: number; mp: number; stile: Stile; incantesimi?: number; nonMorto?: boolean;
  confermare?: boolean; nota?: string;
};

export type Mod = { id: string; cosa: CosaMod; v: number; fonte: string; durata: Durata };
export type Cond = { id: string; nome: string };

export type Eroe = {
  id: string; classe: string; nome: string; giocatore: number; ritratto: string;
  bpMax: number; bp: number; mpMax: number; mp: number; dd: number;
  oro: number; fama: number; titolo: string;
  stato: "attivo" | "morente" | "caduto" | "ritirato";
  /** Dopo la caduta: l'equipaggiamento aspetta che qualcuno lo raccolga. */
  eredita?: boolean;
  scuole: Scuola[];
  magie: { id: string; usata: boolean }[];
  zaino: Oggetto[];
  abilita: { id: string; nome: string; nota: string; usata: boolean }[];
  /** Tomi trovati: ognuno insegna gratis un'abilità in città. */
  tomi: number;
  mods: Mod[];
  cond: Cond[];
  note: string;
  stat: { uccisioni: number; inflitte: number; subite: number; oro: number; imprese: number };
  /** Ha già imparato un'abilità in questa sosta. */
  imparato?: boolean;
};

export type Mostro = {
  id: string; tipo: string; nome: string; mv: number; ad: number; dd: number; bpMax: number; bp: number; mp: number; stile: Stile; incantesimi: number;
  nonMorto?: boolean; nota?: string; stanza?: string; agito: boolean; subito?: boolean; dorme?: boolean; salta?: boolean; signore?: boolean;
  taglia?: number; tagliaDado?: string;
};

export type ArredoStanza = { id: string; tipo: string; cercato: boolean; ancora?: boolean };
export type Stanza = {
  stato: "coperta" | "esplorata" | "partenza" | "pietra";
  carte: number;
  /** C'è già una porta nota che ci porta. */
  porta: boolean;
  /** Eroi che hanno già cercato tesori; con il mobilio basta una ricerca per tutti. */
  cercata: string[];
  arredi: ArredoStanza[];
};

export type Modo = "solo" | "zargon" | "libretto";
export type Moduli = { eventi: boolean; mobilio: boolean; artefatti: boolean; abilita: boolean };
export type Opzioni = {
  dadiFisici: boolean;
  dado: { teschi: number; bianchi: number; neri: number };
  /** Senza Zargon e senza mostri ogni dado movimento vale 4. */
  passoSicuro: boolean;
  mappa: boolean;
  astrale: boolean;
};

export type Missione = { titolo: string; obiettivo: string; ricompensa: string; secondaria: string; notaSecondaria: string; statoSecondaria: "aperta" | "vera" | "falsa" | "compiuta" };

export type Combattente = { tipo: "eroe" | "mostro" | "altro"; id: string; nome?: string; dadi?: number };
export type Duello = {
  att: Combattente; dif: Combattente | null; arma?: string; difesa: boolean;
  scelteA: Record<string, boolean>; scelteD: Record<string, boolean>; manA: number; manD: number;
  tiroA: Faccia[] | null; tiroD: Faccia[] | null;
  /** L'attacco vale come azione dell'eroe di turno. */
  consuma: boolean;
};

export type PortaCorridoio = { stanza: string | null; tiro: Faccia | null; errante: "" | "mostro" | "vuoto" };
export type Procedura =
  | { tipo: "stanza"; passo: number; stanza: string | null; trappole: number; mostri: number; porta: string | null }
  | { tipo: "corridoio"; passo: number; porte: PortaCorridoio[] }
  | { tipo: "mobile"; stanza: string | null; arredo: string | null; mobile: string; tiro: number | null; bonus: number; voci: Effetto[]; chiuse: number[] }
  | { tipo: "evento"; carta: string | null; daPescare: number; voci: Effetto[]; chiuse: number[] };

export type Voce = { n: number; round: number; testo: string; tono?: "male" | "bene" | "oro" | "passo" };

export type Epilogo = { esito: "successo" | "fallita" | "ritirata"; finale: boolean; famaData: boolean; ricompensa: number | null; premi: Record<string, number>; caccia: boolean };

export type Impresa = {
  modo: Modo; moduli: Moduli; caccia: boolean; round: number;
  ordine: string[]; anziano: string; turno: number; fase: "eroe" | "mostri" | "epilogo";
  mov: "da-fare" | "in-corso" | "fatto"; tiroMov: number[]; residuo: number; azione: boolean; doppio: boolean; vento: boolean; mosso: boolean;
  evento: { tiro: number | null; chiuso: boolean };
  soglia: number; cartePerEvento: number; carneficina: boolean; urlo: string | null;
  mostri: Mostro[]; uccisi: { nome: string; da: string | null }[]; scarti: string[];
  stanze: Record<string, Stanza>; porteCorridoio: number; indizi: number;
  missione: Missione; procedura: Procedura | null; duello: Duello | null;
  bottini: { id: string; eroe: string; dado: string; fonte: string }[];
  astrale: "no" | "tira" | "fatto"; signoreUcciso: string | null;
  mazzo: number; registro: Voce[]; epilogo: Epilogo | null;
};

export type Signore = { nome: string; mv: number; ad: number; dd: number; bp: number; mp: number; stile: Stile; incantesimi: number; nota: string };
export type Campagna = {
  signore: Signore; piano: string; totale: number; fatte: number; ritorni: number; caccia: "no" | "aperta" | "vinta" | "persa"; note: string[];
};

export type Bozza = {
  passo: number; tipo: "singola" | "campagna" | "prossima" | "caccia"; modo: Modo; moduli: Moduli;
  primo: string; anziano: string; dadiPiano: [number, number] | null; signore: Signore; piano: string; totale: number | null;
  missione: Missione; extra: number | null; teschi: { centro: boolean | null; a: boolean | null; b: boolean | null }; stanze: Record<string, Stanza>;
  /** Le due porte della stanza iniziale: lettera di stanza oppure "corridoio". */
  porte: string[];
};

export type Cronaca = { titolo: string; esito: Epilogo["esito"]; round: number; uccisi: number; caduti: string[]; indizi: number; registro: Voce[] };

export type Partita = {
  v: 2; id: string; nome: string; creata: number; aggiornata: number; seq: number;
  luogo: "preparazione" | "dungeon" | "citta";
  opzioni: Opzioni; eroi: Eroe[]; campagna: Campagna | null; bozza: Bozza | null; impresa: Impresa | null; cronaca: Cronaca[];
  /** Pezzi in vendita all'Emporio in questa sosta. */
  emporio: number | null;
};
