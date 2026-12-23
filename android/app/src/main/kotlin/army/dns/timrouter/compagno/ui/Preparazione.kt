package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

private enum class Tappe(val nome: String) { gioco("Gioco"), compagnia("Compagnia"), campagna("Campagna"), impresa("Impresa"), mazzo("Mazzo"), tabellone("Tabellone") }

@Composable fun Preparazione(p: Partita, b: Bozza) {
  val g = LocalNegozio.current
  val f = LocalForma.current
  fun imposta(v: (Bozza) -> Bozza) = g.agisci(Azione.CambiaBozza(v))
  val infinito = b.modo != Modo.libretto
  val tappe = listOfNotNull(Tappe.gioco, Tappe.compagnia, Tappe.campagna.takeIf { b.tipo == TipoBozza.campagna }, Tappe.impresa, Tappe.mazzo.takeIf { infinito }, Tappe.tabellone.takeIf { infinito && p.opzioni.mappa })
  val k = minOf(b.passo, tappe.size - 1)
  val vivi = attivi(p)
  val manca = if (tappe[k] != Tappe.compagnia) null else if (vivi.isEmpty()) "Serve almeno un eroe." else magiaMancante(vivi)
  val contenuto: @Composable () -> Unit = { tappe.forEachIndexed { n, x -> Tasto(x.nome, piccolo = f.largo, stretto = true, premuto = n == k) { imposta { it.copy(passo = n) } } } }
  if (f.largo) Fila(vano = 2) { contenuto() } else Colonne(minimo = 64, vano = 2, contenuto = contenuto)
  key(tappe[k]) {
    when (tappe[k]) {
      Tappe.gioco -> Gioco(p, b, ::imposta)
      Tappe.compagnia -> Gruppo(p, b, ::imposta)
      Tappe.campagna -> CampagnaNuova(b, ::imposta)
      Tappe.impresa -> ImpresaNuova(p, b, ::imposta)
      Tappe.mazzo -> Mazzo(p, b, ::imposta)
      Tappe.tabellone -> Disposizione(p, b, ::imposta)
    }
  }
  if (manca != null) Striscia(manca)
  val daCitta = p.cronaca.isNotEmpty() || p.campagna != null
  Riga(Modifier.fillMaxWidth()) {
    Tasto(if (k > 0) "Indietro" else if (daCitta) "Torna in città" else "Esci") { if (k > 0) imposta { it.copy(passo = k - 1) } else if (daCitta) g.agisci(Azione.LasciaBozza) else g.chiudi() }
    Spacer(Modifier.weight(1f))
    if (k == tappe.size - 1) Tasto("Si entra nel dungeon", icona = "porta", tinta = Tinta.oro, acceso = vivi.isNotEmpty()) { g.agisci(Azione.Entra) }
    else Tasto("Avanti: ${tappe[k + 1].nome}", tinta = Tinta.oro, acceso = manca == null) { imposta { it.copy(passo = k + 1) } }
  }
}

private fun magiaMancante(vivi: List<Eroe>) = vivi.firstOrNull { classe(it).scuole > 0 && it.scuole.size < minOf(classe(it).scuole, SCUOLE.size) }?.let { "${it.nome} deve ancora scegliere gli incantesimi." }
private typealias Imposta = ((Bozza) -> Bozza) -> Unit

@Composable private fun Gioco(p: Partita, b: Bozza, imposta: Imposta) {
  val g = LocalNegozio.current
  fun opzioni(v: (Opzioni) -> Opzioni) = g.agisci(Azione.CambiaOpzioni(v))
  val libretto = b.modo == Modo.libretto
  Schede {
    Pannello("Come si gioca", "libro", vano = 7) {
      if (!libretto) Scelta("Chi muove i mostri", b.modo, listOf(Opzione(Modo.solo, "Il gruppo", "Senza Zargon"), Opzione(Modo.zargon, "Zargon", "Un giocatore"))) { v -> imposta { it.copy(modo = v) } }
      Scelta("Quale dungeon", libretto, listOf(Opzione(false, "Infinito", "Mazzo AxianQuest"), Opzione(true, "Libretto", "Imprese ufficiali"))) { v -> if (v != libretto) imposta { it.copy(modo = if (v) Modo.libretto else Modo.solo) } }
      Tenue(when (b.modo) {
        Modo.solo -> "I mostri seguono un copione scritto sulla guida, dopo il turno del giocatore più anziano."
        Modo.zargon -> "Zargon dispone le carte e muove i mostri a fine round."
        Modo.libretto -> "La guida segue i turni e tiene i conti. Stanze, mostri e tesori li legge Zargon dal libretto."
      })
    }
    Pannello("Mazzi sul tavolo", "evento") {
      val m = b.moduli
      Spunta("Mobilio", m.mobilio, "Si cerca nei singoli mobili, con le loro tabelle") { v -> imposta { it.copy(moduli = it.moduli.copy(mobilio = v)) } }
      Spunta("Eventi del dungeon", m.eventi, "Un dado per round quando non ci sono mostri") { v -> imposta { it.copy(moduli = it.moduli.copy(eventi = v)) } }
      Spunta("Artefatti meravigliosi", m.artefatti, "Emporio in città e Cacciatore Astrale") { v -> imposta { it.copy(moduli = it.moduli.copy(artefatti = v)) } }
      Spunta("Abilità eroiche", m.abilita, "Si imparano fra un'impresa e l'altra") { v -> imposta { it.copy(moduli = it.moduli.copy(abilita = v)) } }
    }
    Pannello("Dadi e aiuti", "dado") {
      Spunta("Usiamo i dadi veri", p.opzioni.dadiFisici, "Li tirate voi e toccate il risultato") { v -> opzioni { it.copy(dadiFisici = v) } }
      if (b.modo == Modo.solo) Spunta("Niente dadi movimento senza mostri", p.opzioni.passoSicuro, "Più svelti: ogni dado movimento vale 4") { v -> opzioni { it.copy(passoSicuro = v) } }
      Spunta("Teniamo la mappa nell'app", p.opzioni.mappa, "Ricorda carte, porte e mobili cercati") { v -> opzioni { it.copy(mappa = v) } }
    }
  }
}

@Composable private fun Gruppo(p: Partita, b: Bozza, imposta: Imposta) {
  val g = LocalNegozio.current
  val lista = attivi(p)
  val d = difficoltaDi(p)
  fun inversa(e: Eroe, s: Scuola) {
    val nuove = if (s in e.scuole) e.scuole - s else (e.scuole + s).takeLast(classe(e).scuole)
    // L'elfo sceglie una scuola: il mago prende ciò che resta.
    val mago = if (e.classe == "elfo") lista.firstOrNull { it.classe == "mago" } else null
    g.agisci(*listOfNotNull(Azione.CambiaScuole(e.id, nuove), mago?.let { m -> Azione.CambiaScuole(m.id, SCUOLE.map { it.id }.filter { it !in nuove }) }).toTypedArray())
  }
  Schede {
    for (e in lista) key(e.id) {
      Pannello(oro = b.primo == e.id, vano = 5) {
        Row(Modifier.fillMaxWidth(), vano(5)) {
          Disegno("ritratti/${e.ritratto}-40", fondo = "nicchia-40")
          Column(Modifier.weight(1f), vano(4)) {
            Campo(classe(e).nome, e.nome) { v -> g.agisci(Azione.CambiaEroe(e.id) { it.copy(nome = v.trim().ifEmpty { classe(it).nome }) }) }
            Tenue("Corpo ${e.bpMax}, Mente ${e.mpMax}${if (e.fama > 0) ", Fama ${e.fama}" else ""}${if (e.oro > 0) ", ${e.oro} monete" else ""}")
          }
        }
        Fila(vano = 2) {
          Secco("Giocatore", Modifier.padding(end = 3.dp))
          for (n in 1..5) TastoPedina(n, e.giocatore == n, "Giocatore $n per ${e.nome}") { g.agisci(Azione.CambiaEroe(e.id) { it.copy(giocatore = n) }) }
        }
        val quante = classe(e).scuole
        if (quante > 0) Fila {
          Secco(if (quante == 1) "Una scuola" else "$quante scuole")
          for (s in SCUOLE) {
            val presa = s.id in e.scuole
            Tasto(icona = s.id.name, piccolo = true, titolo = "${s.nome} per ${e.nome}", premuto = presa, acceso = presa || e.classe == "elfo" || lista.none { it.id != e.id && s.id in it.scuole }) { inversa(e, s.id) }
          }
        }
        Fila {
          Tasto("Comincia", piccolo = true, premuto = b.primo == e.id) { imposta { it.copy(primo = e.id) } }
          if (b.modo == Modo.solo) Tasto("Più anziano", piccolo = true, premuto = b.anziano == e.id) { imposta { it.copy(anziano = e.id) } }
          if (lista.size > 1) Tasto(icona = "no", piccolo = true, tinta = Tinta.piatto, titolo = "Togli ${e.nome}") { g.agisci(if (p.cronaca.isNotEmpty()) Azione.CambiaEroe(e.id) { it.copy(stato = StatoEroe.ritirato) } else Azione.EroeTogli(e.id)) }
        }
      }
    }
  }
  if (lista.isNotEmpty()) Pannello("Ordine di gioco", "turno", vano = 4) {
    val ordine = ordineDa(lista.map { it.id }, b.primo)
    fun nome(id: String?) = lista.firstOrNull { it.id == id }?.nome
    Testo("${ordine.joinToString(", poi ") { nome(it).orEmpty() }}. Chi comincia ha la cornice d'oro.")
    if (b.modo == Modo.solo) Tenue("I mostri agiscono dopo l'ultimo eroe del giocatore più anziano${nome(ordine.getOrNull(dopoChi(p.eroi, b.modo, ordine, b.anziano)))?.let { ": dopo $it" } ?: ""}.")
    if (d.righe.isNotEmpty()) Tenue("Fama media ${famaMedia(lista.map { it.fama })}: ${d.righe.joinToString(" ")}")
    Fila {
      Tasto("Sorteggia chi comincia", icona = "passi") { val x = lista[(casuale() * lista.size).toInt()].id; imposta { it.copy(primo = x) } }
      if (lista.any { it.giocatore != 1 }) Tasto("Gioco da solo") { g.agisci(*lista.map { e -> Azione.CambiaEroe(e.id) { it.copy(giocatore = 1) } }.toTypedArray()) }
    }
  }
  if (lista.size < 6) Pannello("Aggiungi un eroe", "piu") { Catalogo { for (c in CLASSI) Casella("ritratti/${c.ritratto}-40", c.nome) { g.agisci(Azione.EroeNuovo(c.id)) } } }
}

@Composable private fun CampagnaNuova(b: Bozza, imposta: Imposta) {
  val s = b.signore
  fun cambia(v: (Signore) -> Signore) = imposta { it.copy(signore = v(it.signore)) }
  Schede {
    Pannello("Il Signore del Male", "corona", vano = 4) {
      Tenue("Pescate una carta Signore del Male e copiatela qui: servirà per la caccia finale.")
      Campo("Nome", s.nome, segnaposto = "Dalla carta") { v -> cambia { it.copy(nome = v) } }
      Valori(ValoriBase(s.mv, s.ad, s.dd, s.bp, s.mp, s.stile, s.incantesimi, false), conNonMorto = false) { v -> cambia { it.copy(mv = v.mv, ad = v.ad, dd = v.dd, bp = v.bp, mp = v.mp, stile = v.stile, incantesimi = v.incantesimi) } }
      Campo("Regole speciali", s.nota, righe = 2) { v -> cambia { it.copy(nota = v) } }
    }
    Pila(vano = 6) {
      Pannello("Il suo piano", "diario", vano = 4) {
        val dadi = b.dadiPiano
        if (b.piano.isNotEmpty()) Testo("${b.piano}.")
        Tiro(if (b.piano.isEmpty()) "Tira 2 dadi" else "Ritira 2 dadi", n = 2, singoli = true, tinta = if (b.piano.isEmpty()) Tinta.oro else Tinta.base) { r -> imposta { it.copy(dadiPiano = r.v, piano = pianoDelMale(r.v[0], r.v[1])) } }
        if (dadi != null) Numeri(dadi)
      }
      Pannello("Quante imprese", "campagna", vano = 4) {
        Testo(b.totale?.let { "$it imprese per sventare il piano." } ?: "Un dado diviso due, più 6: da 7 a 9 imprese.")
        Tiro(if (b.totale == null) "Tira un dado" else "Ritira", tinta = if (b.totale == null) Tinta.oro else Tinta.base) { r -> imposta { it.copy(totale = durataCampagna(r.somma)) } }
      }
    }
  }
}

@Composable private fun ImpresaNuova(p: Partita, b: Bozza, imposta: Imposta) {
  val m = b.missione
  fun cambia(v: (Missione) -> Missione) = imposta { it.copy(missione = v(it.missione)) }
  val infinito = b.modo != Modo.libretto
  val caccia = b.tipo == TipoBozza.caccia
  Schede {
    Pannello(if (caccia) "La caccia" else "L'impresa", "mappa", vano = 4) {
      Tenue(if (caccia) "Usate la carta impresa del Signore Misterioso: al suo posto c'è l'ultimo Signore del Male." else if (infinito) "Pescate una carta Impresa. Bastano poche parole: vi restano sott'occhio per tutta la partita." else "Scrivete quale impresa del libretto giocate.")
      Campo("Titolo", m.titolo) { v -> cambia { it.copy(titolo = v) } }
      Campo("Obiettivo", m.obiettivo, righe = 2) { v -> cambia { it.copy(obiettivo = v) } }
      Campo("Ricompensa", m.ricompensa) { v -> cambia { it.copy(ricompensa = v) } }
    }
    if (infinito) Pannello("La missione secondaria", "indizio", vano = 4) {
      Tenue("Pescate anche una Missione secondaria. Nasce da dicerie: potrebbe rivelarsi falsa.")
      Campo("Titolo", m.secondaria) { v -> cambia { it.copy(secondaria = v) } }
      Campo("Da ricordare", m.notaSecondaria, righe = 2) { v -> cambia { it.copy(notaSecondaria = v) } }
    }
    val c = p.campagna
    if (c != null && !caccia) Pannello("Campagna", "campagna") { Testo("Impresa ${c.fatte + 1} di ${c.totale}, contro ${minuscolo(c.signore.nome)}.${if (c.piano.isNotEmpty()) " Il piano: ${c.piano.lowercase()}." else ""}") }
  }
}

@Composable private fun Mazzo(p: Partita, b: Bozza, imposta: Imposta) {
  val c = contoMazzo(p, b)
  Pergamena {
    Titolo2("Il mazzo del dungeon, per ${c.eroi} ${if (c.eroi == 1) "eroe" else "eroi"}${if (c.eroi != attivi(p).size) " (uno in più per la Fama)" else ""}")
    Column {
      Punto(1) { Testo("Mettete da parte le 4 carte Indizio. Mescolate le altre carte Dungeon e contatene ${c.base}.") }
      Punto(2) {
        val extra = b.extra
        if (extra == null) Tiro("Quante in più? Tira un dado") { r -> imposta { it.copy(extra = r.somma) } }
        else Riga(Modifier.fillMaxWidth()) {
          Numeri(listOf(extra))
          Testo(grassi("${if (extra == 1) "Aggiungetene un'altra" else "Aggiungetene altre $extra"}, poi i 4 indizi. Mescolate: *${c.totale} carte*."), Modifier.weight(1f))
          Filo("Ritira") { imposta { it.copy(extra = null) } }
        }
      }
      Punto(3) {
        Testo("Il più anziano tira per le stanze speciali. Con un teschio ricevono carte coperte.")
        Speciale("Sala centrale", "${c.eroi} carte", b.teschi.centro, imposta) { t, v -> t.copy(centro = v) }
        Speciale("Prima stanza piccola", "1 carta", b.teschi.a, imposta) { t, v -> t.copy(a = v) }
        Speciale("Seconda stanza piccola", "1 carta", b.teschi.b, imposta) { t, v -> t.copy(b = v) }
      }
      Punto(4) { Testo(grassi("${if (c.altre == null) "Le carte restanti" else "Restano *${c.altre} carte*: vanno"} coperte nelle stanze che preferite, al massimo ${c.perStanza} per stanza, mai nella sala centrale né nelle due piccole. Le stanze senza carte sono pietra.")) }
      if (!p.opzioni.mappa) Punto(5) { Testo("Scegliete una stanza senza carte come partenza: eroi, scale e due porte chiuse, verso stanze con carte o verso il corridoio.") }
    }
  }
}
@Composable private fun Speciale(nome: String, si: String, v: Boolean?, imposta: Imposta, metti: (Teschi, Boolean?) -> Teschi) = key(nome) {
  if (v == null) Tiro(nome, combattimento = true, tinta = Tinta.base) { r -> imposta { it.copy(teschi = metti(it.teschi, r.f.first() == Faccia.teschio), stanze = stanzeVuote(), porte = emptyList()) } }
  else Riga(Modifier.fillMaxWidth()) { Disegno("icone/${if (v) "mostro" else "no"}"); Testo("$nome: ${if (v) si else "niente carte"}.", Modifier.weight(1f)); Filo("Ritira") { imposta { it.copy(teschi = metti(it.teschi, null)) } } }
}

@Composable private fun Disposizione(p: Partita, b: Bozza, imposta: Imposta) {
  val c = contoMazzo(p, b)
  var partenza by remember { mutableStateOf(false) }
  val m = statoMappa(b.stanze)
  fun tocca(s: String) {
    val st = b.stanze.getValue(s)
    if (partenza) {
      partenza = false
      return imposta { x -> x.copy(stanze = x.stanze + listOfNotNull(m.partenza?.let { it to stanzaVuota() }) + (s to stanzaVuota().copy(stato = StatoStanza.partenza)), porte = emptyList()) }
    }
    if (st.stato == StatoStanza.partenza) return
    val max = if (s == CENTRALE) c.eroi else if (s in PICCOLE) 1 else c.perStanza
    val n = (st.carte + 1) % (max + 1)
    imposta { x -> x.copy(stanze = x.stanze + (s to stanzaVuota().copy(stato = if (n > 0) StatoStanza.coperta else StatoStanza.pietra, carte = n)), porte = x.porte - s) }
  }
  Pannello("Dove vanno le carte", "mappa", vano = 7) {
    Fila {
      Tasto(if (m.carte > 0) "Ridistribuisci" else "Distribuisci tu", icona = "dado", tinta = if (m.carte > 0) Tinta.base else Tinta.oro, acceso = c.totale != null) {
        val stanze = disponi(p, b) { casuale() }
        // Di solito una porta su una stanza e una sul corridoio.
        val q = porteIniziali(stanze)
        val vere = q - CORRIDOIO
        imposta { it.copy(stanze = stanze, porte = (vere.take(1) + CORRIDOIO + vere.drop(1)).filter { x -> x in q }.take(2)) }
      }
      Tasto(if (m.partenza != null) "Cambia partenza" else "Scegli la partenza", icona = "passi", premuto = partenza) { partenza = !partenza }
    }
    if (c.totale == null) Tenue("Prima tirate il dado del mazzo, nella tappa precedente.")
    val resto = c.totale?.let { it - m.carte }
    Testo((if (partenza) "Toccate la stanza da cui si parte." else "Toccate una stanza per aggiungere una carta, fino a ${c.perStanza}; ancora un tocco e si svuota.") + if (resto == null) "" else if (resto > 0) " Restano $resto carte." else if (resto == 0) " Carte tutte in campo." else " ${-resto} carte di troppo.")
    Tabellone(b.stanze, onScegli = ::tocca)
  }
  val porte = porteIniziali(b.stanze)
  m.partenza?.let { da ->
    Pannello("Le due porte della partenza", "porta", vano = 4) {
      Tenue("${titoloStanza(da)}: eroi, scale e due porte chiuse, verso stanze accanto con carte o verso il corridoio.")
      Fila { for (x in porte) Tasto(if (x == CORRIDOIO) "Corridoio" else "Stanza ${numeroStanza(x)}", icona = if (x == CORRIDOIO) "corridoio" else "porta", piccolo = true, premuto = x in b.porte, acceso = x in b.porte || b.porte.size < 2) { imposta { it.copy(porte = if (x in it.porte) it.porte - x else it.porte + x) } } }
      if (porte.isEmpty()) Testo("Questa stanza non ha accanto né carte né corridoio: scegliete un'altra partenza.")
    }
  }
}
