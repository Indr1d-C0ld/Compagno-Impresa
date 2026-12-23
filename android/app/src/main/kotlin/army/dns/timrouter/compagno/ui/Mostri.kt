package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

fun ritrattoMostro(tipo: String, signore: Boolean) = if (signore) "signore" else if (MOSTRI.trova(tipo) != null) tipo else "sconosciuto"
fun ritrattoMostro(m: Mostro) = ritrattoMostro(m.tipo, m.signore == true)
val STILI = listOf(Opzione(Stile.mischia, "Mischia"), Opzione(Stile.distanza, "Distanza"), Opzione(Stile.magia, "Magia"))

/** Catalogo da cui mettere in campo un mostro. `fisso`: quanti ne servono, senza chiederlo. */
@Composable fun PescaMostro(p: Partita, fisso: Int? = null, subito: Boolean = false, titolo: String = "Mostri in campo", onFatto: () -> Unit = {}, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  var n by remember { mutableIntStateOf(fisso ?: 1) }
  var mio by remember { mutableStateOf<NuovoMostro?>(null) }
  fun metti(x: NuovoMostro) { g.agisci(Azione.MettiMostri(x, n, subito)); onFatto(); onChiudi() }
  Foglio(titolo, "mostro", onChiudi) {
    val m = mio
    if (m == null) {
      Tenue(if (difficoltaDi(p).righe.isNotEmpty()) "I ritocchi della Fama si aggiungono da soli." else "Toccate il mostro scritto sulla carta.")
      Passo("Quanti", n, 1, 12) { n = it }
      Catalogo {
        for (t in MOSTRI) if (t.id != "astrale") Casella("ritratti/${t.id}-40", t.nome) { if (t.confermare == true) mio = mostroDa(t.id) else metti(mostroDa(t.id)) }
        p.campagna?.signore?.let { s -> Casella("ritratti/signore-40", s.nome) { mio = NuovoMostro("signore", s.nome, s.mv, s.ad, s.dd, s.bp, s.mp, s.stile, s.incantesimi, nota = s.nota, signore = true) } }
        Casella("ritratti/sconosciuto-40", "Su misura") { mio = mostroDa("orco", nome = "Mostro", tipoSuo = "altro") }
      }
      Tasto("Ritocca i valori prima", icona = "opzioni", tinta = Tinta.piatto) { mio = mostroDa("goblin") }
    } else {
      Campo("Nome", m.nome) { v -> mio = mio?.copy(nome = v) }
      Tendina("Partite da", m.tipo, (if (MOSTRI.trova(m.tipo) == null) listOf(Opzione(m.tipo, m.nome)) else emptyList()) + MOSTRI.map { Opzione(it.id, it.nome) }) { if (MOSTRI.trova(it) != null) mio = mostroDa(it) }
      Valori(ValoriBase(m.mv, m.ad, m.dd, m.bpMax, m.mp, m.stile, m.incantesimi ?: 0, m.nonMorto == true)) { v -> mio = mio?.copy(mv = v.mv, ad = v.ad, dd = v.dd, bpMax = v.bp, mp = v.mp, stile = v.stile, incantesimi = v.incantesimi, nonMorto = v.nonMorto) }
      Passo("Quanti", n, 1, 12) { n = it }
      Tasto("Metti in campo", Modifier.fillMaxWidth(), tinta = Tinta.oro) { mio?.let(::metti) }
    }
  }
}

data class ValoriBase(val mv: Int, val ad: Int, val dd: Int, val bp: Int, val mp: Int, val stile: Stile, val incantesimi: Int, val nonMorto: Boolean)
@Composable fun Valori(v: ValoriBase, conNonMorto: Boolean = true, onCambia: (ValoriBase) -> Unit) {
  Column(verticalArrangement = vano(4)) {
    Passo("Movimento", v.mv, icona = "passi") { onCambia(v.copy(mv = it)) }
    Passo("Attacco", v.ad, max = 15, icona = "attacco") { onCambia(v.copy(ad = it)) }
    Passo("Difesa", v.dd, max = 15, icona = "difesa") { onCambia(v.copy(dd = it)) }
    Passo("Corpo", v.bp, 1, 30, "corpo") { onCambia(v.copy(bp = it)) }
    Passo("Mente", v.mp, max = 15, icona = "mente") { onCambia(v.copy(mp = it)) }
    if (v.stile == Stile.magia) Passo("Incantesimi", v.incantesimi, max = 9, icona = "fuoco") { onCambia(v.copy(incantesimi = it)) }
  }
  Scelta("Come combatte", v.stile, STILI) { onCambia(v.copy(stile = it)) }
  if (conNonMorto) Spunta("Non morto", v.nonMorto) { onCambia(v.copy(nonMorto = it)) }
}

@Composable private fun SchedaMostro(p: Partita, id: String, onChiudi: () -> Unit) {
  val m = p.impresa?.mostri?.firstOrNull { it.id == id } ?: return
  val g = LocalNegozio.current
  fun cambia(v: (Mostro) -> Mostro) = g.agisci(Azione.CambiaMostro(id, v))
  Foglio(m.nome, "mostro", onChiudi) {
    Passo("Corpo adesso, su ${m.bpMax}", m.bp, max = m.bpMax, icona = "corpo") { v -> cambia { it.copy(bp = v) }; if (v <= 0) onChiudi() }
    Spunta("Dorme", m.dorme == true) { v -> cambia { it.copy(dorme = v) } }
    Spunta("Salta il prossimo turno", m.salta == true) { v -> cambia { it.copy(salta = v) } }
    Campo("Nome", m.nome) { v -> cambia { it.copy(nome = v) } }
    Valori(ValoriBase(m.mv, m.ad, m.dd, m.bpMax, m.mp, m.stile, m.incantesimi, m.nonMorto == true)) { v -> cambia { it.copy(mv = v.mv, ad = v.ad, dd = v.dd, bpMax = v.bp, mp = v.mp, stile = v.stile, incantesimi = v.incantesimi, nonMorto = v.nonMorto) } }
    Campo("Nota", m.nota.orEmpty(), righe = 2) { v -> cambia { it.copy(nota = v) } }
    Fila {
      Tasto("Abbattuto", icona = "mostro", tinta = Tinta.rosso) { cambia { it.copy(bp = 0) }; onChiudi() }
      Tasto("Togli senza abbatterlo", icona = "no") { g.agisci(Azione.MostroVia(id)); onChiudi() }
    }
  }
}

/** Una riga di valori: «Movimento 6  Attacco 3 …». */
@Composable fun RigaValori(vararg v: Pair<String, String>) {
  val i = LocalInchiostro.current
  FlowRow(horizontalArrangement = vano(6), verticalArrangement = vano(1)) { for ((nome, n) in v) Row(horizontalArrangement = vano(3)) { Testo(nome, colore = i.tenue); Secco(n, Modifier.padding(top = 1.dp), if (i.carta) Vga.sangue else i.testo) } }
}
@Composable fun ValoriMostro(p: Partita, m: Mostro) {
  val s = statMostro(p, m)
  RigaValori(*listOfNotNull("Movimento" to "${s.mv}", "Attacco" to "${s.ad}", "Difesa" to "${s.dd}", "Corpo" to "${m.bp}/${m.bpMax}", if (m.mp > 0) "Mente" to "${m.mp}" else null).toTypedArray())
}

@Composable fun ListaMostri(p: Partita) {
  val i = p.impresa ?: return
  var apri by remember { mutableStateOf<String?>(null) }
  var nuovo by remember { mutableStateOf(false) }
  Pannello(if (i.mostri.isEmpty()) "Nessun mostro" else "Mostri: ${i.mostri.size}", "mostro", extra = { Tasto(icona = "piu", piccolo = true, titolo = "Aggiungi mostri") { nuovo = true } }) {
    if (i.mostri.isEmpty()) Tenue("Li aggiunge la guida quando aprite una stanza, oppure voi con il più.")
    i.mostri.forEachIndexed { n, m ->
      Row((if (n == 0) Modifier else Modifier.rigo().padding(top = 5.dp)).fillMaxWidth().padding(bottom = 5.dp), vano(5)) {
        Disegno("ritratti/${ritrattoMostro(m)}-40", Modifier.velo(m.agito && i.fase == Fase.mostri), fondo = "nicchia-40")
        Column(Modifier.weight(1f), vano(2)) {
          Riga { Secco(m.nome, Modifier.weight(1f)); Tasto(icona = "opzioni", piccolo = true, titolo = "Scheda di ${m.nome}") { apri = m.id } }
          ValoriMostro(p, m)
          if (m.dorme == true || m.salta == true || m.signore == true || m.nonMorto == true) Fila {
            if (m.dorme == true) Gettone("Dorme", bene = true)
            if (m.salta == true) Gettone("Salta il turno", bene = true)
            if (m.signore == true) Gettone("Signore del Male", bene = false)
            if (m.nonMorto == true) Gettone("Non morto")
          }
          m.nota?.takeIf { it.isNotEmpty() }?.let { Tenue(it) }
        }
      }
    }
  }
  apri?.let { SchedaMostro(p, it) { apri = null } }
  if (nuovo) PescaMostro(p) { nuovo = false }
}

@Composable fun Copione(m: Mostro) = Column(verticalArrangement = vano(3)) { for (r in copione(m)) Nota(r) }
