@file:OptIn(ExperimentalSerializationApi::class)

package army.dns.timrouter.compagno.motore

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int

/*
 * Tipi del motore, gli stessi della versione web (src/motore/tipi.ts): una partita esportata di là si apre di qua.
 * Un campo con valore predefinito `null` è facoltativo e nel JSON manca; uno senza predefinito c'è sempre, anche se vale null.
 * I nomi degli enum sono quelli scritti nel JSON.
 *
 * Chi riceve una Partita la tratta come immutabile: la cambia solo `riduci`, e su una copia.
 */

val json = Json { ignoreUnknownKeys = true }

@Serializable enum class Faccia { teschio, bianco, nero }
@Serializable enum class Stile { mischia, distanza, magia }
@Serializable enum class Scuola { fuoco, acqua, terra, aria }
/** Attacco, difesa e movimento; Corpo e Mente solo negli effetti che cambiano i massimi. */
@Serializable enum class Cosa { ad, dd, mov, bp, mp }
@Serializable enum class Durata { impresa, attacco, difesa, ferita }
@Serializable enum class Bersagli { eroe, stanza, tutti, caso, scegli, stesso }

/** Un bonus al dado: uguale per tutti, oppure diverso secondo classe e attrezzi. */
@Serializable(with = Bonus.S::class)
data class Bonus(val fisso: Int, val per: Map<String, Int>?) {
  object S : KSerializer<Bonus> {
    private val mappa = MapSerializer(String.serializer(), Int.serializer())
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor
    override fun serialize(encoder: Encoder, value: Bonus) =
      if (value.per != null) encoder.encodeSerializableValue(mappa, value.per) else encoder.encodeInt(value.fisso)
    override fun deserialize(decoder: Decoder): Bonus {
      val d = decoder as JsonDecoder
      val e = d.decodeJsonElement()
      return if (e is JsonPrimitive) Bonus(e.int, null) else Bonus(0, d.json.decodeFromJsonElement(mappa, e))
    }
  }
}

/** Un effetto di carta, mobile o pozione. I campi usati dipendono da `t`. */
@Serializable
data class Effetto(
  val t: String,
  val v: Int? = null, val n: Int? = null, val id: String? = null, val nome: String? = null,
  val dado: String? = null, val per: Int? = null, val cosa: Cosa? = null, val durata: Durata? = null, val chi: Bersagli? = null,
  val mazzo: String? = null, val bonus: Bonus? = null, val min: Int? = null, val mezzo: Int? = null,
  val ok: Effetto? = null, val ko: Effetto? = null, val sotto: Effetto? = null, val sopra: Effetto? = null,
  val serve: Int? = null, val dadi: Int? = null, val difesa: Boolean? = null,
  /** Una scuola di magia, oppure «qualsiasi». */
  val evita: String? = null,
  val scuola: Scuola? = null, val bp: Int? = null, val taglia: Int? = null, val tagliaDado: String? = null, val carte: Int? = null,
  val dono: String? = null, val domanda: String? = null, val ripetibile: Boolean? = null, val soloSenzaZargon: Boolean? = null,
  /** Racconto da mostrare sopra l'effetto, ed eroi già decisi: servono alle conseguenze di una prova. */
  val testo: String? = null, val su: List<String>? = null,
)

interface ConId { val id: String }

@Serializable data class Esito(val da: Int, val a: Int, val testo: String, val effetti: List<Effetto>? = null)
@Serializable data class Mobile(override val id: String, val nome: String, val esiti: List<Esito>? = null, val assaggio: String? = null, val invito: String? = null, val soloAssaggio: Boolean? = null) : ConId
@Serializable data class Assaggio(val nome: String, val dado: String, val bonus: Map<String, Int>? = null, val ripetibile: Boolean? = null, val esiti: List<Esito>)
@Serializable data class Evento(override val id: String, val nome: String, val en: String, val nota: String, val effetti: List<Effetto>? = null, val scelta: Boolean? = null) : ConId

@Serializable data class Requisiti(val bpMin: Int? = null, val bpMax: Int? = null, val mpMin: Int? = null, val magia: Boolean? = null, val scuola: Scuola? = null, val disinnesca: Boolean? = null)
@Serializable data class ModAbilita(val cosa: Cosa, val v: Int)
@Serializable data class Massimi(val bp: Int? = null, val mp: Int? = null)
@Serializable enum class Categoria(val nome: String) { avventura("Avventura"), battaglia("Battaglia"), sapienza("Sapienza") }
@Serializable data class Abilita(
  override val id: String, val nome: String, val en: String, val cat: Categoria, val req: Requisiti, val nota: String, val quando: String,
  val mod: ModAbilita? = null, val modDifesa: Int? = null, val auto: String? = null, val unaVolta: Boolean? = null,
  val effetti: List<Effetto>? = null, val max: Massimi? = null,
) : ConId

@Serializable enum class TipoOggetto { arma, armatura, pozione, attrezzo, artefatto, tesoro, altro }

/** Un articolo di catalogo o un oggetto nello zaino: il secondo ricorda in `rif` da quale articolo viene. */
@Serializable
data class Oggetto(
  override val id: String, val nome: String, val tipo: TipoOggetto,
  val costo: Int? = null, val dadi: Int? = null, val dd: Int? = null, val posto: String? = null, val diagonale: Boolean? = null, val distanza: Boolean? = null,
  val lancio: Boolean? = null, val dueMani: Boolean? = null, val movMax: Int? = null, val vietato: List<String>? = null, val solo: List<String>? = null,
  val confermare: Boolean? = null, val nota: String? = null, val controNonMorti: Int? = null, val mpMax: Int? = null,
  val effetti: List<Effetto>? = null, val valore: Int? = null, val artefatto: Boolean? = null,
  val rif: String? = null, var inUso: Boolean? = null,
) : ConId {
  val eArtefatto get() = artefatto == true || tipo == TipoOggetto.artefatto
  val usato get() = inUso == true
}

@Serializable data class ModCarta(val cosa: Cosa, val v: Int, val durata: Durata)
@Serializable data class Carta(
  override val id: String, val nome: String, val en: String,
  /** «mostro» o «eroe». */
  val bersaglio: String,
  /** danno, mod, cura, sonno, nota, attacco, vento, salta. */
  val tipo: String,
  val danno: Int? = null, val dadi: Int? = null, val cura: Int? = null, val mod: ModCarta? = null, val nota: String, val scuola: Scuola,
) : ConId

@Serializable data class TipoMostro(
  override val id: String, val nome: String, val mv: Int, val ad: Int, val dd: Int, val bp: Int, val mp: Int, val stile: Stile,
  val incantesimi: Int? = null, val nonMorto: Boolean? = null, val confermare: Boolean? = null, val nota: String? = null,
) : ConId

@Serializable data class Classe(
  override val id: String, val nome: String, val bp: Int, val mp: Int, val dd: Int, val arma: String, val scuole: Int, val disinnesca: Boolean? = null, val ritratto: String,
) : ConId

/* ---------- Eroi e mostri in gioco ---------- */

@Serializable data class Mod(val id: String, val cosa: Cosa, val v: Int, val fonte: String, val durata: Durata)
@Serializable data class Cond(val id: String, val nome: String)
@Serializable data class MagiaEroe(val id: String, val usata: Boolean)
@Serializable data class AbilitaEroe(val id: String, val nome: String, val nota: String, val usata: Boolean)
@Serializable data class Conti(var uccisioni: Int, var inflitte: Int, var subite: Int, var oro: Int, var imprese: Int)
@Serializable enum class StatoEroe { attivo, morente, caduto, ritirato }

@Serializable
data class Eroe(
  val id: String, val classe: String, var nome: String, val giocatore: Int, val ritratto: String,
  var bpMax: Int, var bp: Int, var mpMax: Int, var mp: Int, val dd: Int,
  var oro: Int, var fama: Int, var titolo: String, var stato: StatoEroe,
  /** Dopo la caduta: l'equipaggiamento aspetta che qualcuno lo raccolga. */
  var eredita: Boolean? = null,
  var scuole: List<Scuola>, var magie: List<MagiaEroe>, var zaino: List<Oggetto>, var abilita: List<AbilitaEroe>,
  /** Tomi trovati: ognuno insegna gratis un'abilità in città. */
  var tomi: Int,
  var mods: List<Mod>, var cond: List<Cond>, val note: String, val stat: Conti,
  /** Ha già imparato un'abilità in questa sosta. */
  var imparato: Boolean? = null,
) {
  fun copia() = copy(zaino = zaino.map { it.copy() }, stat = stat.copy())
}

@Serializable
data class Mostro(
  val id: String, val tipo: String, var nome: String, val mv: Int, val ad: Int, val dd: Int, val bpMax: Int, var bp: Int, val mp: Int, val stile: Stile, val incantesimi: Int,
  val nonMorto: Boolean? = null, val nota: String? = null, val stanza: String? = null, var agito: Boolean,
  var subito: Boolean? = null, var dorme: Boolean? = null, var salta: Boolean? = null, val signore: Boolean? = null,
  val taglia: Int? = null, val tagliaDado: String? = null,
)

/** Un mostro da mettere in campo: gli mancano il codice e i punti di adesso. */
data class NuovoMostro(
  val tipo: String, val nome: String, val mv: Int, val ad: Int, val dd: Int, val bpMax: Int, val mp: Int, val stile: Stile,
  val incantesimi: Int? = null, val nonMorto: Boolean? = null, val nota: String? = null, val signore: Boolean? = null, val taglia: Int? = null, val tagliaDado: String? = null,
)

/* ---------- Tabellone ---------- */

@Serializable data class Arredo(val id: String, val tipo: String, val cercato: Boolean, val ancora: Boolean? = null)
@Serializable enum class StatoStanza { coperta, esplorata, partenza, pietra }
@Serializable
data class Stanza(
  var stato: StatoStanza, var carte: Int,
  /** C'è già una porta nota che ci porta. */
  var porta: Boolean,
  /** Eroi che hanno già cercato tesori; con il mobilio basta una ricerca per tutti. */
  var cercata: List<String>,
  var arredi: List<Arredo>,
)

/* ---------- Impresa ---------- */

@Serializable enum class Modo { solo, zargon, libretto }
@Serializable data class Moduli(val eventi: Boolean, val mobilio: Boolean, val artefatti: Boolean, val abilita: Boolean)
@Serializable data class Dado(val teschi: Int, val bianchi: Int, val neri: Int)
@Serializable
data class Opzioni(
  val dadiFisici: Boolean, val dado: Dado,
  /** Senza Zargon e senza mostri ogni dado movimento vale 4. */
  val passoSicuro: Boolean,
  val mappa: Boolean, val astrale: Boolean,
)

@Serializable enum class StatoSecondaria { aperta, vera, falsa, compiuta }
@Serializable data class Missione(val titolo: String, val obiettivo: String, val ricompensa: String, val secondaria: String, val notaSecondaria: String, val statoSecondaria: StatoSecondaria)

@Serializable enum class TipoCombattente { eroe, mostro, altro }
@Serializable data class Combattente(val tipo: TipoCombattente, val id: String, val nome: String? = null, val dadi: Int? = null)
@Serializable
data class Duello(
  val att: Combattente, val dif: Combattente?, val arma: String? = null, val difesa: Boolean,
  val scelteA: Map<String, Boolean>, val scelteD: Map<String, Boolean>, val manA: Int, val manD: Int,
  val tiroA: List<Faccia>?, val tiroD: List<Faccia>?,
  /** L'attacco vale come azione dell'eroe di turno. */
  val consuma: Boolean,
)

/** `errante`: vuoto finché non si decide, poi «mostro» o «vuoto». */
@Serializable data class PortaCorridoio(val stanza: String?, val tiro: Faccia?, val errante: String)

@Serializable @JsonClassDiscriminator("tipo")
sealed interface Procedura {
  @Serializable @SerialName("stanza")
  data class ApriStanza(val passo: Int, val stanza: String?, val trappole: Int, val mostri: Int, val porta: String?) : Procedura
  @Serializable @SerialName("corridoio")
  data class ApriCorridoio(val passo: Int, val porte: List<PortaCorridoio>) : Procedura
  @Serializable @SerialName("mobile")
  data class CercaMobile(val stanza: String?, val arredo: String?, val mobile: String, val tiro: Int?, val bonus: Int, override val voci: List<Effetto>, override val chiuse: List<Int>) : ConVoci
  @Serializable @SerialName("evento")
  data class PescaEvento(val carta: String?, val daPescare: Int, override val voci: List<Effetto>, override val chiuse: List<Int>) : ConVoci

  /** Mobili ed eventi: una lista di effetti da sbrigare uno per uno. */
  sealed interface ConVoci : Procedura {
    val voci: List<Effetto>
    val chiuse: List<Int>
    fun con(voci: List<Effetto> = this.voci, chiuse: List<Int> = this.chiuse): ConVoci = when (this) {
      is CercaMobile -> copy(voci = voci, chiuse = chiuse)
      is PescaEvento -> copy(voci = voci, chiuse = chiuse)
    }
  }
}

@Serializable enum class Tono { male, bene, oro, passo }
@Serializable data class Voce(val n: Int, val round: Int, val testo: String, val tono: Tono? = null)

@Serializable enum class EsitoImpresa { successo, fallita, ritirata }
@Serializable data class Epilogo(val esito: EsitoImpresa, val finale: Boolean, val famaData: Boolean, val ricompensa: Int?, val premi: Map<String, Int>, val caccia: Boolean)

@Serializable enum class Fase { eroe, mostri, epilogo }
@Serializable enum class Movimento { @SerialName("da-fare") daFare, @SerialName("in-corso") inCorso, fatto }
@Serializable enum class Astrale { no, tira, fatto }
@Serializable data class TiroEvento(val tiro: Int?, val chiuso: Boolean)
@Serializable data class Ucciso(val nome: String, val da: String?)
@Serializable data class Bottino(val id: String, val eroe: String, val dado: String, val fonte: String)

@Serializable
data class Impresa(
  val modo: Modo, val moduli: Moduli, val caccia: Boolean, var round: Int,
  val ordine: List<String>, val anziano: String, var turno: Int, var fase: Fase,
  var mov: Movimento, var tiroMov: List<Int>, var residuo: Int, var azione: Boolean, var doppio: Boolean, var vento: Boolean, var mosso: Boolean,
  var evento: TiroEvento,
  var soglia: Int, var cartePerEvento: Int, var carneficina: Boolean, var urlo: String?,
  var mostri: List<Mostro>, var uccisi: List<Ucciso>, var scarti: List<String>,
  val stanze: Map<String, Stanza>, var porteCorridoio: Int, var indizi: Int,
  var missione: Missione, var procedura: Procedura?, var duello: Duello?,
  var bottini: List<Bottino>, var astrale: Astrale, var signoreUcciso: String?,
  var mazzo: Int, var registro: List<Voce>, var epilogo: Epilogo?,
) {
  fun copia() = copy(mostri = mostri.map { it.copy() }, stanze = stanze.mapValues { it.value.copy() })
}

/* ---------- Campagna e partita ---------- */

@Serializable data class Signore(val nome: String, val mv: Int, val ad: Int, val dd: Int, val bp: Int, val mp: Int, val stile: Stile, val incantesimi: Int, val nota: String)
@Serializable enum class Caccia { no, aperta, vinta, persa }
@Serializable
data class Campagna(val signore: Signore, val piano: String, val totale: Int, var fatte: Int, var ritorni: Int, var caccia: Caccia, var note: List<String>)

@Serializable enum class TipoBozza { singola, campagna, prossima, caccia }
@Serializable data class Teschi(val centro: Boolean?, val a: Boolean?, val b: Boolean?)
@Serializable
data class Bozza(
  val passo: Int, val tipo: TipoBozza, val modo: Modo, val moduli: Moduli,
  val primo: String, val anziano: String, val dadiPiano: List<Int>?, val signore: Signore, val piano: String, val totale: Int?,
  val missione: Missione, val extra: Int?, val teschi: Teschi, val stanze: Map<String, Stanza>,
  /** Le due porte della stanza iniziale: lettera di stanza oppure «corridoio». */
  val porte: List<String>,
)

@Serializable data class Cronaca(val titolo: String, val esito: EsitoImpresa, val round: Int, val uccisi: Int, val caduti: List<String>, val indizi: Int, val registro: List<Voce>)

@Serializable enum class Luogo { preparazione, dungeon, citta }
@Serializable
data class Partita(
  val v: Int, val id: String, var nome: String, val creata: Long, val aggiornata: Long, var seq: Int,
  var luogo: Luogo, var opzioni: Opzioni, var eroi: List<Eroe>, var campagna: Campagna?, var bozza: Bozza?, var impresa: Impresa?, var cronaca: List<Cronaca>,
  /** Pezzi in vendita all'Emporio in questa sosta. */
  var emporio: Int?,
) {
  /** Copia tutto ciò che il motore modifica; il resto è immutabile e si condivide. */
  fun copia() = copy(eroi = eroi.map { it.copia() }, campagna = campagna?.copy(), impresa = impresa?.copia())
}
