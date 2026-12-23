package army.dns.timrouter.compagno.motore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StoriaTest {
  private val inizio = Storia.nuova(creaPartita("p", "Prova", TipoBozza.singola, 0))
  private fun Storia.fa(vararg z: Azione, ora: Long = 100_000) = agisci(z.toList(), ora)

  @Test fun `annullare e ripetere riporta alla stessa partita`() {
    val a = inizio.fa(Azione.Entra)
    val b = a.fa(Azione.TurnoFine)
    assertEquals(Fase.mostri, b.p.impresa!!.fase)
    val c = b.vai(-1)
    assertEquals(a.p, c.p)
    assertTrue(c.puoRipetere)
    assertEquals(b.p, c.vai(1).p)
    // Una mossa nuova dopo aver annullato cancella la strada vecchia.
    val d = c.fa(Azione.MovFine)
    assertFalse(d.puoRipetere)
    assertEquals(d.punta, d.ultimo)
    assertEquals(inizio.p, inizio.vai(-1).p)
  }

  @Test fun `i ritocchi ravvicinati contano come un passo solo`() {
    val a = inizio.fa(Azione.CambiaBozza { it.copy(passo = 1) }, ora = 1000).fa(Azione.CambiaBozza { it.copy(passo = 2) }, ora = 2000)
    assertEquals(1, a.punta)
    val b = a.fa(Azione.CambiaBozza { it.copy(passo = 3) }, ora = 9000)
    assertEquals(2, b.punta)
    assertEquals(2, b.vai(-1).p.bozza!!.passo)
    // Dopo un Annulla si comincia un passo nuovo, anche subito.
    assertEquals(2, b.vai(-1).fa(Azione.CambiaBozza { it.copy(passo = 4) }, ora = 9100).punta)
  }

  @Test fun `la memoria ha un fondo e i numeri non ricominciano`() {
    var s = inizio
    repeat(150) { s = s.fa(Azione.Rinomina("n$it"), ora = it * 10_000L) }
    assertEquals(Storia.MEMORIA, s.passi.size)
    assertEquals(150, s.punta)
    assertEquals(150, s.ultimo)
    repeat(200) { s = s.vai(-1) }
    assertEquals("n30", s.p.nome)
    assertFalse(s.puoAnnullare)
  }

  @Test fun `piu azioni insieme sono un passo e si descrivono con la prima voce del diario`() {
    val s = inizio.fa(Azione.Entra).fa(Azione.Agisce("cerca."), Azione.TurnoFine)
    assertEquals(2, s.punta)
    assertEquals("Barbaro: cerca.", s.passo.cosa)
  }

  @Test fun `una partita esportata torna uguale, un file qualsiasi no`() {
    val p = inizio.fa(Azione.Entra, Azione.MettiMostri(mostroDa("goblin"), 2)).p
    assertEquals(p, daFile(inFile(p)))
    assertThrows(FileEstraneo::class.java) { daFile("ciao") }
    assertThrows(FileEstraneo::class.java) { daFile("{}") }
    assertThrows(FileEstraneo::class.java) { daFile("""{"formato":"altro","versione":2,"partita":{"v":2}}""") }
    assertEquals("la-citta-dell-orco.impresa.json", nomeFile("La città dell'Orco!"))
    assertTrue(diario(p).contains("- Si entra nel dungeon"))
  }
}
