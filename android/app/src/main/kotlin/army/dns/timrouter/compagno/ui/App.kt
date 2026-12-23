package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import army.dns.timrouter.compagno.deposito.Negozio
import kotlinx.coroutines.launch

/** Allarga un pezzo oltre i margini di chi lo contiene, `n` pixel per lato. */
fun Modifier.sborda(n: Int) = layout { m, c ->
  val d = n * Griglia.k
  val p = m.measure(c.copy(minWidth = (c.minWidth + 2 * d).coerceAtMost(c.maxWidth + 2 * d), maxWidth = c.maxWidth + 2 * d))
  layout((p.width - 2 * d).coerceAtLeast(0), p.height) { p.place(-d, 0) }
}

/* ---------- File ---------- */

/** Esportare e importare passando dal selettore di file del telefono. */
class Uscite { var errore by mutableStateOf<String?>(null); var esporta: (id: String?, nome: String) -> Unit = { _, _ -> }; var esportaDiario: () -> Unit = {}; var importa: () -> Unit = {} }
val LocalUscite = staticCompositionLocalOf { Uscite() }

@Composable private fun uscite(g: Negozio): Uscite {
  val u = remember { Uscite() }
  val giro = rememberCoroutineScope()
  var quale by rememberSaveable { mutableStateOf<String?>(null) }
  fun <I> ManagedActivityResultLauncher<I, Uri?>.via(x: I) { u.errore = null; try { launch(x) } catch (_: Exception) { u.errore = "Su questo dispositivo manca un'app per scegliere i file." } }
  val partita = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { if (it != null) g.esporta(quale, it) }
  val diario = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { if (it != null) g.esportaDiario(it) }
  val apri = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) giro.launch { u.errore = g.importa(it) } }
  u.esporta = { id, nome -> quale = id ?: g.p?.id; partita.via(nomeFile(nome)) }
  u.esportaDiario = { g.p?.let { diario.via(nomeDiario(it.nome)) } }
  u.importa = { apri.via(arrayOf("*/*")) }
  return u
}

/* ---------- Radice ---------- */

@Composable fun App(g: Negozio) = Radice(g) { scrive -> if (g.pronto) ConFinestre { key(g.p?.id) { Schermo(g, scrive) } } }

/** La griglia di pixel, i margini del telefono e la partita, per tutto ciò che sta dentro. */
@Composable fun Radice(g: Negozio, contenuto: @Composable (scrive: Boolean) -> Unit) {
  val densita = LocalDensity.current
  val verso = LocalLayoutDirection.current
  val barre = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val tasti = WindowInsets.ime
  val scrive by remember { derivedStateOf { tasti.getBottom(densita) > 0 } }
  // Chi chiude la tastiera ha finito di scrivere: il campo perde il fuoco e salva.
  val messa = LocalFocusManager.current
  LaunchedEffect(scrive) { if (!scrive) messa.clearFocus() }
  BoxWithConstraints(Modifier.fillMaxSize().drawBehind { drawRect(Vga.nero) }) {
    val sx = barre.getLeft(densita, verso)
    val largo = constraints.maxWidth - sx - barre.getRight(densita, verso)
    val (k, forma) = Griglia.misura(largo, constraints.maxHeight, densita.density, Taglia.valueOf(g.taglia), soglia = g.p == null)
    if (Griglia.k != k) Griglia.k = k
    SchermoPieno(forma.h < 300)
    val margini = Margini((Griglia.su(barre.getTop(densita)) / k).dp, if (scrive) 0.dp else (Griglia.su(barre.getBottom(densita)) / k).dp)
    CompositionLocalProvider(LocalDensity provides Density(k.toFloat(), 1f), LocalForma provides forma, LocalMargini provides margini, LocalNegozio provides g, LocalUscite provides uscite(g)) {
      // La larghezza si arrotonda in su a un numero pari di pixel del disegno: al bordo destro ne avanza al massimo mezzo.
      Box(Modifier.fillMaxSize().muro().imePadding().layout { m, c ->
        val w = -Math.floorDiv(-largo, 2 * k) * 2 * k
        val p = m.measure(Constraints.fixed(w, c.maxHeight))
        layout(c.maxWidth, c.maxHeight) { p.place(sx, 0) }
      }) { contenuto(scrive) }
    }
  }
}

@Composable fun Schermo(g: Negozio, scrive: Boolean) {
  val p = g.p
  var regole by remember { mutableStateOf(false) }
  if (regole) RegoleECarte { regole = false }
  if (p == null) return Box(Modifier.fillMaxSize()) { Soglia { regole = true }; Guasto(g, Modifier.padding(top = LocalMargini.current.sopra)) }

  var opzioni by remember { mutableStateOf(false) }
  var vista by remember { mutableStateOf(Vista.guida) }
  val i = p.impresa
  val f = LocalForma.current
  LaunchedEffect(p.luogo, i?.fase, i?.turno, i?.procedura?.javaClass, i?.duello != null) { vista = Vista.guida }
  BackHandler(vista != Vista.guida && p.luogo == Luogo.dungeon) { vista = Vista.guida }
  SchermoAcceso(p.luogo == Luogo.dungeon)
  CompositionLocalProvider(LocalOpzioni provides p.opzioni) {
    Column(Modifier.fillMaxSize()) {
      // Largo ma basso (un telefono girato): annulla e ripeti salgono nella testata, e la barra in fondo sparisce.
      val inTesta = f.largo && f.h < 300
      Testata(g, p, inTesta, { regole = true }) { opzioni = true }
      Guasto(g)
      Box(Modifier.weight(1f).fillMaxWidth()) {
        val b = p.bozza
        when {
          g.inciampo != null -> Pagina(null) { Inceppato(g) }
          p.luogo == Luogo.preparazione && b != null -> Pagina(b.passo) { Preparazione(p, b) }
          p.luogo == Luogo.dungeon && i != null -> Tavolo(p, vista)
          p.luogo == Luogo.citta -> Pagina(null) { InCitta(p) }
        }
      }
      if (!scrive && !inTesta) Strumenti(g, p, vista) { vista = it }
    }
    if (opzioni) Opzioni(p) { opzioni = false }
  }
}

/** Quanto lasciare in fondo a ciò che scorre: lo spazio dei gesti, se non c'è già una barra che lo occupa. */
@Composable fun sottoTutto() = LocalForma.current.let { f -> if (f.largo && f.h < 300) LocalMargini.current.sotto else 0.dp }

/** Preparazione e città: una colonna larga al massimo 500 pixel, al centro. */
@Composable private fun Pagina(chiave: Any?, contenuto: @Composable ColumnScope.() -> Unit) {
  val s = rememberScrollState()
  LaunchedEffect(chiave) { s.scrollTo(0) }
  Box(Modifier.fillMaxSize().verticalScroll(s), CentroAlto) { Column(Modifier.width(minOf(500, LocalForma.current.w).dp).padding(horizontal = 5.dp, vertical = 6.dp).padding(bottom = sottoTutto()), vano(7), content = contenuto) }
}

@Composable private fun Guasto(g: Negozio, modifier: Modifier = Modifier) {
  val u = LocalUscite.current
  g.guasto?.let { Striscia("Il salvataggio non riesce ($it). Esportate la partita prima di chiudere.", modifier) { g.p?.let { p -> Tasto("Esporta", piccolo = true) { u.esporta(null, p.nome) } } } }
}

@Composable private fun Testata(g: Negozio, p: Partita, passi: Boolean, onRegole: () -> Unit, onOpzioni: () -> Unit) {
  val f = LocalForma.current
  val i = p.impresa
  val dungeon = p.luogo == Luogo.dungeon && i != null
  val c = p.campagna
  Row(Modifier.fillMaxWidth().drawBehind { incornicia("barra", 4) }.padding(start = 6.dp, end = 3.dp, top = 4.dp + LocalMargini.current.sopra, bottom = 4.dp), vano(3), CentroV) {
    Column(Modifier.weight(1f)) {
      TitoloDoro(if (dungeon) i!!.missione.titolo else p.nome, piccolo = !f.largo, righe = 1)
      Testo(
        when {
          dungeon -> "Round ${i!!.round}${if (c != null && !i.caccia) ", impresa ${minOf(c.totale, c.fatte + if (i.epilogo != null) 0 else 1)} di ${c.totale}" else ""}. ${i.registro.lastOrNull()?.testo.orEmpty()}"
          p.luogo == Luogo.citta -> "In città"
          else -> "Preparazione"
        },
        Modifier.padding(top = if (f.basso) 0.dp else 1.dp), if (f.basso) Stili.fitto else Stili.corpo, Vga.ferro[10], 1,
      )
    }
    if (passi) g.storia?.let { s ->
      Linguetta("Annulla", "annulla", acceso = s.puoAnnullare, nota = s.passo.cosa.takeIf { _ -> s.puoAnnullare }) { g.annulla() }
      if (s.puoRipetere) Linguetta("Ripeti", "annulla", specchio = true) { g.ripeti() }
    }
    Tasto(icona = "libro", tinta = Tinta.piatto, titolo = "Regole e carte", onClick = onRegole)
    Tasto(icona = "opzioni", tinta = Tinta.piatto, titolo = "Opzioni", onClick = onOpzioni)
  }
}

@Composable private fun Strumenti(g: Negozio, p: Partita, vista: Vista, onVista: (Vista) -> Unit) {
  val s = g.storia ?: return
  val f = LocalForma.current
  val i = p.impresa
  val viste = if (f.largo || p.luogo != Luogo.dungeon) emptyList() else Vista.entries.filter { it != Vista.mappa || (p.opzioni.mappa && i?.modo != Modo.libretto) }
  val cosa = if (s.puoAnnullare) s.passo.cosa else null
  Box(Modifier.fillMaxWidth().drawBehind { incornicia("barra", 4) }.padding(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 4.dp + LocalMargini.current.sotto), Centro) {
    if (f.largo) Row(horizontalArrangement = vano(2)) {
      Linguetta("Annulla", "annulla", acceso = cosa != null, nota = cosa) { g.annulla() }
      if (s.puoRipetere) Linguetta("Ripeti", "annulla", specchio = true) { g.ripeti() }
    } else Colonne(colonne = viste.size + if (s.puoRipetere) 2 else 1, vano = 2) {
      for (v in viste) Linguetta(v.nome, v.icona, scelta = vista == v, conto = if (v == Vista.mostri) i?.mostri?.size ?: 0 else 0) { onVista(v) }
      Linguetta("Annulla", "annulla", acceso = cosa != null) { g.annulla() }
      if (s.puoRipetere) Linguetta("Ripeti", "annulla", specchio = true) { g.ripeti() }
    }
  }
}

@Composable private fun Linguetta(testo: String, icona: String, scelta: Boolean = false, acceso: Boolean = true, nota: String? = null, conto: Int = 0, specchio: Boolean = false, onClick: () -> Unit) {
  val f = LocalForma.current
  val colore = when { !acceso -> Vga.ferro[6]; scelta -> Vga.oro[14]; else -> Vga.ferro[11] }
  val m = Modifier.tocco(acceso, etichetta = nota?.let { "Annulla: $it" }, onClick = onClick).semantics(true) { if (scelta) selected = true }.drawBehind { if (scelta) incornicia("incavo-oro", 4) }
  val segno: @Composable () -> Unit = { Disegno("icone/$icona", Modifier.velo(!acceso), specchio = specchio) }
  val numero: @Composable (Modifier) -> Unit = { mm -> if (conto > 0) Box(mm.drawBehind { drawRect(Vga.rosso[7]); bordo(Vga.nero) }.padding(start = 3.dp, end = 2.dp, top = 2.dp, bottom = 1.dp).clearAndSetSemantics { contentDescription = "$conto in campo" }) { Secco("$conto", colore = Vga.osso[15]) } }
  if (f.largo) Row(m.defaultMinSize(100.dp, 23.dp).padding(horizontal = 4.dp), alCentro(5), CentroV) { segno(); Testo(testo, stile = Stili.fitto, colore = colore); if (nota != null) Testo(nota, Modifier.widthIn(max = 240.dp), Stili.fitto, Vga.ferro[10], 1) }
  else if (f.basso) Row(m.defaultMinSize(minHeight = 23.dp), alCentro(3), CentroV) { segno(); numero(Modifier); Testo(testo, stile = Stili.fitto, colore = colore, righe = 1) }
  else Box(m) {
    Column(Modifier.fillMaxWidth().defaultMinSize(minHeight = 32.dp).padding(vertical = 2.dp), vano(1), CentroO) { segno(); Testo(testo, stile = Stili.fitto, colore = colore, righe = 1) }
    numero(Modifier.align(CentroAlto).offset(x = 10.dp, y = 1.dp))
  }
}

/** Finché siamo nel dungeon lo schermo non si spegne: il telefono sta sul tavolo e si guarda fra un turno e l'altro. */
@Composable private fun SchermoAcceso(si: Boolean) {
  val v = LocalView.current
  DisposableEffect(si) { v.keepScreenOn = si; onDispose { v.keepScreenOn = false } }
}

/** Con il telefono in orizzontale ogni riga conta: la barra di stato si nasconde e torna trascinando dal bordo. */
@Composable private fun SchermoPieno(si: Boolean) {
  val finestra = LocalActivity.current?.window ?: return
  LaunchedEffect(si) {
    WindowCompat.getInsetsController(finestra, finestra.decorView).run {
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      if (si) hide(WindowInsetsCompat.Type.statusBars()) else show(WindowInsetsCompat.Type.statusBars())
    }
  }
}

/** L'ultima volta una schermata si è rotta: la partita è salva, si torna indietro di un passo invece di rompersi di nuovo. */
@Composable private fun Inceppato(g: Negozio) {
  val u = LocalUscite.current
  Pergamena {
    Titolo1("Qualcosa si è inceppato")
    Testo("La partita è salvata fino all'ultimo passo. Tornate indietro di uno e riprovate per un'altra strada.")
    if (g.storia?.puoAnnullare == true) Tasto("Annulla l'ultimo passo", Modifier.fillMaxWidth(), icona = "annulla", tinta = Tinta.oro) { g.annulla() }
    Azioni {
      Tasto("Riprova così") { g.riprova() }
      Tasto("Esporta la partita") { g.p?.let { u.esporta(null, it.nome) } }
      Tasto("Alla soglia") { g.chiudi() }
    }
    g.inciampo?.let { Nota(it) }
  }
}
