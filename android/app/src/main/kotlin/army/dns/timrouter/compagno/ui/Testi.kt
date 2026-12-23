package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import army.dns.timrouter.compagno.R

private val compagno = FontFamily(Font(R.font.compagno, FontWeight.Normal), Font(R.font.compagno_grasso, FontWeight.Bold))
private val voce = FontFamily(Font(R.font.compagno_voce))
private val jacquard = FontFamily(Font(R.font.jacquard24))

/** `sopra`: quanta parte dello spazio fra le righe va sopra. Scelta perché la linea di base cada sempre su un pixel del disegno. */
private fun stile(f: FontFamily, corpo: Int, riga: Int, sopra: Float, peso: FontWeight = FontWeight.Normal) = TextStyle(
  fontFamily = f, fontWeight = peso, fontSize = corpo.sp, lineHeight = riga.sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment(sopra), LineHeightStyle.Trim.None),
  platformStyle = PlatformTextStyle(includeFontPadding = false), fontSynthesis = FontSynthesis.None, fontFeatureSettings = "\"kern\" 0, \"liga\" 0", textMotion = TextMotion.Static,
)
object Stili {
  val corpo = stile(compagno, 11, 13, .5f)
  /** Come il corpo, ma con le righe attaccate: note dentro i tasti, linguette. */
  val fitto = stile(compagno, 11, 11, 0f)
  val secco = stile(compagno, 11, 11, 0f, FontWeight.Bold)
  val voce = stile(army.dns.timrouter.compagno.ui.voce, 14, 15, 0f)
  val gotico = stile(jacquard, 43, 32, 5 / 11f)
}

/** I colori della scrittura cambiano fra pietra (fondo scuro) e pergamena. */
@Immutable data class Inchiostro(val carta: Boolean, val testo: Color, val tenue: Color, val titolo: Color, val nota: Color)
val SullaPietra = Inchiostro(false, Vga.osso[13], Vga.ferro[10], Vga.osso[13], Vga.osso[13])
val SullaCarta = Inchiostro(true, Vga.bruno[2], Vga.bruno[6], Vga.sangue, Vga.bruno[6])
val LocalInchiostro = compositionLocalOf { SullaPietra }

@Composable fun Testo(t: AnnotatedString, modifier: Modifier = Modifier, stile: TextStyle = Stili.corpo, colore: Color = LocalInchiostro.current.testo, righe: Int = Int.MAX_VALUE, quando: ((TextLayoutResult) -> Unit)? = null) =
  BasicText(t, modifier, stile.copy(color = colore), onTextLayout = quando, maxLines = righe, overflow = if (righe == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis)
@Composable fun Testo(t: String, modifier: Modifier = Modifier, stile: TextStyle = Stili.corpo, colore: Color = LocalInchiostro.current.testo, righe: Int = Int.MAX_VALUE) =
  BasicText(t, modifier, stile.copy(color = colore), maxLines = righe, overflow = if (righe == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis)

/** Testo centrabile: il riquadro si stringe sulla riga più lunga, così le righe spezzate non pendono a sinistra. */
@Composable fun TestoStretto(t: String, modifier: Modifier = Modifier, stile: TextStyle = Stili.fitto, colore: Color = LocalInchiostro.current.testo, righe: Int = Int.MAX_VALUE) {
  val misura = remember { arrayOfNulls<TextLayoutResult>(1) }
  Testo(AnnotatedString(t), modifier.layout { m, c ->
    val p = m.measure(c)
    val r = misura[0]
    val w = if (r == null) p.width else (0 until r.lineCount).maxOf { r.getLineRight(it) }.toInt().coerceAtMost(p.width)
    layout(w.coerceAtLeast(c.minWidth), p.height) { p.place(0, 0) }
  }, stile, colore, righe) { misura[0] = it }
}

@Composable fun Tenue(t: String, modifier: Modifier = Modifier) = Testo(t, modifier, colore = LocalInchiostro.current.tenue)
/** Una nota piccola: sulla pergamena è più chiara, sulla pietra resta come il testo. */
@Composable fun Nota(t: String, modifier: Modifier = Modifier) = Testo(t, modifier, colore = LocalInchiostro.current.nota)
@Composable fun Secco(t: String, modifier: Modifier = Modifier, colore: Color = LocalInchiostro.current.testo) = Testo(t, modifier, Stili.secco, colore)

/** Titolo grande: gotico dove c'è spazio, altrimenti nella voce dei titoli. */
@Composable fun Titolo1(t: String, modifier: Modifier = Modifier) = Testo(t, modifier.semantics { heading() }, if (LocalForma.current.largo && LocalInchiostro.current.carta) Stili.gotico else Stili.voce, LocalInchiostro.current.titolo)
@Composable fun Titolo2(t: String, modifier: Modifier = Modifier) = Testo(t, modifier.semantics { heading() }, Stili.voce, LocalInchiostro.current.titolo)
@Composable fun Titolo3(t: String, modifier: Modifier = Modifier, barrato: Boolean = false) {
  val m = modifier.semantics { heading() }
  if (barrato) Rigato(t, m, Stili.secco, Vga.carta[7], -3) else Testo(t, m, Stili.secco, LocalInchiostro.current.titolo)
}

private val FASCE_VOCE = listOf(15 to 4, 13 to 3, 11 to 3, 9 to 5)
private val FASCE_SECCO = listOf(15 to 4, 13 to 2, 11 to 5)
/** Titolo in lettere d'oro, per pannelli e finestre. */
@Composable fun TitoloDoro(t: String, modifier: Modifier = Modifier, piccolo: Boolean = false, righe: Int = Int.MAX_VALUE) {
  val k = Griglia.k
  val oro = remember(k, piccolo) { if (piccolo) LettereDoro(k, 11, FASCE_SECCO) else LettereDoro(k, 15, FASCE_VOCE) }
  val stile = remember(oro) { (if (piccolo) Stili.secco else Stili.voce).copy(brush = oro) }
  var r by remember { mutableStateOf<TextLayoutResult?>(null) }
  BasicText(
    t, modifier.semantics { heading() }.drawBehind { r?.let { drawText(it, Vga.nero, Offset(0f, k.toFloat())) } }, stile, onTextLayout = { r = it },
    maxLines = righe, overflow = if (righe == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
  )
}

/** Testo con l'ombra netta di un pixel, in basso a destra. Quella di Android sfuma sempre un poco. */
@Composable fun Ombrato(t: String, ombra: Color?, modifier: Modifier = Modifier, stile: TextStyle = Stili.secco, colore: Color = LocalInchiostro.current.testo, righe: Int = Int.MAX_VALUE, giro: Boolean = false) {
  var r by remember { mutableStateOf<TextLayoutResult?>(null) }
  Testo(AnnotatedString(t), modifier.drawBehind {
    val k = Griglia.k.toFloat()
    if (ombra != null) r?.let {
      drawText(it, ombra, Offset(k, k))
      if (giro) { drawText(it, ombra, Offset(k, 0f)); drawText(it, ombra, Offset(-k, 0f)); drawText(it, ombra, Offset(0f, k)); drawText(it, ombra, Offset(0f, -k)) }
    }
  }, stile, colore, righe) { r = it }
}

/** Testo con una riga di un pixel esatto: sotto (link) o in mezzo (cancellato). `dy` parte dalla linea di base. */
@Composable fun Rigato(t: String, modifier: Modifier = Modifier, stile: TextStyle = Stili.corpo, colore: Color = LocalInchiostro.current.testo, dy: Int = 1) {
  var r by remember { mutableStateOf<TextLayoutResult?>(null) }
  Testo(AnnotatedString(t), modifier.drawBehind {
    val k = Griglia.k
    r?.let { for (n in 0 until it.lineCount) drawRect(colore, Offset(it.getLineLeft(n), Griglia.giu(it.getLineBaseline(n).toInt()) + (dy * k).toFloat()), Size(it.getLineRight(n) - it.getLineLeft(n), k.toFloat())) }
  }, stile, colore) { r = it }
}

/** Le parole fra asterischi diventano grasse: «Restano *12 carte* coperte». */
fun grassi(t: String): AnnotatedString = buildAnnotatedString {
  t.split('*').forEachIndexed { n, pezzo -> if (n % 2 == 1) { pushStyle(SpanStyle(fontWeight = FontWeight.Bold)); append(pezzo); pop() } else append(pezzo) }
}
