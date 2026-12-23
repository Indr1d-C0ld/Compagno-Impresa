package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import android.graphics.Bitmap
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import army.dns.timrouter.compagno.deposito.Scheda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private val QUANDO = DateTimeFormatter.ofPattern("EEEE d MMMM, HH:mm", Locale.ITALIAN)
private val GIORNO = DateTimeFormatter.ofPattern("d MMMM", Locale.ITALIAN)
private fun quando(t: Long) = QUANDO.format(Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()))

/** Un pixel che si muove: dove sta, la sua scala, il tono di partenza e come oscilla. */
private class Vivo(val dove: Int, val scala: Scala, val tono: Int, val fase: Double, val onda: Double, val ampio: Double)
private fun viviIn(px: IntArray): List<Vivo> = buildList {
  for ((scala, onda, ampio) in listOf(Triple(Vga.fuoco, .55, 2.2), Triple(Vga.gelo, .16, 1.3))) {
    val toni = (0..15).associateBy { scala.argb(it) }
    for (y in 0 until 200) for (x in 0 until 320) {
      val tono = toni[px[y * 320 + x]] ?: continue
      if (tono > 3) add(Vivo(y * 320 + x, scala, tono, y * (if (scala === Vga.fuoco) .75 else .22) + sin(x * 12.9 + y * 78.2) * .9, onda, ampio))
    }
  }
}

/**
 * Il quadro del titolo, 320×200. Le fiamme e la luce oltre la porta si muovono come nei giochi DOS:
 * i pixel stanno fermi, girano i colori della tavolozza.
 */
@Composable private fun Quadro(modifier: Modifier) {
  val fermo = remember { Arte.prendi("soglia") }
  val mosso = remember { fermo.copy(Bitmap.Config.ARGB_8888, true) }
  var n by remember { mutableIntStateOf(0) }
  val vita = LocalLifecycleOwner.current
  if (!calma()) LaunchedEffect(Unit) {
    val px = IntArray(320 * 200).also { fermo.getPixels(it, 0, 320, 0, 0, 320, 200) }
    val vivi = withContext(Dispatchers.Default) { viviIn(px) }
    vita.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        delay(90)
        val t = n + 1
        for (v in vivi) px[v.dove] = v.scala.argb((v.tono + sin(v.fase + t * v.onda) * v.ampio).roundToInt().coerceIn(3, 15))
        mosso.setPixels(px, 0, 320, 0, 0, 320, 200)
        n = t
      }
    }
  }
  Spacer(modifier.clipToBounds().semantics { contentDescription = "Quattro eroi davanti al portone del dungeon, alla luce delle torce" }.drawBehind {
    drawRect(Vga.nero)
    n.let { timbra(mosso, Griglia.giu((size.width.toInt() - 320 * Griglia.k) / 2), size.height.toInt() - 200 * Griglia.k) }
  })
}

@Composable private fun Insegna(modifier: Modifier = Modifier) = Disegno("insegna", modifier, "Compagno d'Impresa")

@Composable fun Soglia(onRegole: () -> Unit) {
  val f = LocalForma.current
  val m = LocalMargini.current
  val s = rememberScrollState()
  if (f.largo) Box(Modifier.fillMaxSize().verticalScroll(s).defaultMinSize(minHeight = f.h.dp).padding(top = m.sopra, bottom = m.sotto), Centro) {
    Row(Modifier.width(minOf(504, f.w).dp).padding(vertical = 4.dp), vano(4)) {
      Column(Modifier.width(328.dp), vano(3)) {
        Box(Modifier.size(328.dp, 208.dp).cornice("incavo-oro", 4, piena = false).padding(4.dp)) { Quadro(Modifier.fillMaxSize()) }
        Riserva(Modifier.padding(horizontal = 4.dp))
      }
      Column(Modifier.weight(1f).padding(end = 4.dp), vano(3), CentroO) { Insegna(); Menu(onRegole) }
    }
  } else Box(Modifier.fillMaxSize().verticalScroll(s).padding(top = m.sopra, bottom = m.sotto + 16.dp), CentroAlto) {
    Column(Modifier.width(minOf(480, f.w).dp)) {
      Box(Modifier.fillMaxWidth().height(213.dp)) {
        Column(Modifier.padding(top = 37.dp)) {
          Quadro(Modifier.fillMaxWidth().height(174.dp))
          Spacer(Modifier.fillMaxWidth().height(2.dp).drawBehind { drawRect(Vga.oro[7]) })
        }
        Insegna(Modifier.align(CentroAlto).padding(top = 4.dp))
      }
      Column(Modifier.padding(start = 5.dp, end = 5.dp, top = 7.dp), vano(5)) { Menu(onRegole); Riserva(Modifier.padding(top = 2.dp)) }
    }
  }
}

@Composable private fun Riserva(modifier: Modifier) =
  Tenue("Opera di appassionati, non ufficiale. HeroQuest è di Hasbro; AxianQuest è di Giuseppe Rotondo, Axian Spice. Per giocare servono la scatola e i mazzi.", modifier)

@Composable private fun Menu(onRegole: () -> Unit) {
  val g = LocalNegozio.current
  val file = LocalUscite.current
  val f = LocalForma.current
  var gestita by remember { mutableStateOf<Scheda?>(null) }
  if (g.schede.isEmpty()) Testo("Tiene i turni, i mostri e i conti mentre voi giocate a HeroQuest con i mazzi AxianQuest.")
  else Pannello("Si riprende da qui", "turno", oro = true) {
    g.schede.forEachIndexed { n, x ->
      key(x.id) {
        VoceElenco(n == 0, destra = { Tasto(icona = "opzioni", piccolo = true, tinta = Tinta.piatto, titolo = "Gestisci ${x.nome}") { gestita = x } }) {
          Row(Modifier.fillMaxWidth().tocco(etichetta = "Riprendi") { g.apri(x.id) }.padding(vertical = 2.dp), vano(4), CentroV) {
            Column(Modifier.width(48.dp).clearAndSetSemantics { }) { for (due in x.ritratti.take(4).chunked(2)) Row { for (r in due) Disegno("ritratti/$r-24", fondo = "nicchia-24") } }
            Column(Modifier.weight(1f)) { Secco(x.nome, colore = Vga.oro[13]); Testo(x.dove); Testo(quando(x.aggiornata)) }
          }
        }
      }
    }
  }
  val oggi = { GIORNO.format(LocalDate.now()) }
  Colonne(colonne = if (f.largo) 1 else 2, vano = if (f.largo) 2 else 4) {
    Tasto("Nuova impresa", icona = "porta", nota = "Una serata, un dungeon", tinta = Tinta.oro, aSinistra = true) { g.nuova(TipoBozza.singola, "Impresa del ${oggi()}") }
    Tasto("Nuova campagna", icona = "campagna", nota = "Da 7 a 9 imprese, con Fama e ricompense", tinta = Tinta.oro, aSinistra = true) { g.nuova(TipoBozza.campagna, "Campagna del ${oggi()}") }
    Tasto("Regole e carte", icona = "libro", aSinistra = true, onClick = onRegole)
    Tasto("Importa una partita", icona = "mappa", aSinistra = true) { file.importa() }
  }
  file.errore?.let { Striscia(it) }
  gestita?.let { x ->
    Foglio(x.nome, "opzioni", { gestita = null }) {
      Testo("${x.dove}. Ultima mossa ${quando(x.aggiornata)}.")
      Tasto("Esporta su file", icona = "mappa") { file.esporta(x.id, x.nome); gestita = null }
      Tasto("Elimina per sempre", icona = "no", tinta = Tinta.rosso) { g.elimina(x.id); gestita = null }
    }
  }
}
