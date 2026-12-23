package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import android.graphics.Bitmap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val COL = 26
private const val RIG = 19
private class Area(val x: Int, val y: Int, val w: Int, val h: Int)
private val LIMITI: Map<String, Area> = STANZE.associateWith { s ->
  val c = GRIGLIA.flatMapIndexed { y, r -> r.mapIndexedNotNull { x, k -> if (k.toString() == s) x to y else null } }
  val x0 = c.minOf { it.first }
  val y0 = c.minOf { it.second }
  Area(x0, y0, c.maxOf { it.first } - x0 + 1, c.maxOf { it.second } - y0 + 1)
}
/** Dove c'è posto per disegnare: nelle stanze a L solo le righe larghe quanto la stanza. */
private val VANI: Map<String, Area> = LIMITI.mapValues { (s, l) ->
  val piene = (l.y until l.y + l.h).filter { y -> GRIGLIA[y].count { it.toString() == s } == l.w }
  Area(l.x, piene.firstOrNull() ?: l.y, l.w, piene.size.takeIf { it > 0 } ?: l.h)
}
private fun caso(x: Int, y: Int, k: Int = 0): Double { val n = sin(x * 12.9898 + y * 78.233 + k * 37.7) * 43758.5453; return n - floor(n) }

/** Per stato: scala, tono medio, quanto è ruvida. */
private class Pietra(val scala: Scala, val tono: Int, val ruvida: Double)
private fun pietra(s: StatoStanza?) = when (s) {
  null -> Pietra(Vga.grigio, 5, 1.0)
  StatoStanza.coperta -> Pietra(Vga.ferro, 3, .8)
  StatoStanza.esplorata -> Pietra(Vga.osso, 6, 1.0)
  StatoStanza.partenza -> Pietra(Vga.muschio, 6, 1.0)
  StatoStanza.pietra -> Pietra(Vga.ferro, 1, 1.6)
}

/** Il tabellone pixel per pixel: lastre consumate, muri in rilievo con la faccia in ombra, luce al centro delle stanze aperte. `c`: pixel per casella. */
private fun disegnaTabellone(stanze: Map<String, Stanza>, c: Int): Bitmap {
  val w = COL * c
  val h = RIG * c
  val px = IntArray(w * h)
  fun di(x: Int, y: Int) = GRIGLIA.getOrNull(y)?.getOrNull(x) ?: ' '
  fun zona(x: Int, y: Int) = di(Math.floorDiv(x, c), Math.floorDiv(y, c))
  val t = max(1, (c / 7.0).roundToInt())
  val faccia = max(1, (c / 5.0).roundToInt())
  // Un pixel è muro se entro `t` passi cambia stanza: metà di qua, metà di là.
  val m = BooleanArray(w * h)
  for (y in 0 until h) for (x in 0 until w) {
    val z = zona(x, y)
    m[y * w + x] = x < t || y < t || zona(x + t, y) != z || zona(x, y + t) != z || zona(x + t, y + t) != z || (t > 1 && (zona(x - 1, y) != z || zona(x, y - 1) != z))
  }
  fun muro(x: Int, y: Int) = x < 0 || y < 0 || x >= w || y >= h || m[y * w + x]
  for (y in 0 until h) for (x in 0 until w) {
    val cx = x / c
    val cy = y / c
    val u = x - cx * c
    val v = y - cy * c
    val r = caso(x, y, 1) - .5
    var scala = Vga.grigio
    var tono: Double
    if (muro(x, y)) tono = if (!muro(x - 1, y) || !muro(x, y - 1)) 12.0 else if (!muro(x + 1, y) || !muro(x, y + 1)) 7.0 else 10.0 + Math.round(r * 1.4)
    else {
      val s = di(cx, cy).toString()
      val stato = stanze[s]?.stato
      val p = pietra(stato)
      scala = p.scala
      tono = p.tono + (caso(cx, cy) - .5) * 1.8 * p.ruvida + r * 1.5 * p.ruvida
      if (stato != StatoStanza.pietra) {
        if (u == 0 || v == 0) tono += 1
        if (u == c - 1 || v == c - 1) tono -= 2
        if (c > 6 && caso(cx, cy, 9) > .72 && abs(u - v - floor(caso(cx, cy, 4) * 4) + 1) < 1 && v > 1 && v < c - 2) tono -= 2
      }
      if (stato == StatoStanza.esplorata || stato == StatoStanza.partenza) {
        val l = LIMITI.getValue(s)
        tono += 2.4 - hypot((x.toDouble() / c - l.x - l.w / 2.0) / l.w, (y.toDouble() / c - l.y - l.h / 2.0) / l.h) * 6
      }
      // Sotto un muro si vede la sua faccia, poi la sua ombra.
      val su = (1..faccia + 1).firstOrNull { muro(x, y - it) } ?: 0
      if (su in 1..faccia) { scala = Vga.grigio; tono = 5 - (if (su == faccia) 2 else 0) + r } else if (su > 0 || muro(x - 1, y)) tono -= 2
    }
    px[y * w + x] = scala.argb(Math.round(tono).toInt().coerceIn(0, 15))
  }

  fun riq(x: Int, y: Int, l: Int, a: Int, colore: Int) { for (b in max(0, y) until min(h, y + a)) for (q in max(0, x) until min(w, x + l)) px[b * w + q] = colore }
  val nero = Vga.ferro.argb(0)
  for (s in STANZE) {
    val l = VANI.getValue(s)
    val st = stanze.getValue(s)
    val cx = floor((l.x + l.w / 2.0) * c).toInt()
    val cy = floor((l.y + l.h / 2.0) * c).toInt() + 2
    if (st.stato == StatoStanza.coperta) {
      val n = min(st.carte, 6)
      val lc = max(7, c + 1)
      val ac = (lc * 1.4).roundToInt()
      val passo = if (n > 1) max(2, min(lc - 2, Math.floorDiv(l.w * c - 6 - lc, n - 1))) else 0
      val x0 = cx - (lc + (n - 1) * passo) / 2
      val y0 = min(cy - ac / 2 + 2, (l.y + l.h) * c - ac - t - 2)
      for (k in 0 until n) {
        val x = x0 + k * passo
        val y = y0 + k % 2
        val mx = x + lc / 2
        val my = y + ac / 2
        riq(x - 1, y - 1, lc + 2, ac + 2, nero); riq(x, y, lc, ac, Vga.blu.argb(7)); riq(x, y, lc, 1, Vga.blu.argb(12)); riq(x, y, 1, ac, Vga.blu.argb(10))
        riq(x, y + ac - 1, lc, 1, Vga.blu.argb(4)); riq(x + lc - 1, y + 1, 1, ac - 1, Vga.blu.argb(4))
        riq(mx, my - 2, 1, 5, Vga.oro.argb(11)); riq(mx - 1, my - 1, 3, 3, Vga.oro.argb(11)); riq(mx, my, 1, 1, Vga.oro.argb(15))
        if (lc > 8) riq(mx - 2, my, 5, 1, Vga.oro.argb(9))
      }
    }
    if (st.stato == StatoStanza.esplorata) {
      // Un forzierino per mobile: chiuso se è ancora da cercare, aperto e spento se è già visto.
      val n = min(st.arredi.size, 4)
      val x0 = cx - (n * 8 - 1) / 2
      st.arredi.take(4).forEachIndexed { k, a ->
        val x = x0 + k * 8
        riq(x - 1, cy - 1, 9, 7, nero)
        if (a.cercato) { riq(x, cy + 2, 7, 3, Vga.bruno.argb(4)); riq(x, cy, 7, 1, Vga.bruno.argb(5)) }
        else { riq(x, cy, 7, 5, Vga.bruno.argb(8)); riq(x, cy, 7, 1, Vga.bruno.argb(12)); riq(x, cy + 2, 7, 1, Vga.ferro.argb(7)); riq(x + 3, cy + 2, 1, 2, Vga.oro.argb(14)) }
      }
    }
    if (st.stato == StatoStanza.partenza) {
      val ls = min(c * 2, 18)
      val k = max(2, (c / 3.0).roundToInt())
      for (g in 0 until 4) {
        val x = cx - ls / 2 + g
        val y = cy + k - g * k
        val q = ls - g * 2
        riq(x - 1, y - 1, q + 2, k + 2, nero); riq(x, y, q, k, Vga.grigio.argb(6 + g)); riq(x, y, q, 1, Vga.grigio.argb(if (g > 1) 13 else 12))
      }
    }
    if (st.porta && st.stato == StatoStanza.coperta) {
      val x = (l.x + l.w) * c - 9 - t
      val y = l.y * c + faccia + 1
      riq(x - 1, y - 1, 8, 10, nero); riq(x, y, 6, 8, Vga.bruno.argb(9)); riq(x, y, 1, 8, Vga.bruno.argb(12)); riq(x + 3, y, 1, 8, Vga.bruno.argb(6))
      riq(x, y + 1, 6, 1, Vga.ferro.argb(10)); riq(x, y + 6, 6, 1, Vga.ferro.argb(9)); riq(x + 4, y + 4, 1, 1, Vga.oro.argb(15))
    }
  }
  return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/** Il tabellone. `si`: stanze che si possono toccare adesso; senza, si toccano tutte. */
@Composable fun Tabellone(stanze: Map<String, Stanza>, modifier: Modifier = Modifier, si: List<String>? = null, onScegli: (String) -> Unit) {
  val f = LocalForma.current
  // Sul telefono la mappa entra nella cornice che la contiene: ogni pixel serve.
  val fuori = if (f.largo) 0 else 9
  BoxWithConstraints(modifier.layout { m, c ->
    val d = fuori * Griglia.k
    val p = m.measure(c.copy(minWidth = 0, maxWidth = c.maxWidth + 2 * d))
    layout(c.maxWidth, p.height) { p.place(-d, 0) }
  }.fillMaxWidth(), CentroAlto) {
    // Caselle di pixel interi, e mai una mappa più alta dello schermo: i bottoni restano a portata.
    val c = min(constraints.maxWidth / Griglia.k / COL, max(150, f.h - 165) / RIG).coerceIn(5, 16)
    val quadro = remember(stanze, c) { disegnaTabellone(stanze, c) }
    var chiaro by remember { mutableStateOf(true) }
    val ferma = calma()
    if (si != null && !ferma) LaunchedEffect(Unit) { while (true) { delay(500); chiaro = !chiaro } }
    Box(Modifier.size((COL * c).dp, (RIG * c).dp).drawBehind { timbra(quadro) }) {
      for (s in STANZE) {
        val l = LIMITI.getValue(s)
        val st = stanze.getValue(s)
        val libera = si == null || s in si
        val nome = "${nomeStanza(s)}: ${when (st.stato) {
          StatoStanza.coperta -> "${st.carte} ${if (st.carte == 1) "carta coperta" else "carte coperte"}${if (st.porta) ", c'è una porta" else ""}"
          StatoStanza.esplorata -> "esplorata"; StatoStanza.partenza -> "partenza"; StatoStanza.pietra -> "pietra"
        }}"
        Box(
          Modifier.offset((l.x * c).dp, (l.y * c).dp).size((l.w * c).dp, (l.h * c).dp)
            .then(if (libera) Modifier.tocco { onScegli(s) } else Modifier.semantics { disabled() }).semantics { contentDescription = nome }
            .drawBehind { if (si != null && libera) { bordo(Vga.nero); bordo(Vga.oro[if (chiaro) 13 else 8], da = 1) } }.padding(start = if (c < 7) 2.dp else 3.dp, top = 3.dp),
        ) { Ombrato("${numeroStanza(s)}", Vga.nero, Modifier.wrapContentSize(androidx.compose.ui.Alignment.TopStart, unbounded = true).clearAndSetSemantics { }, colore = if (st.stato == StatoStanza.pietra && si == null) Vga.ferro[5] else Vga.osso[14], giro = true) }
      }
    }
  }
}

@Composable fun SceltaMobile(titolo: String = "Quale mobile?", onChiudi: () -> Unit, onScegli: (String) -> Unit) =
  Foglio(titolo, "tesoro", onChiudi) { Catalogo { for (m in MOBILIO) Casella("arredi/${m.id}-40", m.nome, fondo = false) { onScegli(m.id) } } }

@Composable private fun SchedaStanza(p: Partita, s: String, onChiudi: () -> Unit) {
  val st = p.impresa?.stanze?.get(s) ?: return
  val g = LocalNegozio.current
  var nuovo by remember { mutableStateOf(false) }
  fun cambia(v: (Stanza) -> Stanza) = g.agisci(Azione.CambiaStanza(s, v))
  Foglio(titoloStanza(s), "porta", onChiudi) {
    Scelta("Com'è adesso", st.stato, listOf(Opzione(StatoStanza.coperta, "Coperta"), Opzione(StatoStanza.esplorata, "Esplorata"), Opzione(StatoStanza.partenza, "Partenza"), Opzione(StatoStanza.pietra, "Pietra"))) { v ->
      cambia { it.copy(stato = v, carte = if (v == StatoStanza.coperta) max(1, it.carte) else 0) }
    }
    if (st.stato == StatoStanza.coperta) {
      Passo("Carte coperte", st.carte, 1, 6) { v -> cambia { it.copy(carte = v) } }
      Spunta("C'è una porta che ci arriva", st.porta) { v -> cambia { it.copy(porta = v) } }
    }
    if (st.stato == StatoStanza.esplorata) {
      Titolo3("Mobili")
      Catalogo {
        for (a in st.arredi) Casella("arredi/${a.tipo}-40", MOBILIO.trova(a.tipo)?.nome.orEmpty(), if (a.cercato) "già cercato" else if (a.ancora == true) "si può riprovare" else "da cercare", fondo = false) { g.agisci(Azione.ArredoTogli(s, a.id)) }
        Casella("icone/piu-40", "Aggiungi", fondo = false) { nuovo = true }
      }
      if (st.arredi.isNotEmpty()) Tenue("Toccate un mobile per toglierlo.")
      if (st.cercata.isNotEmpty()) {
        Testo("Tesori già cercati da ${st.cercata.mapNotNull { id -> p.eroi.firstOrNull { it.id == id }?.nome }.joinToString()}.")
        Tasto("Azzera le ricerche") { cambia { it.copy(cercata = emptyList()) } }
      }
    }
  }
  if (nuovo) SceltaMobile(onChiudi = { nuovo = false }) { g.agisci(Azione.ArredoMetti(s, it)); nuovo = false }
}

@Composable fun Mappa(p: Partita) {
  val i = p.impresa ?: return
  var s by remember { mutableStateOf<String?>(null) }
  Tabellone(i.stanze) { s = it }
  s?.let { SchedaStanza(p, it) { s = null } }
}
