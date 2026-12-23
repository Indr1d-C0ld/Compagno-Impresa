package army.dns.timrouter.compagno.motore

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatiTest {
  /** Un campo dei JSON che il modello non conosce si perderebbe in silenzio: qui è un errore. */
  private val severo = Json { ignoreUnknownKeys = false }
  private inline fun <reified T> legge(nome: String) = severo.decodeFromString<T>(leggi(nome))

  @Test fun `i JSON non hanno campi sconosciuti`() {
    legge<List<Classe>>("eroi"); legge<List<TipoMostro>>("mostri"); legge<List<Oggetto>>("armeria"); legge<TabelleCampagna>("campagna"); legge<List<Regola>>("regole")
    legge<List<Mobile>>("carte/mobilio"); legge<Map<String, Assaggio>>("carte/assaggi"); legge<List<Evento>>("carte/eventi"); legge<List<Abilita>>("carte/abilita")
    assertEquals(12, CARTE_MAGIA.size)
    assertEquals(4, POZIONI.size)
    assertEquals(10, ARTEFATTI.size)
    assertEquals(16, TAVOLOZZA.size)
    assertTrue(TAVOLOZZA.values.all { it.size == 16 })
  }

  @Test fun `gli effetti puntano a cose che esistono`() {
    fun tutti(e: Effetto): List<Effetto> = listOf(e) + listOfNotNull(e.ok, e.ko, e.sopra, e.sotto).flatMap(::tutti)
    val effetti = (MOBILIO.flatMap { it.esiti.orEmpty() }.flatMap { it.effetti.orEmpty() } + ASSAGGI.values.flatMap { it.esiti }.flatMap { it.effetti.orEmpty() } + EVENTI.flatMap { it.effetti.orEmpty() } +
      ABILITA.flatMap { it.effetti.orEmpty() } + POZIONI.flatMap { it.effetti.orEmpty() }).flatMap(::tutti)
    for (e in effetti) when (e.t) {
      "mostro" -> assertTrue("$e", MOSTRI.trova(e.id) != null)
      "oggetto" -> assertTrue("$e", ARMERIA.trova(e.id) != null)
      "cond" -> assertTrue("$e", e.id in CONDIZIONI)
      "mobile", "tabella" -> assertTrue("$e", MOBILIO.trova(e.id) != null)
      "assaggio" -> assertTrue("$e", e.id in ASSAGGI)
      "mod", "max" -> assertTrue("$e", e.cosa != null)
    }
  }

  @Test fun `il tabellone e quello stampato`() {
    assertEquals(22, STANZE.size)
    assertEquals(11, numeroStanza(CENTRALE))
    assertTrue(STANZE.all { s -> VICINE.getValue(s).all { s in VICINE.getValue(it) } })
  }
}
