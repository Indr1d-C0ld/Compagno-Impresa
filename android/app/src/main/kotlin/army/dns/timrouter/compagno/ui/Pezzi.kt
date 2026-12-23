package army.dns.timrouter.compagno.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import army.dns.timrouter.compagno.deposito.Negozio
import kotlin.math.max
import kotlin.math.min

val LocalNegozio = staticCompositionLocalOf<Negozio> { error("Manca il negozio") }

/* ---------- Disposizione ---------- */

/** Distanze di uno stesso valore, con ciò che avanza centrato sulla griglia. */
fun vano(n: Int) = Arrangement.spacedBy(n.dp)
fun alCentro(n: Int) = Arrangement.spacedBy(n.dp, CentroO)

@Composable fun Pila(modifier: Modifier = Modifier, vano: Int = 7, contenuto: @Composable ColumnScope.() -> Unit) = Column(modifier, vano(vano), content = contenuto)
/** Elementi in riga che vanno a capo. */
@Composable fun Fila(modifier: Modifier = Modifier, vano: Int = 4, destra: Boolean = false, contenuto: @Composable FlowRowScope.() -> Unit) =
  FlowRow(modifier, if (destra) Arrangement.spacedBy(vano.dp, androidx.compose.ui.Alignment.End) else vano(vano), vano(vano), itemVerticalAlignment = CentroV, content = contenuto)
@Composable fun Riga(modifier: Modifier = Modifier, vano: Int = 4, contenuto: @Composable RowScope.() -> Unit) = Row(modifier, vano(vano), CentroV, contenuto)

/**
 * Colonne uguali, larghe un numero pari di pixel del disegno: quel che avanza va alle prime, due pixel per una.
 * O si dice quante sono, o quanto è larga almeno ciascuna; con `riempi` quelle vuote tengono il posto. Con `pari` le altezze di una riga si pareggiano.
 */
@Composable fun Colonne(modifier: Modifier = Modifier, minimo: Int = 0, colonne: Int = 0, massimo: Int = 0, vano: Int = 3, riempi: Boolean = false, pari: Boolean = true, contenuto: @Composable () -> Unit) =
  Layout(contenuto, modifier) { figli, vincoli ->
    val k = Griglia.k
    val g = vano * k
    val w = vincoli.maxWidth
    val quante = if (colonne > 0) colonne else max(1, (w + g) / (minimo * k + g)).let { if (riempi) it else min(it, max(1, figli.size)) }
    var netto = max(0, w - g * (quante - 1))
    if (massimo > 0) netto = min(netto, massimo * k * quante)
    val unita = netto / (2 * k)
    val larghe = IntArray(quante) { (unita / quante + if (it < unita % quante) 1 else 0) * 2 * k }
    val inizio = Griglia.giu((w - larghe.sum() - g * (quante - 1)) / 2).takeIf { massimo > 0 } ?: 0
    val righe = figli.chunked(quante).map { r ->
      val alta = if (pari) r.withIndex().maxOf { (c, f) -> f.minIntrinsicHeight(larghe[c]) } else 0
      r.mapIndexed { c, f -> f.measure(Constraints(larghe[c], larghe[c], alta, Constraints.Infinity)) }
    }
    val alte = righe.map { r -> r.maxOf { it.height } }
    layout(w, alte.sum() + g * max(0, righe.size - 1)) {
      var y = 0
      righe.forEachIndexed { n, r ->
        var x = inizio
        r.forEachIndexed { c, f -> f.place(x, y); x += larghe[c] + g }
        y += alte[n] + g
      }
    }
  }

/** Azioni affiancate: due per riga sul telefono, una sola se è stretto stretto. */
@Composable fun Azioni(modifier: Modifier = Modifier, contenuto: @Composable () -> Unit) {
  val f = LocalForma.current
  if (f.largo) Colonne(modifier, minimo = 90, riempi = true, contenuto = contenuto) else Colonne(modifier, colonne = if (f.piccolo) 1 else 2, contenuto = contenuto)
}

/** Schede affiancate dove c'è posto, in colonna altrimenti. */
@Composable fun Schede(modifier: Modifier = Modifier, contenuto: @Composable () -> Unit) = Colonne(modifier, minimo = 210, vano = 6, pari = false, contenuto = contenuto)

/** Una barretta a destra, solo se c'è altro da scorrere. */
fun Modifier.barretta(s: ScrollState) = graphicsLayer().drawWithContent {
  drawContent()
  if (s.maxValue in 1..<Int.MAX_VALUE) {
    val k = Griglia.k.toFloat()
    val tutto = size.height + s.maxValue
    val alta = max(8 * k, Griglia.giu((size.height * size.height / tutto).toInt()).toFloat())
    val y = Griglia.giu(((size.height - alta) * s.value / s.maxValue).toInt()).toFloat()
    drawRect(Vga.ferro[1], Offset(size.width - 2 * k, 0f), Size(2 * k, size.height))
    drawRect(Vga.oro[7], Offset(size.width - 2 * k, y), Size(2 * k, alta))
  }
}

/* ---------- Tasti ---------- */

/** Un tocco senza sfumature di sistema; con la tastiera il fuoco si vede. */
@Composable fun Modifier.tocco(acceso: Boolean = true, etichetta: String? = null, interazione: MutableInteractionSource = remember { MutableInteractionSource() }, onClick: () -> Unit): Modifier {
  val fuoco by interazione.collectIsFocusedAsState()
  return clickable(interazione, null, acceso, etichetta, Role.Button, onClick).drawWithContent { drawContent(); if (fuoco) bordo(Vga.gelo[12], 2) }
}

enum class Tinta { base, oro, rosso, piatto }

@Composable fun Tasto(
  testo: String? = null, modifier: Modifier = Modifier, icona: String? = null, volto: String? = null, nota: String? = null, tinta: Tinta = Tinta.base, acceso: Boolean = true, premuto: Boolean? = null,
  piccolo: Boolean = false, stretto: Boolean = false, aSinistra: Boolean = false, titolo: String? = null, stile: TextStyle = Stili.secco, onClick: () -> Unit,
) {
  val tocco = remember { MutableInteractionSource() }
  val dito by tocco.collectIsPressedAsState()
  val giu = dito || premuto == true
  val alto = LocalForma.current.alto
  val fondo = when (tinta) { Tinta.base -> "tasto"; Tinta.oro -> "tasto-oro"; Tinta.rosso -> "tasto-rosso"; Tinta.piatto -> null }
  val colore = when { !acceso -> Vga.osso[11]; premuto == true -> Vga.oro[13]; tinta == Tinta.oro -> Vga.bruno[1]; else -> Vga.osso[14] }
  val ombra = when (tinta) { Tinta.oro -> if (dito) null else Vga.oro[12]; Tinta.rosso -> Vga.rosso[1]; else -> Vga.grigio[1] }
  val colNota = when { !acceso -> Vga.osso[9]; tinta == Tinta.oro -> Vga.bruno[2]; else -> Vga.osso[11] }
  val lati = if (piccolo) 5.dp else if (stretto) 4.dp else 7.dp
  Row(
    modifier.tocco(acceso, interazione = tocco, onClick = onClick)
      .semantics { if (titolo != null) contentDescription = titolo; if (premuto != null) selected = premuto }
      .drawBehind { if (fondo != null) incornicia(if (giu) "$fondo-giu" else fondo, 4); if (!acceso) retino() }
      .defaultMinSize(if (piccolo) alto else 0.dp, alto)
      .padding(start = lati, end = lati, top = if (giu) 5.dp else 4.dp, bottom = if (giu) 4.dp else 5.dp),
    if (aSinistra) vano(4) else alCentro(4), CentroV,
  ) {
    if (icona != null) Disegno("icone/$icona", Modifier.velo(!acceso))
    if (volto != null) Disegno("ritratti/$volto-24", Modifier.velo(!acceso), fondo = "nicchia-24")
    if (testo != null) Column(Modifier.weight(1f, fill = false)) {
      Ombrato(testo, ombra, stile = stile, colore = colore)
      if (nota != null) Ombrato(nota, ombra, stile = Stili.fitto, colore = colNota)
    }
  }
}

/** Il colore di un giocatore, da toccare. */
@Composable fun TastoPedina(n: Int, premuto: Boolean, titolo: String, onClick: () -> Unit) = Box(
  Modifier.tocco(onClick = onClick).semantics { contentDescription = titolo; selected = premuto }.cornice(if (premuto) "tasto-giu" else "tasto").size(LocalForma.current.alto), Centro,
) { Pedina(n) }

/** Un'azione che si legge come testo sottolineato. */
@Composable fun Filo(testo: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
  Box(modifier.tocco(onClick = onClick).defaultMinSize(minHeight = LocalForma.current.alto).padding(3.dp), Centro) { Rigato(testo, dy = 2) }

/* ---------- Riquadri ---------- */

@Composable fun Pannello(titolo: String? = null, icona: String? = null, modifier: Modifier = Modifier, oro: Boolean = false, vano: Int = 0, extra: (@Composable RowScope.() -> Unit)? = null, contenuto: @Composable ColumnScope.() -> Unit) =
  CompositionLocalProvider(LocalInchiostro provides SullaPietra) {
    Column(modifier.fillMaxWidth().cornice(if (oro) "cornice-oro" else "cornice", 8).padding(start = 11.dp, end = 11.dp, top = 10.dp, bottom = 11.dp)) {
      if (titolo != null) {
        Riga(Modifier.fillMaxWidth().rigo(sotto = true).padding(bottom = 4.dp)) {
          if (icona != null) Disegno("icone/$icona")
          TitoloDoro(titolo, Modifier.weight(1f))
          extra?.invoke(this)
        }
        Spacer(Modifier.size(5.dp))
      }
      Column(verticalArrangement = vano(vano), content = contenuto)
    }
  }

@Composable fun Pergamena(modifier: Modifier = Modifier, vano: Int = 7, contenuto: @Composable ColumnScope.() -> Unit) =
  CompositionLocalProvider(LocalInchiostro provides SullaCarta) { Column(modifier.fillMaxWidth().cornice("pergamena", 12).padding(11.dp), vano(vano), content = contenuto) }

/** Il filo di separazione dentro una pergamena o un pannello. */
@Composable fun Separa() { val carta = LocalInchiostro.current.carta; Spacer(Modifier.fillMaxWidth().heightIn(2.dp).rigo(carta)) }

@Composable fun Avviso(modifier: Modifier = Modifier, bene: Boolean = false, icona: String? = null, contenuto: @Composable ColumnScope.() -> Unit) {
  val c = if (bene) Vga.verde else Vga.rosso
  CompositionLocalProvider(LocalInchiostro provides Inchiostro(false, Vga.osso[14], Vga.osso[14], Vga.osso[14], Vga.osso[14])) {
    Row(modifier.fillMaxWidth().drawBehind { drawRect(c[2]); bordo(Vga.nero); bordo(c[7], da = 1) }.padding(horizontal = 7.dp, vertical = 6.dp), vano(4)) {
      if (icona != null) Disegno("icone/$icona")
      Column(Modifier.weight(1f), vano(3), content = contenuto)
    }
  }
}

/** Una striscia che attraversa lo schermo: guasti e richiami. */
@Composable fun Striscia(testo: String, modifier: Modifier = Modifier, azione: (@Composable () -> Unit)? = null) =
  Row(modifier.fillMaxWidth().drawBehind {
    val k = Griglia.k.toFloat()
    drawRect(Vga.rosso[4]); drawRect(Vga.rosso[8], size = Size(size.width, k)); drawRect(Vga.rosso[8], Offset(0f, size.height - k), Size(size.width, k))
  }.padding(horizontal = 7.dp, vertical = 5.dp), vano(5), CentroV) {
    Secco(testo, Modifier.weight(1f), Vga.osso[15])
    azione?.invoke()
  }

@Composable fun Gettone(testo: String, modifier: Modifier = Modifier, bene: Boolean? = null, onTogli: (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
  val (inchiostro, orlo) = when (bene) { true -> Vga.verde[14] to Vga.verde[6]; false -> Vga.rosso[14] to Vga.rosso[7]; null -> Vga.osso[13] to Vga.ferro[6] }
  Row((if (onClick != null) modifier.tocco(onClick = onClick) else modifier).drawBehind { drawRect(Vga.ferro[1]); bordo(Vga.nero); bordo(orlo, da = 1) }.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 3.dp), vano(3), CentroV) {
    Secco(testo, colore = inchiostro)
    if (onTogli != null) Box(Modifier.tocco(etichetta = "Togli $testo", onClick = onTogli).padding(start = 5.dp)) { Secco("×", colore = inchiostro) }
  }
}

/** Voce di un elenco: a sinistra il testo, a destra i comandi; un filo la separa da quella prima. */
@Composable fun VoceElenco(prima: Boolean, modifier: Modifier = Modifier, destra: (@Composable RowScope.() -> Unit)? = null, contenuto: @Composable ColumnScope.() -> Unit) {
  val carta = LocalInchiostro.current.carta
  Row((if (prima) modifier else modifier.rigo(carta).padding(top = 5.dp)).fillMaxWidth().padding(bottom = 3.dp), vano(5), CentroV) {
    Column(Modifier.weight(1f), content = contenuto)
    if (destra != null) Row(horizontalArrangement = vano(4), verticalAlignment = CentroV, content = destra)
  }
}

/* ---------- Finestre ---------- */

/** Le finestre aperte, dalla più vecchia. Stanno alla radice, così prendono tutto lo schermo e i colori della pietra. */
class Finestre { val aperte = mutableStateListOf<Any>(); internal val disegni = mutableMapOf<Any, @Composable () -> Unit>() }
val LocalFinestre = staticCompositionLocalOf { Finestre() }

@Composable fun Foglio(titolo: String, icona: String? = null, onChiudi: () -> Unit, contenuto: @Composable ColumnScope.() -> Unit) {
  val finestre = LocalFinestre.current
  val t by rememberUpdatedState(titolo)
  val i by rememberUpdatedState(icona)
  val chiudi by rememberUpdatedState(onChiudi)
  val dentro by rememberUpdatedState(contenuto)
  DisposableEffect(finestre) {
    val chi = Any()
    finestre.disegni[chi] = { CorniceFoglio(t, i, { chiudi() }) { dentro() } }
    finestre.aperte += chi
    onDispose { finestre.aperte -= chi; finestre.disegni -= chi }
  }
}

@Composable private fun CorniceFoglio(titolo: String, icona: String?, onChiudi: () -> Unit, contenuto: @Composable ColumnScope.() -> Unit) {
  BackHandler(onBack = onChiudi)
  val f = LocalForma.current
  val m = LocalMargini.current
  val alta = min(480, Griglia.giu(f.h * Griglia.k * 9 / 10) / Griglia.k)
  Box(Modifier.fillMaxSize().drawBehind { retino() }.pointerInput(Unit) { detectTapGestures { onChiudi() } }.padding(top = m.sopra, bottom = m.sotto), Centro) {
    Column(
      Modifier.width(min(360, f.w).dp).heightIn(max = alta.dp).pointerInput(Unit) { detectTapGestures { } }.semantics { paneTitle = titolo }.cornice("cornice-oro", 8).padding(7.dp),
    ) {
      Row(Modifier.fillMaxWidth().rigo(sotto = true).padding(start = 4.dp, end = 1.dp, bottom = 2.dp), vano(4), CentroV) {
        if (icona != null) Disegno("icone/$icona")
        TitoloDoro(titolo, Modifier.weight(1f))
        Tasto(icona = "no", tinta = Tinta.piatto, titolo = "Chiudi", onClick = onChiudi)
      }
      val s = rememberScrollState()
      Column(Modifier.barretta(s).verticalScroll(s).padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 6.dp), vano(7), content = contenuto)
    }
  }
}

/** Disegna l'app e, sopra, le finestre. Chi sta sotto non si legge con il lettore di schermo. */
@Composable fun ConFinestre(contenuto: @Composable () -> Unit) {
  val finestre = remember { Finestre() }
  CompositionLocalProvider(LocalFinestre provides finestre) {
    Box(Modifier.fillMaxSize()) {
      Box(if (finestre.aperte.isEmpty()) Modifier.fillMaxSize() else Modifier.fillMaxSize().clearAndSetSemantics { }) { contenuto() }
      finestre.aperte.toList().forEachIndexed { n, chi ->
        androidx.compose.runtime.key(chi) {
          val sotto = n < finestre.aperte.size - 1
          Box(if (sotto) Modifier.fillMaxSize().clearAndSetSemantics { } else Modifier.fillMaxSize()) { finestre.disegni[chi]?.invoke() }
        }
      }
    }
  }
}

/* ---------- Segnapunti ---------- */

val PEDINE get() = listOf(Vga.rosso[8], Vga.blu[8], Vga.verde[9], Vga.oro[11], Vga.viola[9])
@Composable fun Pedina(giocatore: Int, modifier: Modifier = Modifier) = Spacer(modifier.size(8.dp).drawBehind {
  val k = Griglia.k.toFloat()
  drawRect(PEDINE[(giocatore - 1).mod(5)]); bordo(Vga.nero)
  drawRect(Vga.grigio[14], Offset(k, k), Size(6 * k, k)); drawRect(Vga.grigio[14], Offset(k, k), Size(k, 6 * k))
})

/** Corpo («cuore») o Mente («goccia»): il numero e una fila di segni, sei per riga. */
@Composable fun Segni(cuore: Boolean, n: Int, max: Int, modifier: Modifier = Modifier, fila: Boolean = true, perRiga: Int = 6) {
  val nome = if (cuore) "cuore" else "goccia"
  Row(modifier.clearAndSetSemantics { contentDescription = "${if (cuore) "Corpo" else "Mente"} $n su $max" }, vano(3), CentroV) {
    Box(Modifier.defaultMinSize(minWidth = 7.dp)) { Testo("$n", Modifier.align(androidx.compose.ui.Alignment.CenterEnd), Stili.voce, if (cuore) Vga.rosso[12] else Vga.blu[12]) }
    if (fila && max in 1..12) {
      val righe = (max + perRiga - 1) / perRiga
      Spacer(Modifier.size((min(max, perRiga) * 8 - 1).dp, (righe * 8 - 1).dp).drawBehind {
        val k = Griglia.k
        repeat(max) { timbra(Arte.prendi("segni/$nome-${if (it < n) "pieno" else "vuoto"}"), it % perRiga * 8 * k, it / perRiga * 8 * k) }
      })
    }
  }
}

/* ---------- Moduli ---------- */

@Composable fun Passo(nome: String, v: Int, min: Int = 0, max: Int = 99, icona: String? = null, modifier: Modifier = Modifier, onCambia: (Int) -> Unit) =
  Riga(modifier.fillMaxWidth(), 3) {
    if (icona != null) Disegno("icone/$icona")
    Secco(nome, Modifier.weight(1f))
    Tasto("−", piccolo = true, acceso = v > min, titolo = "$nome: meno uno", stile = Stili.voce) { onCambia(v - 1) }
    Box(Modifier.defaultMinSize(minWidth = 18.dp), Centro) { Testo("$v", stile = Stili.voce) }
    Tasto("+", piccolo = true, acceso = v < max, titolo = "$nome: più uno", stile = Stili.voce) { onCambia(v + 1) }
  }

class Opzione<T>(val v: T, val t: String, val nota: String? = null)
@Composable fun <T> Scelta(nome: String, v: T, voci: List<Opzione<T>>, modifier: Modifier = Modifier, muto: Boolean = false, perRiga: Int = 0, onCambia: (T) -> Unit) =
  Column(modifier.fillMaxWidth(), vano(2)) {
    if (!muto) Secco(nome)
    val largo = LocalForma.current.largo
    Colonne(Modifier.fillMaxWidth(), colonne = if (perRiga > 0) perRiga else if (voci.size >= 4 && !largo) 2 else voci.size, vano = 2) {
      for (x in voci) Tasto(x.t, nota = x.nota, premuto = v == x.v, stretto = !largo, titolo = null) { onCambia(x.v) }
    }
  }

@Composable fun Spunta(testo: String, v: Boolean, nota: String? = null, modifier: Modifier = Modifier, onCambia: (Boolean) -> Unit) {
  val tocco = remember { MutableInteractionSource() }
  val fuoco by tocco.collectIsFocusedAsState()
  Row(modifier.fillMaxWidth().toggleable(v, tocco, null, role = Role.Checkbox, onValueChange = onCambia).defaultMinSize(minHeight = LocalForma.current.alto), vano(5), CentroV) {
    Box(Modifier.size(20.dp).cornice("incavo").drawBehind { if (fuoco) bordo(Vga.gelo[12], 2) }, Centro) { if (v) Disegno("icone/fiducia") }
    Column(Modifier.weight(1f)) { Testo(testo); if (nota != null) Tenue(nota) }
  }
}

/** Campo di testo che salva quando si esce: scrivere non riempie la cronologia di Annulla. */
@Composable fun Campo(nome: String, v: String, modifier: Modifier = Modifier, righe: Int = 1, segnaposto: String = "", numero: Boolean = false, onCambia: (String) -> Unit) =
  Column(modifier.fillMaxWidth(), vano(2)) {
    Secco(nome, Modifier.clearAndSetSemantics { })
    var t by remember { mutableStateOf(v) }
    var scritto by remember { mutableStateOf(v) }
    LaunchedEffect(v) { if (v != scritto) { scritto = v; t = v } }
    val salva by rememberUpdatedState { if (t != scritto) { scritto = t; onCambia(t) } }
    DisposableEffect(Unit) { onDispose { salva() } }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { salva() }
    Scrittura(t, { t = it }, Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) salva() }.semantics { contentDescription = nome }, righe, segnaposto, numero)
  }

/** La casella in cui si scrive, da sola. */
@Composable fun Scrittura(t: String, onCambia: (String) -> Unit, modifier: Modifier = Modifier, righe: Int = 1, segnaposto: String = "", numero: Boolean = false) {
  var fuoco by remember { mutableStateOf(false) }
  val messa = LocalFocusManager.current
  BasicTextField(
    t, onCambia, modifier.onFocusChanged { fuoco = it.isFocused }, textStyle = Stili.corpo.copy(color = Vga.osso[13]), singleLine = righe == 1, minLines = righe, maxLines = if (righe == 1) 1 else 8,
    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, keyboardType = if (numero) KeyboardType.Number else KeyboardType.Text, imeAction = if (righe == 1) ImeAction.Done else ImeAction.Default),
    keyboardActions = KeyboardActions(onDone = { messa.clearFocus() }), cursorBrush = SolidColor(Vga.oro[13]),
  ) { campo ->
    Box(Modifier.drawBehind { incornicia(if (fuoco) "incavo-oro" else "incavo", 4) }.defaultMinSize(minHeight = LocalForma.current.alto).padding(horizontal = 7.dp, vertical = 6.dp), if (righe == 1) SinistraMezzo else androidx.compose.ui.Alignment.TopStart) {
      if (t.isEmpty() && segnaposto.isNotEmpty()) Testo(segnaposto, colore = Vga.ferro[8], righe = if (righe == 1) 1 else Int.MAX_VALUE)
      campo()
    }
  }
}

/** Una tendina che si apre e si chiude sul posto. */
@Composable fun Piega(testo: String, aperta: Boolean = false, contenuto: @Composable ColumnScope.() -> Unit) {
  var apri by remember { mutableStateOf(aperta) }
  Column {
    Filo((if (apri) "− " else "+ ") + testo, Modifier.semantics { stateDescription = if (apri) "Aperto" else "Chiuso" }) { apri = !apri }
    if (apri) Column(Modifier.fillMaxWidth(), vano(4), content = contenuto)
  }
}

/** Un nome che comincia con l'articolo, dentro una frase. */
private val ARTICOLO = Regex("^(Il|Lo|La|L'|I|Gli|Le)(?=[ A-Z])")
fun minuscolo(n: String) = ARTICOLO.replace(n) { it.value.lowercase() }
/** «a» davanti a un nome: al Re, alla Regina, agli Spettri. */
private val PREPOSIZIONI = mapOf("Il" to "al", "Lo" to "allo", "La" to "alla", "L'" to "all'", "I" to "ai", "Gli" to "agli", "Le" to "alle")
fun aChi(n: String) = ARTICOLO.find(n)?.let { PREPOSIZIONI.getValue(it.value) + n.drop(it.value.length) } ?: "a $n"

/* ---------- Pezzi composti ---------- */

/** Un ritratto o un mobile nella sua nicchia, con il filo d'oro. */
@Composable fun Quadretto(nome: String, grande: Boolean = true, modifier: Modifier = Modifier) = Box(modifier.cornice("incavo-oro", 4, piena = false).padding(4.dp)) {
  Disegno(if (grande) nome else "$nome-40", fondo = if (grande) "nicchia" else "nicchia-40")
}
/** Intestazione di una pergamena: il quadretto e accanto chi è o che cosa succede. */
@Composable fun Capo(quadro: String, grande: Boolean = true, contenuto: @Composable ColumnScope.() -> Unit) =
  Row(Modifier.fillMaxWidth(), vano(6), CentroV) { Quadretto(quadro, grande); Column(Modifier.weight(1f), vano(2), content = contenuto) }

/** Un passo numerato della guida. */
@Composable fun Punto(n: Int, titolo: String? = null, contenuto: @Composable ColumnScope.() -> Unit = {}) =
  Row((if (n == 1) Modifier else Modifier.rigo(true).padding(top = 6.dp)).fillMaxWidth().padding(bottom = 5.dp), vano(5)) {
    Testo("$n", Modifier.width(16.dp), Stili.voce, Vga.sangue)
    Column(Modifier.weight(1f), vano(3)) { if (titolo != null) Titolo3(titolo); contenuto() }
  }

/** Una casella di catalogo: disegno sopra, nome sotto. */
@Composable fun Casella(disegno: String, nome: String, nota: String? = null, acceso: Boolean = true, fondo: Boolean = true, onClick: () -> Unit) {
  val tocco = remember { MutableInteractionSource() }
  val dito by tocco.collectIsPressedAsState()
  Column(
    Modifier.tocco(acceso, interazione = tocco, onClick = onClick).cornice(if (dito) "incavo-oro" else "incavo").velo(!acceso).padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 5.dp), vano(2), CentroO,
  ) {
    Disegno(disegno, fondo = if (fondo) "nicchia-40" else null)
    // «dell'alchimista» non sta in una casella: si va a capo dopo l'apostrofo, non a metà parola.
    TestoStretto(nome.replace("'", "'\u200B"), colore = Vga.osso[13])
    if (nota != null) TestoStretto(nota, colore = Vga.ferro[10])
  }
}
@Composable fun Catalogo(modifier: Modifier = Modifier, contenuto: @Composable () -> Unit) = Colonne(modifier, minimo = 58, riempi = true, contenuto = contenuto)

/** Una scelta fra tante: si vede quella di adesso, un tocco apre l'elenco. */
@Composable fun <T> Tendina(nome: String, v: T, voci: List<Opzione<T>>, onCambia: (T) -> Unit) {
  var apri by remember { mutableStateOf(false) }
  Column(Modifier.fillMaxWidth(), vano(2)) {
    Secco(nome)
    Row(
      Modifier.tocco(etichetta = "Cambia") { apri = true }.fillMaxWidth().cornice("incavo").defaultMinSize(minHeight = LocalForma.current.alto).padding(horizontal = 7.dp, vertical = 6.dp), vano(4), CentroV,
    ) { Testo(voci.firstOrNull { it.v == v }?.t ?: "", Modifier.weight(1f), colore = Vga.osso[13]); Testo("+", stile = Stili.voce, colore = Vga.oro[13]) }
  }
  if (apri) Foglio(nome, onChiudi = { apri = false }) { for (x in voci) Tasto(x.t, Modifier.fillMaxWidth(), premuto = x.v == v, aSinistra = true) { apri = false; onCambia(x.v) } }
}
