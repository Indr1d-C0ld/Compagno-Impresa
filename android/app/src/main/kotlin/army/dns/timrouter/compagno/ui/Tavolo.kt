package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color

enum class Vista(val nome: String, val icona: String) { guida("Guida", "azione"), mostri("Mostri", "mostro"), mappa("Mappa", "mappa"), diario("Diario", "diario") }

/** Una colonna del tavolo: scorre da sola, e torna in cima quando cambia `chiave`. */
@Composable private fun Lato(modifier: Modifier, chiave: Any?, contenuto: @Composable ColumnScope.() -> Unit) {
  val s: ScrollState = rememberScrollState()
  LaunchedEffect(chiave) { s.scrollTo(0) }
  Column(modifier.fillMaxHeight().verticalScroll(s).padding(vertical = if (LocalForma.current.basso) 4.dp else 6.dp).padding(bottom = sottoTutto()), vano(6), content = contenuto)
}

/** Il tavolo durante l'impresa: tre colonne dove c'è posto, una vista per volta sul telefono. */
@Composable fun Tavolo(p: Partita, vista: Vista) {
  val i = p.impresa ?: return
  val f = LocalForma.current
  // A ogni passo nuovo la guida torna in cima: sul telefono il prossimo gesto è sempre in vista.
  val chiave = listOf(i.round, i.turno, i.fase, i.procedura?.javaClass, i.duello != null, i.epilogo?.esito)
  val mappa = p.opzioni.mappa && i.modo != Modo.libretto
  val guida: @Composable () -> Unit = { key(chiave) { Guida(p) } }
  if (f.largo) {
    val sx = if (f.ampio) 130 else 116
    val dx = if (f.ampio) 230 else 178
    val w = minOf(860, f.w)
    Box(Modifier.fillMaxSize(), CentroAlto) {
      Row(Modifier.width(w.dp).fillMaxHeight().padding(horizontal = 5.dp), vano(6)) {
        Lato(Modifier.width(sx.dp), null) { Compagnia(p); Obiettivo(p) }
        Lato(Modifier.width((w - 10 - 12 - sx - dx).dp), chiave) { guida() }
        Lato(Modifier.width(dx.dp), i.fase) {
          // Nel turno dei mostri la guida li elenca già: accanto serve prima la mappa.
          if (i.fase != Fase.mostri) ListaMostri(p)
          if (mappa) PannelloMappa(p)
          if (i.fase == Fase.mostri) ListaMostri(p)
          Diario(p)
        }
      }
    }
  } else key(vista) {
    Lato(Modifier.fillMaxWidth().padding(horizontal = 5.dp), if (vista == Vista.guida) chiave else null) {
      when (vista) {
        Vista.guida -> { Compagnia(p); Column(Modifier.sborda(3)) { guida() } }
        Vista.mostri -> ListaMostri(p)
        Vista.mappa -> if (mappa) PannelloMappa(p)
        Vista.diario -> { Obiettivo(p); Diario(p) }
      }
    }
  }
}

@Composable private fun PannelloMappa(p: Partita) {
  val i = p.impresa ?: return
  val m = statoMappa(i.stanze)
  Pannello("Tabellone", "mappa", vano = 5) {
    Mappa(p)
    Tenue("${if (m.coperte.isNotEmpty()) "${m.coperte.size} stanze coperte, ${m.carte} carte." else if (m.esplorate.isNotEmpty()) "Tutto esplorato." else "Nessuna carta segnata sulla mappa."} Indizi ${i.indizi} di 4.")
  }
}

@Composable private fun Obiettivo(p: Partita) {
  val m = p.impresa?.missione ?: return
  val g = LocalNegozio.current
  var apri by remember { mutableStateOf(false) }
  fun cambia(v: (Missione) -> Missione) = g.agisci(Azione.CambiaMissione(v))
  Pannello(m.titolo, "indizio", vano = 4) {
    if (m.obiettivo.isNotEmpty()) Testo(m.obiettivo)
    if (m.secondaria.isNotEmpty()) {
      Tenue("Secondaria: ${m.secondaria}. ${m.notaSecondaria}".trim())
      Scelta("La diceria era", m.statoSecondaria, listOf(Opzione(StatoSecondaria.aperta, "Chissà"), Opzione(StatoSecondaria.vera, "Vera"), Opzione(StatoSecondaria.falsa, "Falsa"), Opzione(StatoSecondaria.compiuta, "Fatta")), perRiga = 2) { v -> cambia { it.copy(statoSecondaria = v) } }
    }
    if (apri) {
      Campo("Titolo", m.titolo) { v -> cambia { it.copy(titolo = v) } }
      Campo("Obiettivo", m.obiettivo, righe = 2) { v -> cambia { it.copy(obiettivo = v) } }
      Campo("Secondaria", m.secondaria) { v -> cambia { it.copy(secondaria = v) } }
    } else Filo("Modifica") { apri = true }
  }
}

private val TINTE: Map<Tono, Color> = mapOf(Tono.male to Vga.rosso[13], Tono.bene to Vga.verde[13], Tono.oro to Vga.oro[14])
@Composable private fun Diario(p: Partita) {
  val tutte = p.impresa?.registro ?: return
  var quante by remember { mutableIntStateOf(24) }
  Pannello("Diario", "diario") {
    for (v in tutte.asReversed().take(quante)) key(v.n) {
      if (v.tono == Tono.passo) Secco(v.testo, Modifier.fillMaxWidth().padding(top = 2.dp).rigo().padding(top = 6.dp, bottom = 1.dp), Vga.oro[13])
      else Testo(v.testo, Modifier.padding(vertical = 2.dp), colore = TINTE[v.tono] ?: Vga.osso[13])
    }
    if (tutte.size > quante) Filo("Mostra ancora") { quante += 60 }
  }
}
