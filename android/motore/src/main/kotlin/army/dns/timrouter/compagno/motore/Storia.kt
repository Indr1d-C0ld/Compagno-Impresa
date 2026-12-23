package army.dns.timrouter.compagno.motore

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.Normalizer

/** Un passo della partita: com'era dopo, e che cosa l'ha portata lì. La partita si legge dall'archivio solo se serve. */
class Passo(val cosa: String, val tipo: String, leggi: () -> Partita) {
  constructor(p: Partita, cosa: String, tipo: String) : this(cosa, tipo, { p })
  val p: Partita by lazy(leggi)
}

/** I passi di una partita aperta, per annullare e ripetere. `primo` e `punta` sono numeri d'ordine che non ricominciano mai. */
class Storia(val passi: List<Passo>, val primo: Int, val punta: Int, private val ultimaMossa: Long = 0) {
  val passo get() = passi[punta - primo]
  val p get() = passo.p
  val puoAnnullare get() = punta > primo
  val puoRipetere get() = punta - primo < passi.size - 1
  /** Il numero dell'ultimo passo, compresi quelli annullati. */
  val ultimo get() = primo + passi.size - 1

  fun agisci(azioni: List<Azione>, ora: Long): Storia {
    if (azioni.isEmpty()) return this
    var q = p
    var cosa = ""
    for (z in azioni) { val dopo = riduci(q, z); if (cosa.isEmpty()) cosa = descrivi(q, dopo, z); q = dopo }
    q = q.copy(aggiornata = ora)
    val sola = azioni.singleOrNull()
    val tipo = sola?.let { it.a + it.id } ?: ""
    val fonde = sola != null && sola.a in FUSE && passo.tipo == tipo && ora - ultimaMossa < 4000 && puoAnnullare
    val nuova = if (fonde) punta else punta + 1
    val tutti = passi.take(nuova - primo) + Passo(q, if (fonde) passo.cosa else cosa, tipo)
    val troppi = (tutti.size - MEMORIA).coerceAtLeast(0)
    return Storia(tutti.drop(troppi), primo + troppi, nuova, ora)
  }
  fun vai(d: Int): Storia = if (punta + d - primo in passi.indices) Storia(passi, primo, punta + d) else this

  companion object {
    const val MEMORIA = 120
    /** Ritocchi ravvicinati della stessa specie contano come un passo solo per Annulla. */
    private val FUSE = setOf("bozza", "mov-passi", "duello-cambia", "missione", "opzioni", "stanza")
    fun nuova(p: Partita) = Storia(listOf(Passo(p, "Inizio", "")), 0, 0)
  }
}

private val COSE = mapOf(
  "bozza" to "preparazione", "mov-passi" to "passi", "mov-fine" to "fine movimento", "duello" to "combattimento", "duello-cambia" to "dadi del combattimento", "mostro-cambia" to "ritocco al mostro", "mostro-via" to "mostro tolto",
  "mostro-agito" to "mostro che ha agito", "procedura" to "passo della guida", "porta-stanza" to "porta aperta", "porta-corridoio" to "porta aperta", "stanza" to "tabellone", "arredo" to "mobile aggiunto", "arredo-togli" to "mobile tolto", "missione" to "impresa",
  "opzioni" to "opzioni", "impugna" to "equipaggiamento", "compra" to "acquisto", "vendi" to "vendita", "impara" to "abilità imparata", "dimentica" to "abilità dimenticata", "emporio" to "emporio", "scuole" to "incantesimi", "eroe" to "scheda dell'eroe",
  "eroe-nuovo" to "eroe aggiunto", "eroe-togli" to "eroe tolto", "rimpiazza" to "eroe", "ritira" to "ritiro", "prepara" to "preparazione", "entra" to "ingresso nel dungeon", "citta" to "ritorno in città", "rinomina" to "nome", "evento-risolto" to "evento",
  "fonte-chiudi" to "effetto saltato", "condizione-via" to "condizione tolta", "mod-via" to "modificatore tolto", "mobile-fatto" to "ricerca", "ricompensa" to "ricompensa", "premio" to "premio", "caccia-esito" to "caccia", "lascia-bozza" to "preparazione", "voci" to "esito",
)
private fun descrivi(prima: Partita, dopo: Partita, z: Azione): String {
  val n = prima.impresa?.registro?.lastOrNull()?.n ?: -1
  return dopo.impresa?.registro?.firstOrNull { it.n > n }?.testo ?: COSE[z.a] ?: z.a
}

/** Dove si è arrivati, in una riga: per l'elenco delle partite. */
fun doveSiamo(p: Partita): String {
  val i = p.impresa
  return when {
    p.luogo == Luogo.preparazione -> "In preparazione"
    p.luogo == Luogo.citta || i == null -> "In città"
    i.epilogo != null -> "Impresa finita"
    else -> "${i.missione.titolo}, round ${i.round}${if (i.fase == Fase.mostri) ", turno dei mostri" else eroeDiTurno(p)?.let { ", tocca a ${it.nome}" } ?: ""}"
  }
}

/* ---------- Copia su file, uguale a quella della versione web ---------- */

@Serializable private data class Busta(val formato: String, val versione: Int, val partita: Partita)
private const val FORMATO = "compagno-impresa"

fun inFile(p: Partita): String = json.encodeToString(Busta(FORMATO, 2, p))

class FileEstraneo(messaggio: String) : Exception(messaggio)
fun daFile(testo: String): Partita {
  val e: JsonElement = try { json.parseToJsonElement(testo) } catch (_: Exception) { throw FileEstraneo("Il file non si legge: non è una partita esportata da qui.") }
  try {
    val o = e.jsonObject
    val p = o.getValue("partita").jsonObject
    require((o["formato"] as? JsonPrimitive)?.contentOrNull == FORMATO && p["v"]?.jsonPrimitive?.intOrNull == 2)
    return json.decodeFromJsonElement(p)
  } catch (_: Exception) { throw FileEstraneo("Il file non è una partita di Compagno d'Impresa.") }
}

private fun pulito(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "partita" }
fun nomeFile(nome: String) = "${pulito(nome)}.impresa.json"
fun nomeDiario(nome: String) = "${pulito(nome)}-diario.md"

fun diario(p: Partita): String = buildString {
  appendLine("# ${p.nome}\n")
  val capi = p.cronaca.map { Triple(it.titolo, it.esito.name, it.registro) } + listOfNotNull(p.impresa?.let { Triple(it.missione.titolo, "in corso", it.registro) })
  for ((titolo, esito, registro) in capi) {
    appendLine("## $titolo ($esito)\n")
    var round = 0
    for (v in registro) {
      if (v.round != round) { round = v.round; appendLine("\nRound $round\n") }
      appendLine("- ${v.testo}")
    }
    appendLine()
  }
}
