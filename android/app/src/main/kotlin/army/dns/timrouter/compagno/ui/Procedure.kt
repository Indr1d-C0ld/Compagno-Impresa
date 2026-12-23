package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

@Composable private fun Righe(contenuto: @Composable ColumnScope.() -> Unit) = Column(content = contenuto)

@Composable fun Trappola(p: Partita, e: Eroe?) {
  val g = LocalNegozio.current
  var esito by remember { mutableStateOf<Faccia?>(null) }
  var dadi by remember { mutableIntStateOf(3) }
  val come = e?.let(::disinnesca)
  val piu = difficoltaDi(p).trappole
  Pila(vano = 4) {
    if (e != null && come != null) {
      val f = esito
      if (f != null) Riga(Modifier.fillMaxWidth()) {
        Facce(listOf(f))
        Testo(if (!disinnescoFallito(come, f)) "Disinnescata: scartate la carta." else "Scatta! Con ${f.nome} ${if (come == Disinnesco.nano) "il nano" else "chi usa gli attrezzi"} fallisce.", Modifier.weight(1f))
      } else Tiro("${e.nome} prova a disinnescarla", combattimento = true, icona = "attrezzi", tinta = Tinta.base) { esito = it.f.first() }
    } else if (e != null) Nota("${e.nome} non ha gli attrezzi: la trappola scatta.")
    Passo("Attacca con", dadi, 1, 9) { dadi = it }
    Tasto("Tira${if (piu > 0) " (+$piu Fama)" else ""}", icona = "trappola") { g.agisci(Azione.ApriDuello(nuovoDuello(Combattente(TipoCombattente.altro, "", "Trappola", dadi + piu)))) }
  }
}

@Composable fun ApriStanza(p: Partita, pr: Procedura.ApriStanza) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  fun cambia(v: Procedura?) = g.agisci(Azione.CambiaProcedura(v))
  var mostri by remember { mutableStateOf(false) }
  var mobili by remember { mutableStateOf(false) }
  val m = statoMappa(i.stanze)
  val infinito = i.modo != Modo.libretto
  if (pr.passo == 0) return Pergamena {
    Titolo2("Quale stanza si apre?")
    Tabellone(i.stanze, si = m.coperte.filter { i.stanze.getValue(it).porta }.ifEmpty { m.coperte }) { cambia(pr.copy(stanza = it, passo = 1)) }
    Fila { Tasto("Non è segnata sulla mappa") { cambia(pr.copy(passo = 1)) }; Tasto("Lascia perdere", icona = "annulla") { cambia(null) } }
  }
  val quale = pr.stanza
  val stanza = quale?.let(i.stanze::get)
  val dopo = if (quale != null) VICINE.getValue(quale).filter { i.stanze.getValue(it).stato == StatoStanza.coperta } else m.coperte.filter { !i.stanze.getValue(it).porta }
  val corridoio = quale == null || quale in SUL_CORRIDOIO
  val facolta = tuttoRaggiungibile(i) || m.coperte.all { it == quale || i.stanze.getValue(it).porta }
  Pergamena {
    Titolo2((if (quale != null) titoloStanza(quale) else "Si apre una stanza") + if (stanza != null && stanza.carte > 0) ": ${stanza.carte} ${if (stanza.carte == 1) "carta" else "carte"}" else "")
    Righe {
      var n = 0
      if (infinito) Punto(++n, "Leggete le carte") {
        Testo("Voltate tutte le carte della stanza." + if (stanza != null && stanza.arredi.isNotEmpty()) " Già segnati: ${stanza.arredi.mapNotNull { MOBILIO.trova(it.tipo)?.nome?.lowercase() }.joinToString()}." else "")
      }
      Punto(++n, "Mostri e mobili") {
        Nota(if (infinito) "Ovunque nella stanza, ma non davanti all'eroe. Se non c'è posto, i mobili vanno in una stanza coperta e i mostri nella stanza iniziale." else "Come indicato sulla mappa del libretto.")
        Fila {
          Tasto("Mostri${if (pr.mostri > 0) ": ${pr.mostri}" else ""}", icona = "mostro") { mostri = true }
          if (stanza != null) Tasto("Mobili${if (stanza.arredi.isNotEmpty()) ": ${stanza.arredi.size}" else ""}", icona = "tesoro") { mobili = true }
        }
      }
      if (infinito) Punto(++n, "Una porta nuova") {
        Testo(if (facolta) "Facoltativa: ogni stanza con carte è già raggiungibile." else "Una porta chiusa verso una stanza accanto con carte, o verso il corridoio.")
        Fila {
          for (s in dopo) Tasto("Stanza ${numeroStanza(s)}", piccolo = true, premuto = pr.porta == s) { cambia(pr.copy(porta = if (pr.porta == s) null else s)) }
          if (corridoio) Tasto("Corridoio", icona = "corridoio", piccolo = true, premuto = pr.porta == CORRIDOIO) { cambia(pr.copy(porta = if (pr.porta == CORRIDOIO) null else CORRIDOIO)) }
        }
      }
      Punto(++n, "Trappole") {
        Passo("Carte trappola", pr.trappole, max = 6, icona = "trappola") { cambia(pr.copy(trappole = it)) }
        if (pr.trappole > 0) key(pr.trappole) { Trappola(p, eroeDiTurno(p)) }
      }
      if (infinito) Punto(++n, "Indizi e scarti") {
        Passo("Indizi trovati", i.indizi, max = 4, icona = "indizio") { g.agisci(Azione.Indizi(it - i.indizi)) }
        Testo("Le altre carte vanno negli scarti, accanto al tabellone.")
      }
    }
    Tasto(if (infinito && pr.porta == null && !facolta) "Riprendete, senza porta nuova" else "Fatto, si riprende", Modifier.fillMaxWidth(), icona = "fiducia", tinta = Tinta.oro) { g.agisci(Azione.StanzaAperta) }
    Filo("Lascia perdere") { cambia(null) }
  }
  if (mostri) PescaMostro(p, titolo = "Che mostri ci sono?") { mostri = false }
  if (mobili && quale != null) SceltaMobile("Che mobili ci sono?", onChiudi = { mobili = false }) { g.agisci(Azione.ArredoMetti(quale, it)); mobili = false }
}

@Composable fun ApriCorridoio(p: Partita, pr: Procedura.ApriCorridoio) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  fun cambia(v: Procedura?) = g.agisci(Azione.CambiaProcedura(v))
  val m = statoMappa(i.stanze)
  var mostro by remember { mutableStateOf<Int?>(null) }
  val mappa = p.opzioni.mappa && m.coperte.isNotEmpty()
  val facolta = tuttoRaggiungibile(i)
  fun porta(n: Int, v: (PortaCorridoio) -> PortaCorridoio) = cambia(pr.copy(porte = pr.porte.mapIndexed { k, d -> if (k == n) v(d) else d }))
  val pronte = pr.porte.all { it.tiro != null && (it.tiro != Faccia.teschio || it.errante.isNotEmpty()) && (!mappa || it.stanza != null || m.senzaPorta.size < pr.porte.size) }
  Pergamena {
    Titolo2("Porta sul corridoio")
    Righe {
      Punto(1, "Quante porte nuove?") {
        Testo(if (facolta) "Ogni stanza con carte ha già una porta: metterne altre è facoltativo." else "Una o due porte chiuse, ovunque lungo il corridoio, verso stanze con carte.")
        Fila { for (q in if (facolta || m.coperte.isEmpty()) 0..2 else 1..2) Tasto(if (q == 0) "Nessuna" else "$q", piccolo = true, premuto = pr.porte.size == q) { cambia(pr.copy(porte = List(q) { pr.porte.getOrNull(it) ?: PortaCorridoio(null, null, "") })) } }
      }
      pr.porte.forEachIndexed { n, d ->
        key(n) {
          Punto(n + 2, if (pr.porte.size == 1) "La porta" else if (n == 0) "Prima porta" else "Seconda porta") {
            val dove = d.stanza
            if (mappa) {
              if (dove != null) Fila { Testo("Porta alla stanza ${numeroStanza(dove)}."); Filo("Cambia") { porta(n) { it.copy(stanza = null) } } }
              else Tabellone(i.stanze, si = m.senzaPorta.filter { s -> pr.porte.none { it.stanza == s } }) { s -> porta(n) { it.copy(stanza = s) } }
            }
            Testo("Mettete anche un blocco di pietra nel corridoio, senza chiudere la strada verso le porte.")
            val tiro = d.tiro
            if (tiro == null) Tiro("Tira: teschio, mostro errante", combattimento = true) { r -> porta(n) { it.copy(tiro = r.f.first()) } }
            else {
              Riga { Facce(listOf(tiro)); Testo(if (tiro == Faccia.teschio) "Arriva un mostro errante." else "Nessun mostro errante.") }
              if (tiro == Faccia.teschio) {
                if (d.errante.isNotEmpty()) Fatto(if (d.errante == "mostro") "Mostro nel corridoio, vicino alla porta." else "Negli scarti non c'erano mostri.")
                else {
                  Nota("Pescate dagli scarti finché esce un mostro e mettetelo nel corridoio, il più vicino possibile alla porta.")
                  Fila { Tasto("Scegli il mostro", icona = "mostro") { mostro = n }; Tasto("Nessun mostro negli scarti") { porta(n) { it.copy(errante = "vuoto") } } }
                }
              }
            }
          }
        }
      }
    }
    Tasto("Fatto, si riprende", Modifier.fillMaxWidth(), icona = "fiducia", tinta = Tinta.oro, acceso = pronte) { g.agisci(Azione.CorridoioFatto) }
    Filo("Lascia perdere") { cambia(null) }
  }
  mostro?.let { n -> PescaMostro(p, fisso = 1, titolo = "Mostro errante", onFatto = { porta(n) { it.copy(errante = "mostro") } }) { mostro = null } }
}

@Composable fun CercaNelMobile(p: Partita, pr: Procedura.CercaMobile) {
  val m = MOBILIO.trova(pr.mobile) ?: return
  val g = LocalNegozio.current
  val e = eroeDiTurno(p)
  val somma = pr.tiro?.let { it + pr.bonus }
  val esito = somma?.let { t -> m.esiti?.firstOrNull { t in it.da..it.a } }
  val mancano = restano(pr.voci, pr.chiuse)
  val solo = m.soloAssaggio == true
  val finito = solo || somma != null
  Pergamena {
    Capo("arredi/${m.id}") { Titolo2(m.nome); Testo("${e?.nome} ${if (solo) "si avvicina." else "fruga."}") }
    if (!solo) {
      if (somma == null) Tiro("Tira 2 dadi", n = 2, largo = true) { g.agisci(Azione.MobileTiro(it.somma)) }
      else Riga(Modifier.fillMaxWidth(), 6) { Testo("$somma", stile = if (LocalForma.current.largo) Stili.gotico else Stili.voce, colore = Vga.sangue); Secco(esito?.testo ?: "Niente.", Modifier.weight(1f)) }
    }
    if (pr.voci.isNotEmpty()) VociDaRisolvere(p, pr.voci, pr.chiuse, m.nome, e)
    m.assaggio?.takeIf { finito }?.let { Separa(); m.invito?.let { t -> Testo(t) }; Assaggia(p, it) }
    if (finito) Tasto(when (mancano) { 0 -> "Fatto"; 1 -> "Chiudi e salta l'effetto rimasto"; else -> "Chiudi e salta i $mancano effetti rimasti" }, Modifier.fillMaxWidth(), icona = "fiducia", tinta = if (mancano > 0) Tinta.base else Tinta.oro) {
      g.agisci(Azione.MobileFatto(pr.voci.any { it.t == "ancora" }))
    } else Filo("Lascia perdere") { g.agisci(Azione.CambiaProcedura(null)) }
  }
}

@Composable fun EventoPescato(p: Partita, pr: Procedura.PescaEvento) {
  val g = LocalNegozio.current
  var cerca by remember { mutableStateOf("") }
  val c = EVENTI.trova(pr.carta)
  if (c == null) return Pergamena {
    Titolo2("Evento! Pescate ${if (pr.daPescare == 1) "una carta" else "la prima di ${pr.daPescare} carte"}")
    Column(verticalArrangement = vano(2)) { Secco("Quale è uscita?"); Scrittura(cerca, { cerca = it }, Modifier.fillMaxWidth(), segnaposto = "Nome italiano o inglese") }
    val q = senzaAccenti(cerca.trim())
    Azioni { for (x in EVENTI) if (q in senzaAccenti(x.nome) || q in senzaAccenti(x.en)) Tasto(x.nome, nota = x.en, aSinistra = true) { g.agisci(Azione.EventoCarta(x.id)) } }
    Tasto("La leggiamo noi, è fatta") { g.agisci(Azione.EventoRisolto) }
  }
  val scelta = c.scelta == true
  val mancano = if (scelta && pr.chiuse.isNotEmpty()) 0 else restano(pr.voci, pr.chiuse)
  Pergamena {
    Capo("icone/evento", grande = false) { Titolo2(c.nome); Nota(c.en) }
    Testo(c.nota)
    if (p.impresa?.modo == Modo.solo) Nota("Dove la carta fa scegliere Zargon, sceglie il giocatore più giovane.")
    if (pr.voci.isNotEmpty()) VociDaRisolvere(p, pr.voci, pr.chiuse, c.nome, eroeDiTurno(p), scelta)
    Tasto(if (mancano > 0) "Chiudi l'evento così" else if (pr.daPescare > 1) "Fatto, prossima carta" else "Evento risolto", Modifier.fillMaxWidth(), icona = "fiducia", tinta = if (mancano > 0) Tinta.base else Tinta.oro) { g.agisci(Azione.EventoRisolto) }
    Filo("Non era questa carta") { g.agisci(Azione.EventoCarta(null)) }
  }
}
