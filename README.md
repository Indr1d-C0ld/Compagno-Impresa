# Compagno d'Impresa

Un compagno da tavolo per **HeroQuest** (edizione Avalon Hill / Hasbro 2021) con i mazzi non ufficiali **AxianQuest**. Tiene turni, mostri, combattimenti, mobili, eventi, campagna e città; voi tenete miniature, carte e dadi.

![Quattro eroi davanti al portone del dungeon](docs/img/soglia.png)

L'aspetto è quello dei giochi di ruolo **MS-DOS in VGA**, sulla falsariga di Ultima VIII: 256 colori, pixel grossi e tutti uguali, pietra, bronzo e pergamena.

È pensata per **un solo dispositivo al centro del tavolo**. Funziona **senza rete**, non chiede account e non manda dati a nessuno. Esiste in due forme, con le stesse regole e la stessa grafica:

- **web**, da aprire o installare dal browser;
- **[Android](#app-android)**, nativa in Kotlin, per telefoni e tablet da Android 9 in su: l'APK è fra le [versioni pubblicate](https://github.com/Indr1d-C0ld/Compagno-Impresa/releases).

> **In English.** A tabletop companion for HeroQuest (2021 edition) with the fan-made AxianQuest decks: it runs turns, monsters without a Game Master, combat, furniture, events, campaigns and town. Web app and native Android app, fully offline, VGA-style pixel art. The interface is in Italian only.

Versione web: **<https://timrouter.dns.army/compagno/>**. Dal menu del browser, «Installa app» o «Aggiungi a schermata Home» la mette fra le altre app.

## Che cosa fa durante la partita

| | |
| --- | --- |
| **Guida al turno** | Una pergamena con la sola cosa da fare adesso: movimento, azione, ciò che è gratis, e a chi tocca dopo. |
| **Stanze e corridoi** | I passi del Dungeon Infinito nell'ordine giusto: carte, mostri e mobili, porta nuova, trappole, scarti. In corridoio, porte, blocchi e un tiro per ogni mostro errante. |
| **Mostri senza Zargon** | Un copione per ciascuno (mischia, distanza, magia), dopo il turno del giocatore più anziano. |
| **Combattimento** | Dadi già contati con armi, armature, abilità e malus; probabilità di colpire e di abbattere; ferite applicate con un tocco. |
| **Mobili ed eventi** | Le tabelle dei 23 mobili e i 46 eventi, con gli effetti già pronti da applicare agli eroi. |
| **Campagna** | Signore del Male e suo piano, da 7 a 9 imprese, Fama, difficoltà crescente, ricompense, caccia finale, ritiro. |
| **Città** | Armeria, 36 abilità eroiche con costi e limiti, Emporio Arcano, vendite. |
| **Dadi veri o dell'app** | Si sceglie una volta per tutte, oppure tiro per tiro. |
| **Annulla** | Ogni passo si annulla e si ripete, anche dopo aver chiuso l'app. Un tiro fatto resta fatto anche se il dispositivo si spegne. |

![La guida apre una stanza, passo per passo](docs/img/stanza.png)
![Il turno di un eroe](docs/img/turno.png)
![Combattimento fra Barbaro e Orco](docs/img/duello.png)
![Il turno dei mostri con il loro copione](docs/img/mostri.png)

### Sul telefono

| Titolo | Turno | Mostri | Regole | Mappa |
| --- | --- | --- | --- | --- |
| ![Titolo](docs/img/telefono-soglia.png) | ![Turno](docs/img/telefono-turno.png) | ![Mostri](docs/img/telefono-mostri.png) | ![Regole](docs/img/telefono-regole.png) | ![Mappa](docs/img/telefono-mappa.png) |

### Prima e dopo il dungeon

![Compagnia](docs/img/compagnia.png)
![Tabellone con le carte distribuite](docs/img/tabellone.png)
![In città](docs/img/citta.png)

## App Android

| Titolo | Turno | Combattimento | Mostri | Città |
| --- | --- | --- | --- | --- |
| ![Titolo](docs/img/android-telefono-soglia.png) | ![Turno](docs/img/android-telefono-turno.png) | ![Combattimento](docs/img/android-telefono-duello.png) | ![Mostri](docs/img/android-telefono-mostri.png) | ![Città](docs/img/android-telefono-citta.png) |

![Su tablet: compagnia, guida, mostri e tabellone insieme](docs/img/android-tavoletta-turno.png)
![Sul telefono in orizzontale](docs/img/android-sdraiato-stanza.png)

È scritta in Kotlin con Jetpack Compose, senza pagine web dentro. L'APK pesa circa 3 MB e **non chiede nessun permesso**, nemmeno quello di rete.

- **Si adatta allo schermo**: una colonna sul telefono, tre in orizzontale e su tablet. Lo schermo piccolo sdraiato nasconde la barra di stato.
- **Salva a ogni passo**: si riprende da dove si era, anche se il telefono si spegne. Annulla e ripeti funzionano anche dopo la riapertura.
- **Passa le partite al sito e viceversa**: «Esporta la partita» scrive lo stesso file `.impresa.json` che l'altra versione sa importare.
- **Se una schermata si rompe**, al riavvio propone di annullare l'ultimo passo, riprovare o esportare la partita.

Come si compila e come si prova: [Compilare l'app Android](#compilare-lapp-android).

## Tre modi di giocare

- **Il gruppo contro il dungeon**: mazzo del Dungeon Infinito, mostri mossi dall'app.
- **Con Zargon**: stesso mazzo, un giocatore muove i mostri a fine round.
- **Dal libretto**: imprese ufficiali; l'app tiene turni e conti, la mappa la legge Zargon.

Mobilio, Eventi, Artefatti e Abilità si accendono uno per uno, secondo i mazzi che avete.

## Avviarla

Serve Node.js 24 o successivo.

```bash
npm install
```
```bash
npm run dev
```

Poi aprite `http://127.0.0.1:5188`. Per la versione da pubblicare:

```bash
npm run build
```

`dist/` è un sito statico con percorsi relativi: va bene sotto qualunque cartella. Per installarla e usarla senza rete il sito deve essere servito in **HTTPS** (o da `localhost`).

| Comando | Che cosa fa |
| --- | --- |
| `npm test` | Prove del motore delle regole |
| `npm run typecheck` | Controllo dei tipi |
| `npm run arte` | Disegna le immagini mancanti (Python 3, NumPy, Pillow); `npm run arte -- tutto` le rifà tutte, `-- ritratti` o `-- orco` solo quelle |
| `python3 arte/caratteri.py` | Riscrive i caratteri bitmap (serve anche fontTools con Brotli) |
| `npm run foto` | Gioca una partita in Chromium e rifà le immagini di questo README (dopo la build) |
| `npm run controllo` | Gioca la stessa partita su sette schermi, dal telefono alla scrivania, e segnala errori, cose fuori dai bordi, bottoni troppo bassi e colori fuori tavolozza (dopo la build) |

## Compilare l'app Android

Servono JDK 21 e Android SDK con la piattaforma 37.0. I dati (`dati/`) e le immagini (`public/`) sono gli stessi del sito: Gradle li prende da lì durante la compilazione.

```bash
cd android && ./gradlew :app:assembleDebug
```

Per la versione da installare davvero, ridotta con R8 e firmata:

```bash
android/compila.sh
```

L'APK esce in `android/dist/`. La chiave di firma sta fuori dal progetto, in `~/.android/melchior-impresa/` o nella cartella indicata da `COMPAGNO_CHIAVE`: `impresa.p12` e un file `password`. **Va conservata**: senza, gli aggiornamenti non si installano sopra l'app già presente. Con `--prova` lo script firma con la chiave di debug, per l'emulatore.

| Comando | Che cosa fa |
| --- | --- |
| `./gradlew :motore:test` | Rigioca 48 partite registrate dal motore web, mossa per mossa, e pretende lo stesso stato campo per campo; più le prove su dati e salvataggi |
| `node android/prove/registra.mjs` | Registra di nuovo quelle partite, dopo una modifica alle regole |
| `android/prove/giro.sh SERIALE [ogni]` | Disegna nell'emulatore centinaia di situazioni in tutte le viste e dice quale si rompe |
| `node android/prove/foto.mjs SERIALE` | Rifà le immagini dell'app per questo README (dopo la build del sito) |

## Pubblicarla

La versione web sta su Balthasar, il server di casa, come sito statico in `/var/www/html/compagno`.

```bash
bash deploy/pubblica.sh
```

Esegue le prove, costruisce, copia e controlla che in linea ci sia proprio quella versione. Con `--prova` mostra soltanto che cosa cambierebbe. Chi ha già l'app vede l'avviso «C'è una versione nuova» quando la apre o ci torna, e la partita aperta resta dov'è.

La prima volta servono cartella e configurazione di Apache: `bash deploy/pubblica.sh --prepara` carica tutto in `~/Claude/balthasar-compagno`, poi su Balthasar si lancia `sudo bash ~/Claude/balthasar-compagno/installa.sh`.

[`deploy/apache-compagno.conf`](deploy/apache-compagno.conf) vieta all'app di caricare qualunque cosa da altri siti (Content-Security-Policy). `npm run controllo` prova la build sotto quella stessa regola; con `SITO=<indirizzo>` davanti prova invece un sito già pubblicato.

## Com'è fatta

```
dati/            regole, mostri, armi, incantesimi in JSON, riusabili fuori da qui
dati/carte/      riassunti dei mazzi AxianQuest, separati dal resto
src/motore/      le regole: funzioni pure, nessuna interfaccia, con le prove
src/deposito/    partite in IndexedDB, un passo per ogni mossa; esporta e importa
src/ui/          schermate React e stile
android/motore/  le stesse regole in Kotlin, senza nulla di Android
android/app/     l'app Android: schermate Compose, salvataggi, icona
android/prove/   partite registrate, giro delle schermate, immagini
arte/            il generatore della pixel art e dei caratteri
deploy/          pubblicazione su Balthasar e regole di Apache
docs/            le prove in Chromium e le immagini di questo README
public/          immagini, manifesto, service worker
```

- **Motore**: `riduci(partita, azione)` restituisce la partita successiva e non tocca quella di prima. Da qui vengono annulla, ripresa e prove.
- **Prove sullo schermo**: `docs/regia.mjs` recita una campagna dalla preparazione alla città; la usano sia le foto sia il controllo.
- **Due motori, un comportamento**: le regole si cambiano prima in `src/motore/`, poi in `android/motore/`. Le partite registrate dicono subito se i due non coincidono più.

### La grafica VGA

- **Tavolozza**: 16 scale da 16 toni nei livelli a 6 bit del convertitore VGA (`arte/tavolozza.py`). Vale per le immagini e per l'interfaccia: niente trasparenze né sfumature continue. Ciò che è spento si copre con un retino a scacchi.
- **Una griglia sola**: un pixel del disegno è sempre un numero intero di pixel veri, e testo, cornici e mappa stanno tutti lì sopra (`src/ui/griglia.ts`; nel foglio di stile 1rem = 10 pixel). In Opzioni si sceglie fra pixel fini, medi e grossi.
- **Immagini**: ritratti, mobili, icone, dadi e scena nascono da modelli 3D minimi resi a bassa risoluzione, come i prerenderizzati degli anni Novanta. Ogni misura è disegnata a parte e mai ridimensionata.
- **Titolo**: un quadro di 320×200, come il modo 13h; torce e luce del portone si muovono ruotando i colori della tavolozza.
- **Caratteri**: «Compagno» e «Compagno Voce» sono bitmap disegnati per questo progetto (`arte/caratteri.py`). I titoli gotici usano Jacquard 24 (SIL OFL).

## Regole: da dove vengono

| Argomento | Fonte |
| --- | --- |
| Turno, combattimento, ricerche, trappole | [Regolamento su RulesPal](https://rulespal.com/heroquest/rulebook) |
| Valori di mostri ed eroi 2021 | [Tabelle di C. Plemons](https://people.wku.edu/charles.plemons/heroquest.html) |
| Prezzi dell'armeria | [HeroScribe, edizione nordamericana](https://www.heroscribe.org/baloban/MainGame.htm) |
| Dungeon Infinito e campagna | [AxianQuest Infinite Dungeon](https://rulespal.com/axianquest-infinite-dungeon/rulebook) |
| Abilità, Eventi, Artefatti | RulesPal: [Heroic Skills](https://rulespal.com/axianquest-heroic-skills/rulebook), [Dungeon Events](https://rulespal.com/axianquest-dungeon-events/rulebook), [Wondrous Artifacts](https://rulespal.com/axianquest-wondrous-artifacts/rulebook) |
| Pianta del tabellone | [ModdingWiki](https://moddingwiki.shikadi.net/wiki/HeroQuest_Quest_Format) |

### Da confrontare con le vostre carte

Questi valori non hanno trovato una conferma sicura. Dove serve, l'app lo scrive accanto.

- Prezzi di **accetta** (200), **bracciali** (200) e **mantello di protezione** (350).
- Valori dello **Stregone del Terrore**.
- Dettagli di alcuni **incantesimi**.
- **Fontana**, risultato 10: manca nella tabella consultata.

I mostri si possono ritoccare in ogni momento, e una carta che non c'è si scrive a mano.

### Interpretazioni

- **Mente a zero e nessun mostro in campo**: un solo dado movimento, che vale 4.
- **Eventi**: un tiro per round, non uno per eroe.
- **Dado da combattimento**: 3 teschi, 2 scudi bianchi, 1 nero. Se il vostro è diverso si cambia in Opzioni.

## Diritti

Opera di appassionati, non ufficiale e senza scopo di lucro. **HeroQuest** è un marchio di Hasbro. **AxianQuest** è di Giuseppe Rotondo, [Axian Spice](https://axianspice.blogspot.com/p/heroquest.html): per giocare servono la scatola e i mazzi originali. Qui non ci sono scansioni né PDF; `dati/carte/` contiene riassunti brevi scritti per questo progetto.

Il codice e la grafica sono distribuiti con licenza **GPL-3.0-or-later**: vedi [LICENSE](LICENSE). Il carattere Jacquard 24 ha la sua, [SIL Open Font License](docs/licenze/Jacquard24-OFL.txt).
