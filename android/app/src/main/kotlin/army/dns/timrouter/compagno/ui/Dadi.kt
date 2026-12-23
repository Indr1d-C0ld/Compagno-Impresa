package army.dns.timrouter.compagno.ui

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.Faccia
import army.dns.timrouter.compagno.motore.OPZIONI
import army.dns.timrouter.compagno.motore.facciaDa
import kotlinx.coroutines.delay
import java.security.SecureRandom

/** Dado, somma e opzioni valgono per tutta la partita aperta. */
val LocalOpzioni = compositionLocalOf { OPZIONI }

private val sorte = SecureRandom()
fun d6() = sorte.nextInt(6) + 1
fun casuale() = sorte.nextDouble()

val Faccia.nome get() = when (this) { Faccia.teschio -> "teschio"; Faccia.bianco -> "scudo bianco"; Faccia.nero -> "scudo nero" }

/** Le facce uscite; con `vale` quelle che non contano restano sotto il retino. */
@Composable fun Facce(f: List<Faccia>, vale: Faccia? = null, piccole: Boolean = false, modifier: Modifier = Modifier) = FlowRow(modifier, vano(2), vano(2)) {
  for (x in f) Disegno("dadi/${x.name}${if (piccole) "-16" else ""}", Modifier.velo(vale != null && x != vale), x.nome)
}
@Composable fun Numeri(v: List<Int>, piccoli: Boolean = false, modifier: Modifier = Modifier) = FlowRow(modifier, vano(2), vano(2)) {
  for (x in v) Disegno("dadi/$x${if (piccoli) "-16" else ""}", descrizione = "$x")
}

/** Chi ha spento le animazioni del telefono non vede dadi che rotolano né fiamme che si muovono. */
@Composable fun calma(): Boolean { val c = LocalContext.current; return remember { Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } }

class EsitoTiro(val v: List<Int>, val f: List<Faccia>) { val somma = v.sum() }

/** Un tiro, con i dadi dell'app o con quelli veri. `singoli`: servono i valori uno per uno, non la somma. */
@Composable fun Tiro(testo: String, n: Int = 1, combattimento: Boolean = false, tinta: Tinta = Tinta.oro, singoli: Boolean = false, largo: Boolean = false, icona: String = "dado", nota: String? = null, onFatto: (EsitoTiro) -> Unit) {
  val op = LocalOpzioni.current
  val fatto by rememberUpdatedState(onFatto)
  var mano by remember(op.dadiFisici) { mutableStateOf(op.dadiFisici) }
  var lancio by remember { mutableStateOf<List<Int>?>(null) }
  var gira by remember { mutableIntStateOf(0) }
  var scelti by remember { mutableStateOf(emptyList<Int>()) }
  var conto by remember { mutableStateOf(emptyList<Faccia>()) }
  val ferma = calma()
  val polso = LocalHapticFeedback.current
  fun consegna(v: List<Int>) = fatto(EsitoTiro(v, v.map { facciaDa(it, op.dado) }))
  LaunchedEffect(lancio) {
    val v = lancio ?: return@LaunchedEffect
    repeat(6) { gira = it; delay(70) }
    lancio = null
    consegna(v)
  }

  if (n <= 0) return Tasto("$testo: nessun dado", if (largo) Modifier.fillMaxWidth() else Modifier, tinta = tinta) { consegna(emptyList()) }
  if (lancio != null) return FlowRow(Modifier.defaultMinSize(minHeight = 28.dp).semantics { contentDescription = "I dadi rotolano"; liveRegion = LiveRegionMode.Polite }, vano(4), vano(2), itemVerticalAlignment = CentroV) {
    repeat(n.coerceAtMost(10)) { Disegno("dadi/giro${(gira + it) % 4}") }
  }
  if (!mano) return FlowRow(Modifier.defaultMinSize(minHeight = 28.dp), vano(4), vano(2), itemVerticalAlignment = CentroV) {
    Tasto(testo, if (largo) Modifier.weight(1f) else Modifier, icona = icona, nota = nota, tinta = tinta) {
      val v = List(n) { d6() }
      polso.performHapticFeedback(HapticFeedbackType.ContextClick)
      if (ferma) consegna(v) else lancio = v
    }
    Filo("Dadi veri") { mano = true }
  }
  Column(Modifier.fillMaxWidth(), vano(3)) {
    Secco(testo)
    if (combattimento) {
      FlowRow(horizontalArrangement = vano(2), verticalArrangement = vano(2)) {
        for (f in Faccia.entries) Box(Modifier.tocco(conto.size < n, f.nome) {
          val c = conto + f
          if (c.size < n) conto = c else { conto = emptyList(); fatto(EsitoTiro(emptyList(), c.sorted())) }
        }.size(28.dp)) {
          Disegno("dadi/${f.name}", Modifier.offset(2.dp, 2.dp), f.nome)
          Box(Modifier.align(Alignment.BottomEnd).drawBehind { drawRect(Vga.nero) }.defaultMinSize(11.dp, 12.dp).padding(top = 1.dp, start = 2.dp, end = 1.dp)) { Secco("${conto.count { it == f }}", colore = Vga.oro[14]) }
        }
      }
      if (conto.isEmpty()) Nota("Toccate le facce uscite: ${if (n == 1) "un dado" else "$n dadi"}.")
      else FlowRow(horizontalArrangement = vano(4), itemVerticalAlignment = CentroV) { Nota("Toccati ${conto.size} di $n."); Filo("Ricomincia") { conto = emptyList() } }
    } else if (n == 1 || singoli) {
      FlowRow(horizontalArrangement = vano(2), verticalArrangement = vano(2)) {
        for (x in 1..6) Box(Modifier.tocco { val s = scelti + x; if (s.size >= n) { scelti = emptyList(); consegna(s) } else scelti = s }.size(28.dp), Centro) { Disegno("dadi/$x", descrizione = "$x") }
      }
      if (n > 1) Nota(if (scelti.isEmpty()) "Toccate i $n valori usciti." else "Finora ${scelti.joinToString()}. Ne mancano ${n - scelti.size}.")
    } else {
      Colonne(Modifier.fillMaxWidth(), minimo = 28, vano = 2, riempi = true) { for (x in n..n * 6) Tasto("$x", piccolo = true) { fatto(EsitoTiro(listOf(x), emptyList())) } }
      Nota("Somma dei $n dadi.")
    }
    Filo("Tira l'app") { mano = false }
  }
}
