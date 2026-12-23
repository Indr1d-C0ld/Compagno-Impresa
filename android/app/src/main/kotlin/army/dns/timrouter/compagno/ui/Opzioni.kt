package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import army.dns.timrouter.compagno.BuildConfig

@Composable fun Opzioni(p: Partita, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  val u = LocalUscite.current
  val o = p.opzioni
  val i = p.impresa
  fun imposta(v: (Opzioni) -> Opzioni) = g.agisci(Azione.CambiaOpzioni(v))
  Foglio("Opzioni", "opzioni", onChiudi) {
    Campo("Nome della partita", p.nome) { v -> g.agisci(Azione.Rinomina(v.trim().ifEmpty { p.nome })) }
    Column {
      Spunta("Usiamo i dadi veri", o.dadiFisici, "Li tirate voi e toccate il risultato") { v -> imposta { it.copy(dadiFisici = v) } }
      Spunta("Niente dadi movimento senza mostri", o.passoSicuro, "Senza Zargon ogni dado vale 4") { v -> imposta { it.copy(passoSicuro = v) } }
      Spunta("Teniamo la mappa nell'app", o.mappa) { v -> imposta { it.copy(mappa = v) } }
      Spunta("Cacciatore Astrale", o.astrale, "Regola del mazzo Artefatti") { v -> imposta { it.copy(astrale = v) } }
    }
    Scelta("Pixel dello schermo", g.taglia, Taglia.entries.map { Opzione(it.name, it.nome) }) { g.cambiaTaglia(it) }
    Piega("Il nostro dado da combattimento è diverso") {
      val d = o.dado
      Passo("Teschi", d.teschi, max = 6) { v -> imposta { it.copy(dado = it.dado.copy(teschi = v)) } }
      Passo("Scudi bianchi", d.bianchi, max = 6) { v -> imposta { it.copy(dado = it.dado.copy(bianchi = v)) } }
      Passo("Scudi neri", d.neri, max = 6) { v -> imposta { it.copy(dado = it.dado.copy(neri = v)) } }
      val somma = d.teschi + d.bianchi + d.neri
      if (somma != 6) Striscia("Le facce sono $somma: devono essere 6.")
    }
    if (i != null && i.epilogo == null) FinisciImpresa(onFatto = onChiudi)
    Azioni {
      Tasto("Salva il diario", icona = "diario", aSinistra = true) { u.esportaDiario() }
      Tasto("Esporta la partita", icona = "mappa", nota = "Per un altro dispositivo", aSinistra = true) { u.esporta(null, p.nome) }
      Tasto("Alla soglia", icona = "porta", nota = "La partita resta salvata", aSinistra = true) { g.chiudi() }
    }
    u.errore?.let { Striscia(it) }
    Tenue("Versione ${BuildConfig.VERSION_NAME}. Funziona senza rete e non raccoglie niente.")
  }
}
