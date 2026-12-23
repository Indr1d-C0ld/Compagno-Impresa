package army.dns.timrouter.compagno.ui

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.TAVOLOZZA
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Lo schermo VGA. In tutta l'app 1.dp e 1.sp valgono un pixel del disegno, cioè `Griglia.k` pixel veri: la densità la fissa App.kt.
 * Solo colori della tavolozza, niente trasparenze, niente sfumature continue, nessun disegno ingrandito fuori misura.
 */

/* ---------- Tavolozza ---------- */

@Immutable class Scala(private val toni: IntArray) {
  operator fun get(n: Int) = Color(toni[n])
  fun argb(n: Int) = toni[n]
}
object Vga {
  private fun scala(nome: String) = Scala(IntArray(16) { TAVOLOZZA.getValue(nome)[it].drop(1).toInt(16) or (0xFF shl 24) })
  val grigio = scala("grigio"); val ferro = scala("ferro"); val osso = scala("osso"); val carta = scala("carta"); val bruno = scala("bruno")
  val rosso = scala("rosso"); val oro = scala("oro"); val muschio = scala("muschio"); val verde = scala("verde"); val blu = scala("blu")
  val gelo = scala("gelo"); val viola = scala("viola"); val fuoco = scala("fuoco")
  val nero = ferro[0]
  val sangue = rosso[6]
}

/* ---------- Griglia ---------- */

enum class Taglia(val nome: String, val fattore: Float) { fini("Fini", .8f), medi("Medi", 1f), grossi("Grossi", 1.34f) }

/** `w` e `h` in pixel del disegno. Le forme sono quelle della versione web. */
@Immutable data class Forma(val w: Int, val h: Int, val largo: Boolean, val ampio: Boolean, val piccolo: Boolean, val basso: Boolean) {
  /** Altezza minima di un tasto. */
  val alto get() = if (largo) 23.dp else 28.dp
}
/** Barre di sistema e tacche, in pixel del disegno. */
@Immutable data class Margini(val sopra: Dp, val sotto: Dp)
val LocalMargini = compositionLocalOf { Margini(0.dp, 0.dp) }
val LocalForma = compositionLocalOf { Forma(270, 580, largo = false, ampio = false, piccolo = false, basso = false) }

object Griglia {
  /** Quanti pixel veri vale un pixel del disegno. */
  var k by mutableIntStateOf(3)
  fun giu(n: Int) = Math.floorDiv(n, k) * k
  fun su(n: Int) = -Math.floorDiv(-n, k) * k

  /** Dallo schermo (in pixel veri) al fattore intero e alla forma. */
  fun misura(w: Int, h: Int, densita: Float, taglia: Taglia, soglia: Boolean): Pair<Int, Forma> {
    val wd = w / densita
    val hd = h / densita
    // Un telefono resta un telefono anche girato: pixel della stessa grandezza, così in orizzontale ci stanno le tre colonne.
    val solita = (if (min(wd, hd) < 480) 5f / 3 else max(2f, wd / 960)) * taglia.fattore
    // Il titolo è un quadro da 320×200: si ingrandisce finché ci sta, come faceva il modo 13h.
    val k = if (soglia && wd >= 600) max(1, floor((if (h > w) wd / 320 else min(wd / 472, hd / 232)) * densita).toInt()) else max(1, (solita * densita).roundToInt())
    val largo = w / k
    val alto = h / k
    val eLargo = largo >= if (soglia) 460 else 500
    return k to Forma(largo, alto, largo = eLargo, ampio = largo >= 640, piccolo = largo < 215, basso = !soglia && alto < 250 && largo < 500)
  }
}

/** Centrature che non cadono mai a mezzo pixel del disegno. */
object CentroO : Alignment.Horizontal { override fun align(size: Int, space: Int, layoutDirection: LayoutDirection) = Griglia.giu((space - size) / 2) }
object CentroV : Alignment.Vertical { override fun align(size: Int, space: Int) = Griglia.giu((space - size) / 2) }
object Centro : Alignment {
  override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) = IntOffset(Griglia.giu((space.width - size.width) / 2), Griglia.giu((space.height - size.height) / 2))
}
object CentroAlto : Alignment {
  override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) = IntOffset(Griglia.giu((space.width - size.width) / 2), 0)
}

object SinistraMezzo : Alignment {
  override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) = IntOffset(0, Griglia.giu((space.height - size.height) / 2))
}

/* ---------- Disegni ---------- */

/** I PNG degli asset, letti una volta sola. Si usa dal filo principale. */
object Arte {
  private lateinit var asset: AssetManager
  private val letti = HashMap<String, Bitmap>()
  fun apri(c: Context) { asset = c.applicationContext.assets }
  fun prendi(percorso: String): Bitmap = letti.getOrPut(percorso) {
    asset.open("arte/$percorso.png").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false }) }!!
  }
}

private val penna = Paint().apply { isFilterBitmap = false; isAntiAlias = false; isDither = false }
private val matrice = Matrix()

/** Un disegno, ogni pixel grande `k`. Coordinate in pixel veri. */
fun DrawScope.timbra(b: Bitmap, x: Int = 0, y: Int = 0, specchio: Boolean = false) {
  val k = Griglia.k
  val c = drawContext.canvas.nativeCanvas
  if (specchio) { c.save(); c.scale(-1f, 1f, x + b.width * k / 2f, 0f) }
  c.drawBitmap(b, null, Rect(x, y, x + b.width * k, y + b.height * k), penna)
  if (specchio) c.restore()
}
private fun DrawScope.riempi(s: BitmapShader, x: Int, y: Int, w: Int, h: Int, ox: Int = x, oy: Int = y) {
  if (w <= 0 || h <= 0) return
  matrice.setScale(Griglia.k.toFloat(), Griglia.k.toFloat())
  matrice.postTranslate(ox.toFloat(), oy.toFloat())
  s.setLocalMatrix(matrice)
  penna.shader = s
  drawContext.canvas.nativeCanvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), penna)
  penna.shader = null
}
private fun piastrella(b: Bitmap) = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)

/** Una cornice a nove pezzi: gli angoli restano, i lati e il centro si ripetono, senza mai stirarsi. */
private class Cornice(val b: Bitmap, val f: Int) {
  val lw = b.width - 2 * f
  val lh = b.height - 2 * f
  private fun pezzo(x: Int, y: Int, w: Int, h: Int) = Bitmap.createBitmap(b, x, y, w, h)
  val angoli = listOf(pezzo(0, 0, f, f), pezzo(f + lw, 0, f, f), pezzo(0, f + lh, f, f), pezzo(f + lw, f + lh, f, f))
  val sopra = piastrella(pezzo(f, 0, lw, f)); val sotto = piastrella(pezzo(f, f + lh, lw, f))
  val sinistra = piastrella(pezzo(0, f, f, lh)); val destra = piastrella(pezzo(f + lw, f, f, lh))
  val centro = piastrella(pezzo(f, f, lw, lh))
}
private val cornici = HashMap<String, Cornice>()
fun DrawScope.incornicia(nome: String, fetta: Int, piena: Boolean = true) {
  val c = cornici.getOrPut(nome) { Cornice(Arte.prendi("fondi/$nome"), fetta) }
  val k = Griglia.k
  val s = fetta * k
  val w = size.width.roundToInt()
  val h = size.height.roundToInt()
  val mw = w - 2 * s
  val mh = h - 2 * s
  // Le piastrelle partono dal centro, così i due capi di un lato si somigliano.
  val ox = s + Griglia.giu((mw - c.lw * k) / 2)
  val oy = s + Griglia.giu((mh - c.lh * k) / 2)
  if (piena) riempi(c.centro, s, s, mw, mh, ox, oy)
  riempi(c.sopra, s, 0, mw, s, ox, 0)
  riempi(c.sotto, s, h - s, mw, s, ox, h - s)
  riempi(c.sinistra, 0, s, s, mh, 0, oy)
  riempi(c.destra, w - s, s, s, mh, w - s, oy)
  timbra(c.angoli[0]); timbra(c.angoli[1], w - s, 0); timbra(c.angoli[2], 0, h - s); timbra(c.angoli[3], w - s, h - s)
}
fun Modifier.cornice(nome: String, fetta: Int = 4, piena: Boolean = true) = drawBehind { incornicia(nome, fetta, piena) }

private val tappeti = HashMap<String, BitmapShader>()
private fun DrawScope.stendi(nome: String, y: Int = 0, h: Int = size.height.roundToInt()) =
  riempi(tappeti.getOrPut(nome) { piastrella(Arte.prendi("fondi/$nome")) }, 0, y, size.width.roundToInt(), h, 0, y)

fun Modifier.muro() = drawBehind { stendi("muro") }
/** Il retino a scacchi del DOS: ciò che è spento resta leggibile sotto una griglia di pixel neri. */
fun DrawScope.retino() = stendi("velo")
fun Modifier.velo(si: Boolean = true) = if (si) drawWithContent { drawContent(); retino() } else this
/** Il filo di separazione, sopra o sotto. */
fun Modifier.rigo(carta: Boolean = false, sotto: Boolean = false) = drawBehind {
  val h = 2 * Griglia.k
  stendi(if (carta) "rigo-carta" else "rigo", if (sotto) size.height.roundToInt() - h else 0, h)
}
/** Un bordo di pixel pieni, dentro la misura data. */
fun DrawScope.bordo(c: Color, spessore: Int = 1, da: Int = 0) {
  val k = Griglia.k
  val s = (spessore * k).toFloat()
  val o = (da * k).toFloat()
  val w = size.width - 2 * o
  val h = size.height - 2 * o
  drawRect(c, Offset(o, o), Size(w, s)); drawRect(c, Offset(o, o + h - s), Size(w, s))
  drawRect(c, Offset(o, o), Size(s, h)); drawRect(c, Offset(o + w - s, o), Size(s, h))
}

/** `nome` è il percorso dentro arte/, per esempio «ritratti/orco-40». Largo e alto quanto il disegno. */
@Composable fun Disegno(nome: String, modifier: Modifier = Modifier, descrizione: String? = null, fondo: String? = null, specchio: Boolean = false) {
  val b = remember(nome) { Arte.prendi(nome) }
  Spacer(modifier.then(if (descrizione != null) Modifier.semantics { contentDescription = descrizione } else Modifier).size(b.width.dp, b.height.dp).drawBehind {
    if (fondo != null) timbra(Arte.prendi("fondi/$fondo"))
    timbra(b, specchio = specchio)
  })
}

/** Le lettere d'oro dei titoli: quattro toni della stessa scala, uno sotto l'altro, riga per riga. */
class LettereDoro(k: Int, riga: Int, fasce: List<Pair<Int, Int>>) : ShaderBrush() {
  private val shader = run {
    val b = Bitmap.createBitmap(1, riga * k, Bitmap.Config.ARGB_8888)
    var y = 0
    for ((tono, alta) in fasce) repeat(alta * k) { if (y < b.height) b.setPixel(0, y++, Vga.oro.argb(tono)) }
    piastrella(b)
  }
  override fun createShader(size: Size): androidx.compose.ui.graphics.Shader = shader
}
