package army.dns.timrouter.compagno.motore

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Regole e carte, lette dagli stessi file JSON della versione web. */
private object Fonte
internal fun leggi(nome: String): String =
  checkNotNull(Fonte::class.java.getResourceAsStream("/dati/$nome.json")) { "Manca dati/$nome.json" }.use { it.readBytes().decodeToString() }
private inline fun <reified T> carica(nome: String): T = json.decodeFromString(leggi(nome))
private fun JsonElement.con(chiave: String, valore: JsonElement) = JsonObject(jsonObject + (chiave to valore))

@Serializable data class RigaMazzo(val eroi: Int, val base: Int, val perStanza: Int)
@Serializable data class Ricompensa(val da: Int, val a: Int, val tipo: String, val testo: String)
@Serializable data class RigaDifficolta(val fama: Int, val testo: String)
@Serializable data class PrezziEmporio(val compra: Int, val vende: Int)
@Serializable data class TabelleCampagna(
  val mazzo: List<RigaMazzo>, val piani: List<List<String>>, val ricompense: List<Ricompensa>, val difficolta: List<RigaDifficolta>, val costiAbilita: List<Int>, val emporio: PrezziEmporio,
)
@Serializable data class Regola(override val id: String, val gruppo: String, val titolo: String, val testo: String, val fonte: String) : ConId
data class NomeScuola(val id: Scuola, val nome: String)

val CLASSI: List<Classe> = carica("eroi")
val MOSTRI: List<TipoMostro> = carica("mostri")
val ARMERIA: List<Oggetto> = carica("armeria")
private val tesori: JsonObject = carica("tesori")
val POZIONI: List<Oggetto> = tesori.getValue("pozioni").jsonArray.map { json.decodeFromJsonElement(it.con("tipo", JsonPrimitive("pozione"))) }
val ARTEFATTI: List<Oggetto> = tesori.getValue("artefatti").jsonArray.map { json.decodeFromJsonElement(it.con("artefatto", JsonPrimitive(true))) }
private val incantesimi: JsonArray = carica("incantesimi")
val SCUOLE: List<NomeScuola> = incantesimi.map { NomeScuola(json.decodeFromJsonElement(it.jsonObject.getValue("scuola")), json.decodeFromJsonElement(it.jsonObject.getValue("nome"))) }
val CARTE_MAGIA: List<Carta> = incantesimi.flatMap { s -> s.jsonObject.getValue("carte").jsonArray.map { json.decodeFromJsonElement(it.con("scuola", s.jsonObject.getValue("scuola"))) } }
val CAMPAGNA: TabelleCampagna = carica("campagna")
val MOBILIO: List<Mobile> = carica("carte/mobilio")
val ASSAGGI: Map<String, Assaggio> = carica("carte/assaggi")
val EVENTI: List<Evento> = carica("carte/eventi")
val ABILITA: List<Abilita> = carica("carte/abilita")
/** Si legge solo quando si apre il libro delle regole. */
val REGOLE: List<Regola> by lazy { carica("regole") }
/** Le scale della tavolozza VGA: nome e sedici toni «#rrggbb». */
val TAVOLOZZA: Map<String, List<String>> by lazy { carica("tavolozza") }

fun <T : ConId> List<T>.trova(id: String?): T? = firstOrNull { it.id == id }

/** Condizioni che bloccano un eroe: `danno` è ciò che perde con 1-2 sul dado di inizio turno. */
data class Condizione(val nome: String, val testo: String, val danno: Cosa? = null, val scudo: Boolean = false, val intoccabile: Boolean = false, val indifeso: Boolean = false)
val CONDIZIONI: Map<String, Condizione> = mapOf(
  "specchio" to Condizione("Nello specchio", "A inizio turno un dado: 1-2 perde 1 Corpo e resta dentro, 3-4 salta il turno, 5-6 è libero.", danno = Cosa.bp),
  "vergine" to Condizione("Nella vergine di ferro", "A inizio turno un dado: 1-2 perde 1 Corpo e resta dentro, 3-4 salta il turno, 5-6 è libero.", danno = Cosa.bp),
  "letto" to Condizione("Sonno incantato", "A inizio turno un dado: 1-2 perde 1 Mente e dorme ancora, 3-4 salta il turno, 5-6 si sveglia.", danno = Cosa.mp),
  "stasi" to Condizione("In stasi", "Invulnerabile. A inizio turno un dado: 1-2 perde 1 Mente, 3-4 salta il turno, 5-6 è libero.", danno = Cosa.mp, intoccabile = true),
  "dardo" to Condizione("Addormentato dal dardo", "Non si difende. A inizio turno un dado combattimento: si sveglia con uno scudo bianco.", scudo = true, indifeso = true),
  "dominato" to Condizione("Fuori controllo", "Per questo turno lo guida Zargon. Senza Zargon, attacca o avvicina l'eroe più vicino."),
  "fossa" to Condizione("Nella fossa", "Attacca e si difende con un dado in meno (minimo 1). Al prossimo turno può uscirne."),
)

/** Tabellone 26×19. Lettere = stanze, punto = corridoio. */
val GRIGLIA: List<String> = listOf(
  "..........................",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".AAAABBBBCCC..DDDEEEEFFFF.",
  ".GGGGHHHHCCC..DDDEEEEFFFF.",
  ".GGGGHHHHCCC..DDDIIIIJJJJ.",
  ".GGGGHHHH........IIIIJJJJ.",
  ".GGGGHHHH.KKKKKK.IIIIJJJJ.",
  ".GGGGHHHH.KKKKKK.IIIIJJJJ.",
  "..........KKKKKK..........",
  ".LLLLMMNN.KKKKKK.OOOOPPPP.",
  ".LLLLMMNN.KKKKKK.OOOOPPPP.",
  ".LLLLMMNN........OOOOPPPP.",
  ".LLLLRRRRSSS..TTTTOOOPPPP.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  ".QQQQRRRRSSS..TTTTUUUVVVV.",
  "..........................",
)

val STANZE: List<String> = GRIGLIA.joinToString("").toSet().filter { it != '.' }.sorted().map { it.toString() }
const val CENTRALE = "K"
val PICCOLE = listOf("M", "N")
const val CORRIDOIO = "corridoio"

private fun caselle() = GRIGLIA.flatMapIndexed { y, riga -> riga.mapIndexed { x, c -> Triple(x, y, c.toString()) } }.filter { it.third != "." }
private val lati = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
private fun accanto(x: Int, y: Int) = lati.mapNotNull { (dx, dy) -> GRIGLIA.getOrNull(y + dy)?.getOrNull(x + dx)?.toString() }

/** Stanze che condividono una parete, e stanze che toccano un corridoio. */
val VICINE: Map<String, List<String>> = STANZE.associateWith { s -> caselle().filter { it.third == s }.flatMap { (x, y) -> accanto(x, y) }.filter { it != "." && it != s }.distinct().sorted() }
val SUL_CORRIDOIO: Set<String> = STANZE.filterTo(mutableSetOf()) { s -> caselle().any { (x, y, c) -> c == s && "." in accanto(x, y) } }

/** Centro di ogni stanza, in caselle. */
data class Punto(val x: Double, val y: Double)
val CENTRI: Map<String, Punto> = STANZE.associateWith { s ->
  val c = caselle().filter { it.third == s }
  Punto(c.sumOf { it.first }.toDouble() / c.size + 0.5, c.sumOf { it.second }.toDouble() / c.size + 0.5)
}

/** Numero mostrato al tavolo, da 1 a 22 in ordine di lettura. */
fun numeroStanza(s: String) = STANZE.indexOf(s) + 1
fun nomeStanza(s: String) = if (s == CENTRALE) "la sala centrale" else "la stanza ${numeroStanza(s)}"
/** Lo stesso nome a inizio frase. */
fun titoloStanza(s: String) = nomeStanza(s).replaceFirstChar { it.uppercase() }
