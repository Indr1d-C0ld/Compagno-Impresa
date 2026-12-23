# Compagno d’Impresa · Analisi della base di partenza

20 dicembre 2026 · Analisi dei materiali locali e del codice. Verifica isolata delle funzioni del dado e della durata della campagna con Node. Nessuna prova interattiva dell’app in questa fase.

## Materiali e affidabilità

I materiali citati stanno in una cartella locale, `pre_assets/`, che non è pubblicata: i mazzi sono del loro autore.

| Fonte | Cosa possiamo ricavarne |
| --- | --- |
| AxianQuest, Dungeon Infiniti, inglese, p. 1 | Composizione del mazzo, tabellone, esplorazione senza master, trappole, mostri ed erranti |
| Stesso PDF, p. 2 | Piano del nemico, campagne da 7 a 9 successi, ricompense, caccia, ritorni, Fama e ritiro |
| AxianQuest Furniture Deck, russo, pp. 1–3 | Regole di ricerca, Mente a zero, alternativa al mazzo Artefatti e 23 voci di mobilio e ambientazione. Alcuni esiti rimandano ad altre tabelle o richiedono ulteriori tiri |
| Immagini | Confezioni e copertine. Non costituiscono un catalogo delle carte |
| Logica, stato, schermate | Prototipo italiano React e TypeScript con Zustand. Le regole inserite nel codice vanno distinte da quelle documentate |
| Schermate archiviate | Riferimento visivo della versione precedente su desktop e telefono |

Mancano il regolamento base dell’edizione giocata e i testi completi dei mazzi. Trattare come provvisori il tiro eventi su 5–6, il limite di tre abilità, prezzi, magie e statistiche di riferimento. Per ciascuna variante registrare fonte, condizione di attivazione, effetto e precedenza rispetto alle altre regole. Lasciare sempre disponibile la risoluzione manuale con le carte fisiche.

## Cosa recuperare

Il prototipo offre impresa singola e campagna, Dungeon Infiniti con o senza Zargon e avventure da libretto con Zargon. Contiene preparazione, guida al turno, registro, gestione di eroi e mostri, combattimento, città e riepilogo delle regole. La tabella del mazzo coincide con il PDF. La durata restituisce 7, 7, 8, 8, 9, 9 per i sei risultati. Il calcolo della Fama media arrotonda per eccesso e la funzione di difficoltà rappresenta le soglie cumulative.

## Correzioni prioritarie e prove di accettazione

1. **Dado di combattimento.** In logic.ts, rollCombat associa le sei facce a un teschio, due scudi bianchi e tre neri. La stessa funzione determina stanze speciali, erranti e combattimento. Per il dado classico impostare tre teschi, due scudi bianchi e uno nero. Rendere selezionabile un dado modificato. Verificare tutte le facce senza affidarsi a campionamenti casuali.
2. **Ordine dei turni.** In store.ts, beginQuest sposta il primo eroe in testa. Con A, B, C, D e C iniziale produce C, A, B, D. L’ordine circolare è C, D, A, B. Il PDF senza master colloca i mostri dopo il giocatore più anziano. Il codice li attiva a fine giro. Distinguere giocatori ed eroi, soprattutto in solitario.
3. **Corridoio.** Se tutte le stanze coperte sono raggiungibili, consentire zero porte e saltare blocchi e tiri. Con due porte e due teschi guidare due risoluzioni separate, inclusa la possibilità di non trovare mostri negli scarti.
4. **Mobilio.** Oggi la ricerca registra un nome. Collegare ogni pezzo alla stanza, rispettare le eccezioni dell’impresa e distinguere ricerca del mobile e della stanza. Tradurre le tabelle, gestire tiri concatenati e mostrare gli effetti prima di applicarli. Se manca il mazzo Artefatti, il PDF indica due carte equipaggiamento salvo eccezioni.
5. **Interazioni fra moduli.** Con mobilio attivo e Mente a zero il movimento usa un dado. Senza master e senza mostri il PDF suggerisce 4 per dado. Applicando entrambe le regole si ottiene 4, mentre il codice tira 1d6. Documentare questa interpretazione e consentire la scelta al tavolo.
6. **Ripresa affidabile.** Il salvataggio locale conserva una partita. Numero di porte e tiri intermedi vivono nei componenti. La navigazione indietro conserva fase, sottofase, turno e round, senza ripristinare tutti gli effetti. Provare chiusura e riapertura fra due tiri e annullamento di un danno già applicato.
7. **Campagna.** All’avvio dell’impresa successiva il codice riattiva tutti gli eroi non ritirati. Chiarire la regola di morte e recupero prima di automatizzarla. Provare fallimento senza avanzamento, Fama 6, ritiro a 7 con eccezione per la caccia e bonus cumulativo al ritorno dello stesso nemico.

## Prima versione da provare al tavolo

Assunzione di progetto da verificare con l’uso reale. Il tabellone e le carte restano fisici. Il tablet tiene il conto e guida le decisioni. Partire da Dungeon Infiniti senza Zargon, mantenendo le altre modalità disponibili nel progetto.

- **Preparazione.** Selezionare moduli e gruppo, assegnare gli eroi ai giocatori, indicare primo e più anziano, mostrare il conteggio delle carte ancora da distribuire.
- **Partita.** In orizzontale affiancare la prossima decisione al riepilogo di gruppo, mostri e indizi. In verticale tenere visibili eroe attivo, movimento residuo, azione e annullamento. Consentire dadi fisici o virtuali.
- **Esempio.** Un eroe apre una porta con tre passi residui. La guida conserva quei passi, accompagna la rivelazione delle carte, registra eventuali mostri e indizi, propone la porta successiva e risolve la trappola. Tornando al turno mostra i tre passi e lo stato dell’azione.
- **Continuità.** Separare regole e interfaccia. Salvare ogni decisione in IndexedDB con cronologia, più campagne, esportazione e ripristino. Preparare una PWA con risorse locali e provare il riavvio a freddo in modalità aereo. Valutare il pacchetto Android dopo la prova sul tablet.

La prima prova completa dovrebbe coprire preparazione, esplorazione, combattimento, ricerca di un mobile, interruzione, ripresa e ritorno in città. Misurare quante volte il gruppo deve fermarsi per correggere l’app o cercare un’informazione già registrata.

## Esito, 22 dicembre 2026

Le sette correzioni sono nel nuovo progetto, riscritto da capo accanto al prototipo, che resta intatto in `pre_assets/`.

| Punto | Com'è ora | Come è stato provato |
| --- | --- | --- |
| 1. Dado | 3 teschi, 2 bianchi, 1 nero; facce modificabili in Opzioni | Prova su tutte e sei le facce |
| 2. Turni | Ordine circolare; mostri dopo l'ultimo eroe del giocatore più anziano; con Zargon a fine round | Prove del motore |
| 3. Corridoio | Da zero a due porte, un tiro per ogni porta, scarti senza mostri previsti | Prove del motore e browser |
| 4. Mobilio | 23 mobili legati alla stanza, tiri concatenati, effetti mostrati prima di applicarli | Prove sui dati e browser |
| 5. Mente a zero | Un dado che vale 4 senza mostri; la regola del 4 si spegne in Opzioni | Prove del motore |
| 6. Ripresa | Ogni passo in IndexedDB, più partite, annulla e ripeti dopo la riapertura | Ricarica fra attacco e difesa; danno applicato, annullato e ripetuto; avvio a freddo con il server spento |
| 7. Campagna | I caduti restano caduti finché il gruppo non decide in città; fallimento, Fama, ritiro, caccia e ritorni | Prove del motore |

Regolamento base, prezzi, valori e testi dei moduli sono stati riscontrati in rete: fonti e punti ancora aperti nel [README](README.md). Edizione scelta: Avalon Hill / Hasbro 2021.

## Veste VGA, 23 dicembre 2026

Su richiesta, l'interfaccia è stata ridisegnata sulla falsariga dei giochi MS-DOS a 256 colori. Il motore delle regole non è cambiato.

| Prova | Esito |
| --- | --- |
| Prove del motore | 29 su 29 |
| Partita completa su sette schermi, da 360×740 a 1920×1080 | Nessun errore, niente fuori dai bordi |
| Colori sullo schermo, sei schermate per ciascun formato | Tutti nella tavolozza, al più 195 insieme |
| Riapertura con il server spento | L'app riparte, immagini e caratteri compresi |
| Movimento ridotto | Il quadro del titolo resta fermo |

Le prove girano in Chromium. Su Firefox e Safari non sono state fatte: lì qualche scritta centrata potrebbe cadere a mezzo pixel.

Manca la prova che conta di più: una serata al tavolo.

## Pubblicazione su Balthasar, 23 dicembre 2026

Sito statico in `/compagno/`, sul modello di ABISSO e Ground Zero.

- **Regole di sicurezza.** Tutte le app di Balthasar stanno sulla stessa origine, quindi una regola di Apache vieta a questa di caricare o contattare altro che i suoi file. Le prove girano sotto la stessa regola, letta dal file di Apache.
- **Nomi in comune.** Per lo stesso motivo le chiavi in `localStorage` ora cominciano con `compagno:`.
- **Avviso di aggiornamento.** Provando su un Apache vero è uscito un difetto: dopo una ricarica l'avviso «C'è una versione nuova» si vedeva 4 volte su 10, perché l'evento poteva partire prima che l'app fosse disegnata. Adesso è un valore che resta (`src/ui/versione.ts`): 10 su 10. L'app controlla anche quando torna in primo piano.
- **Prove.** `docs/regia.mjs` serve la build da sé, senza avviare Vite: parte subito anche a computer carico.

## App Android, 23 dicembre 2026

Riscritta in Kotlin e Compose, non impacchettata: motore, salvataggi e schermate sono nativi. Dati, immagini e caratteri sono quelli del sito.

| Prova | Esito |
| --- | --- |
| Confronto fra i due motori, partite registrate mossa per mossa | Stesso stato, campo per campo |
| Giro automatico delle schermate, telefono in verticale e in orizzontale | 525 e 720 schermate, nessun errore |
| Tocchi a caso sulla versione di rilascio, app bloccata sullo schermo | 1600 in verticale e 1600 in orizzontale, nessun errore |
| Partite fra sito e app | Il file dell'app si legge e si gioca con il motore del sito; quello con una partita del sito si importa nell'app; un file estraneo viene rifiutato |
| Annulla, ripeti, scheda dopo un errore, tasto Indietro | Funzionano |
| Formati guardati a occhio | Telefono piccolo, telefono in verticale e in orizzontale, tablet in orizzontale |

- **Scorrimento.** Misurando i fotogrammi è uscito un difetto: la barretta di scorrimento faceva ridisegnare tutto lo schermo, 71 ms a fotogramma sul filo principale appena installata l'app. Ora sta in un livello suo: 2 ms.
- **Stessa identità della 0.1.0.** Il prototipo web impacchettato del 20 dicembre aveva identificativo e chiave propri: l'app nativa li riprende e si installa sopra, provato. Le partite di quella versione non passano alla nuova.
- **Italiano.** «Dare la caccia a il Re delle ossa» è diventato «al Re», nel sito e nell'app.

Tutto questo è stato provato nell'emulatore. Mancano un telefono vero e, come per il sito, una serata al tavolo.
