package army.dns.timrouter.compagno.motore

import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/* ---------- Dadi ---------- */

/** Le sei facce del dado da combattimento, nell'ordine teschi, scudi bianchi, scudi neri. */
fun facceDado(d: Dado): List<Faccia> = List(d.teschi) { Faccia.teschio } + List(d.bianchi) { Faccia.bianco } + List(d.neri) { Faccia.nero }
fun facciaDa(n: Int, d: Dado): Faccia = facceDado(d).getOrNull(n - 1) ?: Faccia.nero

/** "2d6" → 2: quanti dadi si tirano. */
fun quantiDadi(dado: String): Int = dado.substringBefore('d').toIntOrNull()?.takeIf { it != 0 } ?: 1

/** Divisione arrotondata in su (Math.ceilDiv manca nei telefoni più vecchi). */
internal fun diviso(a: Int, b: Int) = -Math.floorDiv(-a, b)
internal fun stringi(n: Int, a: Int, b: Int) = min(b, max(a, n))

/* ---------- Fama e campagna ---------- */

fun famaMedia(fame: List<Int>) = if (fame.isEmpty()) 0 else diviso(fame.sum(), fame.size)

data class Difficolta(val media: Int, val dd: Int, val ad: Int, val trappole: Int, val bp: Int, val eroeInPiu: Boolean, val gemello: Boolean, val righe: List<String>)
fun difficolta(media: Int) = Difficolta(
  media, dd = if (media >= 2) 1 else 0, ad = if (media >= 3) 1 else 0, trappole = if (media >= 4) 1 else 0, bp = if (media >= 5) 1 else 0,
  eroeInPiu = media >= 6, gemello = media >= 7,
  righe = CAMPAGNA.difficolta.filter { media >= it.fama }.map { it.testo },
)
fun inGioco(p: Partita) = p.eroi.filter { it.stato != StatoEroe.ritirato }
/** Gli eroi in piedi. */
fun attivi(p: Partita) = p.eroi.filter { it.stato == StatoEroe.attivo }
fun difficoltaDi(p: Partita) = difficolta(famaMedia(inGioco(p).map { it.fama }))
fun durataCampagna(dado: Int) = diviso(dado, 2) + 6
fun pianoDelMale(d1: Int, d2: Int) = CAMPAGNA.piani.getOrNull(d1 - 1)?.getOrNull(diviso(d2, 2) - 1) ?: ""
fun ricompensa(dado: Int) = CAMPAGNA.ricompense.first { dado in it.da..it.a }

/* ---------- Mazzo e tabellone ---------- */

fun eroiPerMazzo(p: Partita) = stringi(inGioco(p).size + if (difficoltaDi(p).eroeInPiu) 1 else 0, 1, 6)
fun rigaMazzo(eroi: Int) = CAMPAGNA.mazzo[stringi(eroi, 1, 6) - 1]

data class ContoMazzo(val base: Int, val perStanza: Int, val eroi: Int, val totale: Int?, val centro: Int, val piccole: Int, val altre: Int?)
fun contoMazzo(p: Partita, b: Bozza): ContoMazzo {
  val eroi = eroiPerMazzo(p)
  val r = rigaMazzo(eroi)
  val totale = b.extra?.let { r.base + it + 4 }
  val centro = if (b.teschi.centro == true) eroi else 0
  val piccole = listOf(b.teschi.a, b.teschi.b).count { it == true }
  return ContoMazzo(r.base, r.perStanza, eroi, totale, centro, piccole, totale?.let { it - centro - piccole })
}

fun stanzaVuota() = Stanza(StatoStanza.pietra, 0, false, emptyList(), emptyList())
fun stanzeVuote(): Map<String, Stanza> = STANZE.associateWith { stanzaVuota() }

/** Propone una disposizione compatta: stanza iniziale a caso, carte nelle stanze più vicine. `caso` restituisce [0,1). */
fun disponi(p: Partita, b: Bozza, inizio: String? = null, caso: () -> Double): Map<String, Stanza> {
  val conto = contoMazzo(p, b)
  val normali = STANZE.filter { it != CENTRALE && it !in PICCOLE }
  val partenza = inizio?.takeIf { it in normali } ?: normali[floor(caso() * normali.size).toInt()]
  val out = stanzeVuote()
  out.getValue(partenza).stato = StatoStanza.partenza
  fun metti(s: String, n: Int) { if (n > 0) { out.getValue(s).stato = StatoStanza.coperta; out.getValue(s).carte = n } }
  metti(CENTRALE, conto.centro)
  metti(PICCOLE[0], if (b.teschi.a == true) 1 else 0)
  metti(PICCOLE[1], if (b.teschi.b == true) 1 else 0)
  val c0 = CENTRI.getValue(partenza)
  val ordine = normali.filter { it != partenza }
    .map { s -> val c = CENTRI.getValue(s); s to hypot(c.x - c0.x, c.y - c0.y) + caso() * 7 }
    .sortedBy { it.second }.map { it.first }
  var resto = conto.altre ?: 0
  val servono = diviso(resto, conto.perStanza)
  val scelte = ordine.take(max(0, max(servono, min(ordine.size, servono + floor(caso() * 3).toInt()))))
  // Una carta a stanza, poi si riempie: nessuna stanza scelta resta vuota.
  repeat(conto.perStanza) { for (s in scelte) if (resto > 0) { metti(s, out.getValue(s).carte + 1); resto-- } }
  return out
}

/** Dove possono dare le due porte della stanza iniziale. */
fun porteIniziali(stanze: Map<String, Stanza>): List<String> {
  val inizio = statoMappa(stanze).partenza ?: return emptyList()
  return VICINE.getValue(inizio).filter { stanze[it]?.stato == StatoStanza.coperta } + if (inizio in SUL_CORRIDOIO) listOf(CORRIDOIO) else emptyList()
}

data class StatoMappa(val coperte: List<String>, val carte: Int, val esplorate: List<String>, val partenza: String?, val senzaPorta: List<String>)
fun statoMappa(stanze: Map<String, Stanza>): StatoMappa {
  val coperte = stanze.filterValues { it.stato == StatoStanza.coperta }
  return StatoMappa(
    coperte = coperte.keys.toList(), carte = coperte.values.sumOf { it.carte },
    esplorate = stanze.filterValues { it.stato == StatoStanza.esplorata }.keys.toList(),
    partenza = stanze.entries.firstOrNull { it.value.stato == StatoStanza.partenza }?.key,
    senzaPorta = coperte.filterValues { !it.porta }.keys.toList(),
  )
}
/** Le porte nuove sono facoltative quando ogni stanza con carte ha già una porta nota. */
fun tuttoRaggiungibile(i: Impresa) = statoMappa(i.stanze).senzaPorta.isEmpty()
/** Una porta segreta si trova solo se non esiste altro modo di andare avanti. */
fun bloccati(i: Impresa): Boolean {
  val m = statoMappa(i.stanze)
  return m.coperte.isNotEmpty() && m.senzaPorta.size == m.coperte.size && i.porteCorridoio == 0
}

/* ---------- Eroi ---------- */

fun classe(e: Eroe) = CLASSI.trova(e.classe) ?: CLASSI[4]
fun vivo(e: Eroe?) = e?.stato == StatoEroe.attivo
fun arma(e: Eroe): Oggetto? = e.zaino.firstOrNull { it.tipo == TipoOggetto.arma && it.usato } ?: e.zaino.firstOrNull { it.tipo == TipoOggetto.arma }
fun haAbilita(e: Eroe, id: String) = e.abilita.any { it.id == id }
fun sotto(e: Eroe) = e.bp * 2 <= e.bpMax

enum class Disinnesco { nano, attrezzi }
fun disinnesca(e: Eroe): Disinnesco? = when {
  classe(e).disinnesca == true -> Disinnesco.nano
  e.zaino.any { it.rif == "attrezzi" } -> Disinnesco.attrezzi
  else -> null
}
/** Il nano fallisce con lo scudo nero, chi usa gli attrezzi con il teschio. */
fun disinnescoFallito(come: Disinnesco, f: Faccia) = f == if (come == Disinnesco.nano) Faccia.nero else Faccia.teschio
fun artefattiDi(e: Eroe) = e.zaino.count { it.eArtefatto }
fun artefattiInGioco(p: Partita) = inGioco(p).sumOf { artefattiDi(it) }
fun eroeDiTurno(p: Partita): Eroe? = p.impresa?.let { i -> i.ordine.getOrNull(i.turno)?.let { id -> p.eroi.firstOrNull { it.id == id } } }
fun vietatoA(o: Oggetto, e: Eroe) = o.vietato?.contains(e.classe) == true || (o.solo != null && e.classe !in o.solo)

data class VoceDadi(val chiave: String, val nome: String, val v: Int, val attiva: Boolean = true, val scelta: Boolean = false, val nota: String? = null)
data class Conto(val voci: List<VoceDadi>, val totale: Int, val fisso: String? = null)
private fun somma(voci: List<VoceDadi>, min: Int) = max(min, voci.sumOf { if (it.attiva) it.v else 0 })
private fun fisso(testo: String) = Conto(emptyList(), 0, testo)

private fun modVoci(e: Eroe, cosa: Cosa) = e.mods.filter { it.cosa == cosa }.map { VoceDadi("m${it.id}", it.fonte, it.v) }
private fun abilitaDi(e: Eroe) = e.abilita.mapNotNull { ABILITA.trova(it.id) }

/** `null` = non determinabile dall'app, decide il tavolo. */
private fun vale(auto: String?, e: Eroe, i: Impresa, w: Oggetto?, bersaglio: Mostro?): Boolean? = when (auto) {
  "meta-corpo" -> sotto(e)
  "non-morto" -> bersaglio?.nonMorto == true
  "ferito" -> bersaglio != null && bersaglio.bp < bersaglio.bpMax
  "fermo-distanza" -> !i.mosso && w?.distanza == true
  "fermo-mischia" -> !i.mosso && w?.distanza != true
  else -> null
}

fun contoAttacco(p: Partita, e: Eroe, w: Oggetto?, bersaglio: Mostro? = null, scelte: Map<String, Boolean> = emptyMap()): Conto {
  val i = p.impresa!!
  if (e.mp <= 0) return Conto(listOf(VoceDadi("mente", "Mente a zero", 1)), 1, "Mente a zero: un solo dado attacco.")
  val voci = buildList {
    add(VoceDadi("arma", w?.nome ?: "A mani nude", w?.dadi ?: 1))
    if ((w?.controNonMorti ?: 0) != 0 && bersaglio?.nonMorto == true) add(VoceDadi("sacra", "Contro i non morti", w!!.controNonMorti!!))
    addAll(modVoci(e, Cosa.ad))
    if (i.carneficina) add(VoceDadi("carneficina", "Carneficina", 1))
    for (a in abilitaDi(e)) {
      val m = a.mod?.takeIf { it.cosa == Cosa.ad } ?: continue
      val v = vale(a.auto, e, i, w, bersaglio)
      if (v != false) add(VoceDadi(a.id, a.nome, m.v, scelte[a.id] ?: (v == true), scelta = v == null, nota = a.nota))
    }
    if (e.cond.any { it.id == "fossa" }) add(VoceDadi("fossa", "Nella fossa", -1))
  }
  return Conto(voci, somma(voci, 1))
}

fun contoDifesa(e: Eroe, scelte: Map<String, Boolean> = emptyMap()): Conto {
  val cond = e.cond.mapNotNull { CONDIZIONI[it.id] }
  if (cond.any { it.intoccabile }) return fisso("In stasi: è invulnerabile.")
  if (cond.any { it.indifeso }) return fisso("Addormentato: non si difende.")
  if (e.mp <= 0) return Conto(listOf(VoceDadi("mente", "Mente a zero", 2)), 2, "Mente a zero: due dadi difesa.")
  val w = arma(e)
  val voci = buildList {
    add(VoceDadi("base", "Base", e.dd))
    for (o in e.zaino) {
      if (!o.usato || (o.dd ?: 0) == 0 || (o.posto == "scudo" && w?.dueMani == true)) continue
      add(VoceDadi(o.id, o.nome, o.dd!!))
    }
    addAll(modVoci(e, Cosa.dd))
    for (a in abilitaDi(e)) {
      val d = a.modDifesa?.takeIf { it != 0 } ?: continue
      val v = if (a.auto == "meta-corpo") sotto(e) else null
      if (v != false) add(VoceDadi(a.id, a.nome, d, scelte[a.id] ?: (v == true), scelta = v == null, nota = a.nota))
    }
    if (e.cond.any { it.id == "fossa" }) add(VoceDadi("fossa", "Nella fossa", -1))
  }
  return Conto(voci, somma(voci, 1))
}

data class ContoMovimento(val voci: List<VoceDadi>, val dadi: Int, val bonus: Int, val sicuro: Boolean, val nota: String)
fun contoMovimento(p: Partita, e: Eroe): ContoMovimento {
  val i = p.impresa!!
  val voci = mutableListOf<VoceDadi>()
  var dadi: Int
  if (e.mp <= 0) {
    dadi = 1
    voci += VoceDadi("mente", "Mente a zero", 1)
  } else {
    voci += VoceDadi("base", "Base", 2)
    e.zaino.firstOrNull { it.usato && it.movMax != null }?.let { voci += VoceDadi(it.id, it.nome, it.movMax!! - 2) }
    voci += modVoci(e, Cosa.mov)
    dadi = somma(voci, 1)
  }
  if (i.vento) { voci += VoceDadi("vento", "Vento rapido", dadi); dadi *= 2 }
  val sicuro = p.opzioni.passoSicuro && i.modo == Modo.solo && i.mostri.isEmpty()
  return ContoMovimento(voci, dadi, if (haAbilita(e, "strider")) 3 else 0, sicuro, if (sicuro) "Nessun mostro in campo: ogni dado vale 4, senza tirare." else "")
}

/* ---------- Mostri ---------- */

data class StatMostro(val mv: Int, val ad: Int, val dd: Int)
fun statMostro(p: Partita, m: Mostro): StatMostro {
  val d = difficoltaDi(p)
  val i = p.impresa
  return StatMostro(m.mv, m.ad + d.ad + if (i?.carneficina == true) 1 else 0, if (m.dorme == true) 0 else max(0, m.dd + d.dd - if (i?.urlo != null) 1 else 0))
}

fun copione(m: Mostro): List<String> {
  val parita = "A pari distanza sceglie il giocatore più giovane."
  val mischia = listOf("Si avvicina e, se può, attacca l'eroe più vicino con una casella libera accanto.", parita, "Se attraversa eroi o muri, punta invece il più lontano.")
  return when {
    m.stile == Stile.magia && m.incantesimi > 0 -> listOf(
      "Lancia un incantesimo a caso fra quelli rimasti, muovendosi come un tiratore.", "Se non può lanciare, per esempio senza linea di vista, combatte in mischia.",
    )
    m.stile == Stile.magia -> listOf("Incantesimi finiti: ora combatte in mischia.") + mischia
    m.stile == Stile.distanza -> listOf(
      "Se può, attacca il più vicino e poi si allontana il più possibile.", "Altrimenti si porta il più lontano possibile restando in vista di un eroe, e attacca.", parita,
    )
    else -> mischia
  }
}

/* ---------- Probabilità ---------- */

private fun binomiale(n: Int, q: Double): DoubleArray {
  var dist = doubleArrayOf(1.0)
  repeat(n) {
    val nuovo = DoubleArray(dist.size + 1)
    dist.forEachIndexed { j, x -> nuovo[j] += x * (1 - q); nuovo[j + 1] += x * q }
    dist = nuovo
  }
  return dist
}
/** Distribuzione delle ferite: indice = ferite, valore = probabilità. */
fun distribuzioneFerite(attacco: Int, difesa: Int, chiPara: Faccia, dado: Dado): DoubleArray {
  val colpi = binomiale(max(0, attacco), dado.teschi / 6.0)
  val parate = binomiale(max(0, difesa), (if (chiPara == Faccia.bianco) dado.bianchi else dado.neri) / 6.0)
  val out = DoubleArray(colpi.size)
  colpi.forEachIndexed { i, a -> parate.forEachIndexed { j, b -> out[max(0, i - j)] += a * b } }
  return out
}
data class Previsione(val media: Double, val aSegno: Double, val abbatte: Double)
fun previsione(attacco: Int, difesa: Int, chiPara: Faccia, bp: Int, dado: Dado): Previsione {
  val d = distribuzioneFerite(attacco, difesa, chiPara, dado)
  var media = 0.0
  var abbatte = 0.0
  d.forEachIndexed { k, q -> media += q * k; if (k >= bp) abbatte += q }
  return Previsione(media, 1 - d[0], abbatte)
}

/** Dadi e dati del duello in corso, pronti per l'interfaccia. */
class ContoDuello(
  val ae: Eroe?, val am: Mostro?, val de: Eroe?, val dm: Mostro?, val w: Oggetto?, val attacco: Conto, val difesa: Conto, val dadiA: Int, val dadiD: Int,
  /** Lo scudo che para i colpi: bianco per gli eroi, nero per i mostri. */
  val para: Faccia,
  val teschi: Int, val scudi: Int, val ferite: Int, val schivata: Boolean, val invulnerabile: Boolean, val bp: Int, val previsione: Previsione,
)
fun contoDuello(p: Partita, d: Duello): ContoDuello {
  val i = p.impresa!!
  fun eroe(c: Combattente?) = if (c?.tipo == TipoCombattente.eroe) p.eroi.firstOrNull { it.id == c.id } else null
  fun mostro(c: Combattente?) = if (c?.tipo == TipoCombattente.mostro) i.mostri.firstOrNull { it.id == c.id } else null
  val ae = eroe(d.att)
  val am = mostro(d.att)
  val de = eroe(d.dif)
  val dm = mostro(d.dif)
  val w = ae?.let { it.zaino.firstOrNull { o -> o.id == d.arma } ?: arma(it) }
  val diff = difficoltaDi(p)
  val attacco = when {
    d.att.dadi != null -> Conto(listOf(VoceDadi("fisso", d.att.nome ?: "Attacco", d.att.dadi)), d.att.dadi)
    ae != null -> contoAttacco(p, ae, w, dm, d.scelteA)
    am != null -> buildList {
      add(VoceDadi("base", am.nome, am.ad))
      if (diff.ad != 0) add(VoceDadi("fama", "Fama", diff.ad))
      if (i.carneficina) add(VoceDadi("carneficina", "Carneficina", 1))
    }.let { Conto(it, somma(it, 0)) }
    else -> Conto(emptyList(), 0)
  }
  var difesa = when {
    de != null -> contoDifesa(de, d.scelteD)
    dm == null -> Conto(emptyList(), 0)
    dm.dorme == true -> fisso("Dorme: non si difende.")
    else -> buildList {
      add(VoceDadi("base", dm.nome, dm.dd))
      if (diff.dd != 0) add(VoceDadi("fama", "Fama", diff.dd))
      if (i.urlo != null) add(VoceDadi("urlo", "Urlo minaccioso", -1))
    }.let { Conto(it, somma(it, 0)) }
  }
  if (!d.difesa && difesa.fisso == null) difesa = fisso("Contro questo colpo non ci si difende.")
  val dadiA = max(0, attacco.totale + d.manA)
  val dadiD = if (difesa.fisso != null && difesa.voci.isEmpty()) 0 else max(0, difesa.totale + d.manD)
  val para = if (de != null) Faccia.bianco else Faccia.nero
  val teschi = d.tiroA?.count { it == Faccia.teschio } ?: 0
  val scudi = d.tiroD?.count { it == para } ?: 0
  val invulnerabile = de != null && de.cond.any { CONDIZIONI[it.id]?.intoccabile == true }
  val schivata = de != null && haAbilita(de, "dodge") && dadiD <= 3 && scudi >= 2
  val bp = de?.bp ?: dm?.bp ?: 0
  return ContoDuello(
    ae, am, de, dm, w, attacco, difesa, dadiA, dadiD, para, teschi, scudi, if (invulnerabile || schivata) 0 else max(0, teschi - scudi), schivata, invulnerabile, bp,
    previsione(dadiA, if (invulnerabile) 99 else dadiD, para, bp, p.opzioni.dado),
  )
}

/* ---------- Abilità ---------- */

const val LIMITE_ABILITA = 3
const val LIMITE_CATEGORIA = 2
fun costoAbilita(e: Eroe): Int? = CAMPAGNA.costiAbilita.getOrNull(e.abilita.size)
/** Motivi per cui l'eroe non può imparare l'abilità. Vuoto = si può. */
fun ostacoli(e: Eroe, a: Abilita): List<String> = buildList {
  val r = a.req
  if (haAbilita(e, a.id)) add("La conosce già")
  if (e.abilita.size >= LIMITE_ABILITA) add("Ha già tre abilità")
  if (abilitaDi(e).count { it.cat == a.cat } >= LIMITE_CATEGORIA) add("Ne ha già due di questa categoria")
  if (r.bpMin != null && e.bpMax < r.bpMin) add("Servono almeno ${r.bpMin} Corpo")
  if (r.bpMax != null && e.bpMax > r.bpMax) add("Al massimo ${r.bpMax} Corpo")
  if (r.mpMin != null && e.mpMax < r.mpMin) add("Servono almeno ${r.mpMin} Mente")
  if (r.magia == true && e.scuole.isEmpty()) add("Serve saper lanciare incantesimi")
  if (r.scuola != null && r.scuola !in e.scuole) add("Servono gli incantesimi di ${r.scuola}")
  if (r.disinnesca == true && disinnesca(e) == null) add("Deve saper disinnescare le trappole")
}

data class CartaInMano(val carta: Carta, val usata: Boolean)
fun carteDi(e: Eroe): List<CartaInMano> = e.magie.mapNotNull { m -> CARTE_MAGIA.trova(m.id)?.let { CartaInMano(it, m.usata) } }

/** Dove, nell'ordine di gioco, agiscono i mostri: dopo il più anziano, o in fondo se c'è Zargon. */
fun dopoChi(eroi: List<Eroe>, modo: Modo, ordine: List<String>, anziano: String): Int {
  val fine = ordine.size - 1
  if (modo != Modo.solo) return fine
  val g = eroi.firstOrNull { it.id == anziano }?.giocatore
  val k = ordine.indexOfLast { id -> eroi.firstOrNull { it.id == id }?.giocatore == g }
  return if (k < 0) fine else k
}
fun dopoChi(p: Partita): Int = p.impresa!!.let { dopoChi(p.eroi, it.modo, it.ordine, it.anziano) }
fun ordineDa(ids: List<String>, primo: String): List<String> {
  val k = max(0, ids.indexOf(primo))
  return ids.drop(k) + ids.take(k)
}
