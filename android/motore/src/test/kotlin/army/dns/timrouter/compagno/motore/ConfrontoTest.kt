package army.dns.timrouter.compagno.motore

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream
import kotlin.math.abs

/** Rigioca con il motore Kotlin le partite registrate da quello web (android/prove/registra.mjs): dopo ogni mossa lo stato e i conti devono coincidere. */
class ConfrontoTest {
  @Test fun `ogni mossa da lo stesso risultato della versione web`() {
    val tracce = File(System.getProperty("tracce")).listFiles { f -> f.name.endsWith(".jsonl.gz") }.orEmpty().sorted()
    assertTrue("Mancano le partite di confronto: lanciate «node android/prove/registra.mjs»", tracce.isNotEmpty())
    val viste = ConcurrentHashMap.newKeySet<String>()
    val mosse = tracce.parallelStream().mapToInt { rigioca(it, viste) }.sum()
    println("${tracce.size} partite, $mosse mosse, ${viste.size} specie di azione: identiche.")
  }

  private fun rigioca(f: File, viste: MutableSet<String>): Int {
    var p: Partita? = null
    var n = 0
    GZIPInputStream(f.inputStream()).bufferedReader().forEachLine { riga ->
      val r = json.parseToJsonElement(riga).jsonObject
      r["disponi"]?.jsonObject?.let { d ->
        val casi = d.getValue("casi").jsonArray.map { it.jsonPrimitive.content.toDouble() }.iterator()
        confronta(d.getValue("out"), json.encodeToJsonElement(disponi(p!!, json.decodeFromJsonElement(d.getValue("b"))) { casi.next() }), "${f.name}, distribuzione delle carte")
        return@forEachLine
      }
      val z = r["z"]?.jsonObject
      val attesa = r.getValue("p")
      val adesso = if (z == null) json.decodeFromJsonElement<Partita>(attesa) else {
        viste += z.getValue("a").jsonPrimitive.content
        val prima = p!!
        val scritta = json.encodeToJsonElement(prima)
        riduci(prima, azione(z)).also { confronta(scritta, json.encodeToJsonElement(prima), "${f.name}, mossa $n: la partita di partenza è cambiata") }
      }
      confronta(attesa, json.encodeToJsonElement(adesso), "${f.name}, mossa $n: $z")
      confronta(r.getValue("c"), conti(adesso), "${f.name}, conti dopo la mossa $n: $z")
      p = adesso
      if (z != null) n++
    }
    return n
  }

  /* ---- Confronto ---- */

  private fun confronta(atteso: JsonElement, avuto: JsonElement, dove: String) { diverso(atteso, avuto, "")?.let { fail("$dove\n  $it") } }
  private fun diverso(a: JsonElement?, b: JsonElement?, via: String): String? = when {
    a is JsonObject && b is JsonObject -> (a.keys + b.keys).firstNotNullOfOrNull { k -> if (k !in a || k !in b) "$via.$k: atteso ${a[k]}, avuto ${b[k]}" else diverso(a[k], b[k], "$via.$k") }
    a is JsonArray && b is JsonArray -> if (a.size != b.size) "$via: atteso $a, avuto $b" else a.indices.firstNotNullOfOrNull { diverso(a[it], b[it], "$via[$it]") }
    a is JsonPrimitive && b is JsonPrimitive && a == b -> null
    a is JsonPrimitive && b is JsonPrimitive && !a.isString && !b.isString && a.doubleOrNull != null && b.doubleOrNull != null && abs(a.doubleOrNull!! - b.doubleOrNull!!) < 1e-8 -> null
    else -> "$via: atteso $a, avuto $b"
  }

  /* ---- I conti dell'interfaccia, nello stesso ordine di registra.mjs ---- */

  private fun j(x: Any?): JsonElement = when (x) {
    null -> JsonNull
    is JsonElement -> x
    is Boolean -> JsonPrimitive(x)
    is Number -> JsonPrimitive(x)
    is Iterable<*> -> JsonArray(x.map(::j))
    is Map<*, *> -> JsonObject(x.entries.associate { it.key.toString() to j(it.value) })
    else -> JsonPrimitive(x.toString())
  }
  private fun voci(c: Conto) = listOf(c.totale, c.fisso, c.voci.map { listOf(it.chiave, it.nome, it.v, it.attiva, it.scelta) })
  private fun conti(p: Partita): JsonElement {
    val i = p.impresa
    val d = difficoltaDi(p)
    val out = mutableMapOf<String, Any?>(
      "difficolta" to listOf(d.media, d.dd, d.ad, d.trappole, d.bp, d.eroeInPiu, d.gemello, d.righe),
      "avvisi" to avvisi(p).map {
        when (it) {
          is Avviso.Morente -> listOf("morente", it.eroe.id, "")
          is Avviso.Eredita -> listOf("eredita", it.eroe.id, "")
          is Avviso.Astrale -> listOf("astrale", "", "")
          is Avviso.Bottino -> listOf("bottino", it.eroe.id, it.dado)
          is Avviso.Subito -> listOf("subito", it.mostro.id, "")
        }
      },
      "eroi" to p.eroi.map { e ->
        listOf(costoAbilita(e), disinnesca(e), artefattiDi(e), sotto(e), arma(e)?.id, voci(contoDifesa(e)), ABILITA.map { ostacoli(e, it) }, ARTEFATTI.filter { vietatoA(it, e) }.map { it.id })
      },
    )
    p.bozza?.let { b ->
      val m = contoMazzo(p, b)
      out["mazzo"] = listOf(m.base, m.perStanza, m.eroi, m.totale, m.centro, m.piccole, m.altre)
      out["porte"] = porteIniziali(b.stanze)
    }
    if (i != null) {
      val m = statoMappa(i.stanze)
      out["mappa"] = listOf(m.coperte, m.carte, m.esplorate, m.partenza, m.senzaPorta, bloccati(i), tuttoRaggiungibile(i), dopoChi(p))
      out["mostri"] = i.mostri.map { x -> val s = statMostro(p, x); listOf(s.mv, s.ad, s.dd, copione(x)) }
      out["turni"] = p.eroi.map { e -> val c = contoMovimento(p, e); listOf(c.dadi, c.bonus, c.sicuro, c.nota, voci(Conto(c.voci, 0)), voci(contoAttacco(p, e, arma(e), i.mostri.firstOrNull()))) }
      i.duello?.let {
        val c = contoDuello(p, it)
        out["duello"] = listOf(
          c.ae?.id, c.am?.id, c.de?.id, c.dm?.id, c.w?.id, voci(c.attacco), voci(c.difesa), c.dadiA, c.dadiD, c.para, c.teschi, c.scudi, c.ferite, c.schivata, c.invulnerabile, c.bp,
          c.previsione.media, c.previsione.aSegno, c.previsione.abbatte,
        )
      }
    }
    return j(out)
  }

  /* ---- Dalle azioni scritte in JSON a quelle Kotlin ---- */

  /** Una modifica parziale: i campi dati prendono il posto di quelli di adesso, dentro missione e signore uno per uno. */
  private inline fun <reified T> ritocco(v: JsonElement): (T) -> T = { x ->
    val base = json.encodeToJsonElement(x).jsonObject
    json.decodeFromJsonElement(JsonObject(base + v.jsonObject.mapValues { (k, y) -> if (k == "missione" || k == "signore") JsonObject(base.getValue(k).jsonObject + y.jsonObject) else y }))
  }

  private fun azione(z: JsonObject): Azione {
    fun s(k: String) = z.getValue(k).jsonPrimitive.content
    fun sn(k: String) = z[k]?.jsonPrimitive?.contentOrNull
    fun n(k: String) = z.getValue(k).jsonPrimitive.int
    fun nn(k: String) = z[k]?.jsonPrimitive?.int
    fun b(k: String) = z[k]?.jsonPrimitive?.booleanOrNull == true
    fun dadi(k: String) = z[k]?.jsonArray?.map { it.jsonPrimitive.int } ?: emptyList()
    val v = z["v"]
    return when (val a = s("a")) {
      "opzioni" -> Azione.CambiaOpzioni(ritocco(v!!))
      "rinomina" -> Azione.Rinomina(s("nome"))
      "bozza" -> Azione.CambiaBozza(ritocco(v!!))
      "prepara" -> Azione.Prepara(TipoBozza.valueOf(s("tipo")))
      "lascia-bozza" -> Azione.LasciaBozza
      "eroe-nuovo" -> Azione.EroeNuovo(s("classe"))
      "eroe-togli" -> Azione.EroeTogli(s("id"))
      "eroe" -> Azione.CambiaEroe(s("id"), sn("nota"), ritocco(v!!))
      "scuole" -> Azione.CambiaScuole(s("id"), json.decodeFromJsonElement(z.getValue("scuole")))
      "entra" -> Azione.Entra
      "mov-tira" -> Azione.MovTira(dadi("dadi"))
      "mov-passi" -> Azione.MovPassi(n("n"))
      "mov-fine" -> Azione.MovFine
      "azione" -> Azione.Agisce(s("testo"))
      "turno-fine" -> Azione.TurnoFine
      "procedura" -> Azione.CambiaProcedura(json.decodeFromJsonElement(v!!))
      "porta-stanza" -> Azione.PortaStanza
      "stanza-aperta" -> Azione.StanzaAperta
      "porta-corridoio" -> Azione.PortaCorridoio
      "corridoio-fatto" -> Azione.CorridoioFatto
      "cerca-mobile" -> Azione.CercaMobile(sn("stanza"), sn("arredo"), s("mobile"))
      "mobile-tiro" -> Azione.MobileTiro(n("tiro"))
      "voci" -> Azione.Voci(json.decodeFromJsonElement(z.getValue("aggiungi")), nn("chiudi"))
      "mobile-fatto" -> Azione.MobileFatto(b("ancora"))
      "cerca-tesoro" -> Azione.CercaTesoro(sn("stanza"))
      "porta-segreta" -> Azione.PortaSegreta(sn("stanza"), b("trovata"))
      "stanza" -> Azione.CambiaStanza(s("id"), ritocco(v!!))
      "arredo" -> Azione.ArredoMetti(s("stanza"), s("tipo"))
      "arredo-togli" -> Azione.ArredoTogli(s("stanza"), s("id"))
      "indizi" -> Azione.Indizi(n("n"))
      "missione" -> Azione.CambiaMissione(ritocco(v!!))
      "mostro" -> {
        val m = z.getValue("m").jsonObject
        fun ms(k: String) = m[k]?.jsonPrimitive
        Azione.MettiMostri(
          NuovoMostro(
            ms("tipo")!!.content, ms("nome")!!.content, ms("mv")!!.int, ms("ad")!!.int, ms("dd")!!.int, ms("bpMax")!!.int, ms("mp")!!.int, Stile.valueOf(ms("stile")!!.content),
            ms("incantesimi")?.int, ms("nonMorto")?.boolean, ms("nota")?.content, ms("signore")?.boolean, ms("taglia")?.int, ms("tagliaDado")?.content,
          ),
          n("n"), b("subito"),
        )
      }
      "mostro-cambia" -> Azione.CambiaMostro(s("id"), ritocco(v!!))
      "mostro-via" -> Azione.MostroVia(s("id"))
      "mostro-agito" -> Azione.MostroAgito(s("id"))
      "mostri-fine" -> Azione.MostriFine
      "evento-tiro" -> Azione.EventoTiro(n("n"))
      "evento-carta" -> Azione.EventoCarta(sn("carta"))
      "evento-risolto" -> Azione.EventoRisolto
      "duello" -> Azione.ApriDuello(json.decodeFromJsonElement(v!!))
      "duello-cambia" -> Azione.CambiaDuello(ritocco(v!!))
      "ferite" -> Azione.Ferite
      "lancia" -> Azione.Lancia(s("eroe"), s("carta"), sn("bersaglio"), dadi("dadi"))
      "scarta-magia" -> Azione.ScartaMagia(s("eroe"), s("carta"), s("fonte"))
      "effetto" -> Azione.Applica(json.decodeFromJsonElement(z.getValue("eroi")), json.decodeFromJsonElement(z.getValue("e")), s("fonte"), nn("valore"), nn("chiudi"))
      "fonte-chiudi" -> Azione.FonteChiudi(n("n"))
      "condizione" -> Azione.TiroCondizione(s("eroe"), s("cond"), n("dado"), sn("faccia")?.let(Faccia::valueOf))
      "condizione-via" -> Azione.CondizioneVia(s("eroe"), s("cond"))
      "mod-via" -> Azione.ModVia(s("eroe"), s("mod"))
      "prendi" -> Azione.Prendi(s("eroe"), json.decodeFromJsonElement(z.getValue("o")), b("usa"))
      "togli" -> Azione.Togli(s("eroe"), s("oggetto"))
      "passa" -> Azione.Passa(s("da"), s("a_"), s("oggetto"))
      "impugna" -> Azione.Impugna(s("eroe"), s("oggetto"))
      "bevi" -> Azione.Bevi(s("eroe"), s("oggetto"), nn("valore"))
      "abilita-usa" -> Azione.AbilitaUsa(s("eroe"), s("id"))
      "cade" -> Azione.Cade(s("eroe"))
      "eredita" -> Azione.Eredita(s("eroe"), sn("a_"))
      "bottino" -> Azione.RiscuotiBottino(s("id"), n("valore"))
      "astrale" -> Azione.TiroAstrale(n("valore"))
      "concludi" -> Azione.Concludi(EsitoImpresa.valueOf(s("esito")))
      "ricompensa" -> Azione.TiroRicompensa(n("dado"))
      "premio" -> Azione.Premio(s("eroe"), n("dado"))
      "caccia-esito" -> Azione.CacciaEsito(b("vinta"), sn("eroe"))
      "citta" -> Azione.Citta
      "compra" -> Azione.Compra(s("eroe"), json.decodeFromJsonElement(z.getValue("o")), n("prezzo"))
      "vendi" -> Azione.Vendi(s("eroe"), s("oggetto"), n("prezzo"))
      "impara" -> Azione.Impara(s("eroe"), s("id"), s("nome"), s("nota"), n("prezzo"), b("tomo"))
      "dimentica" -> Azione.Dimentica(s("eroe"), s("id"))
      "emporio" -> Azione.Emporio(n("pezzi"))
      "rimpiazza" -> Azione.Rimpiazza(s("eroe"), b("torna"))
      "ritira" -> Azione.Ritira(s("eroe"))
      else -> error("Azione sconosciuta: $a")
    }
  }
}
