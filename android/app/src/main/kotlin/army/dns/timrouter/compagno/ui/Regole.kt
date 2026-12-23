package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import java.text.Normalizer

private val ACCENTI = Regex("\\p{M}")
fun senzaAccenti(s: String) = ACCENTI.replace(Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD), "")
private val SPAZI = Regex("\\s+")

private enum class Parte(val nome: String) { regole("Regole"), mostri("Mostri"), mobili("Mobili"), magie("Magie"), eventi("Eventi"), armi("Armi") }
private class Trovato(val chiave: String, val testo: String, val disegna: @Composable ColumnScope.() -> Unit)

/** Tutto ciò che si può cercare, con il testo già pronto per il confronto. */
private val INDICE: Map<Parte, List<Trovato>> by lazy {
  fun voce(k: String, vararg t: String?, d: @Composable ColumnScope.() -> Unit) = Trovato(k, senzaAccenti(t.filterNotNull().joinToString(" ")), d)
  mapOf(
    Parte.regole to REGOLE.map { x -> voce(x.id, x.titolo, x.testo, x.gruppo) { TitoloDoro(x.titolo, piccolo = true); Testo(x.testo); Tenue("${x.gruppo}. Fonte: ${x.fonte}.") } },
    Parte.mostri to MOSTRI.map { x -> voce(x.id, x.nome) { Row(horizontalArrangement = vano(5), verticalAlignment = CentroV) {
      Disegno("ritratti/${x.id}-40", fondo = "nicchia-40")
      Column(Modifier.weight(1f), vano(2)) {
        TitoloDoro(x.nome, piccolo = true)
        RigaValori("Movimento" to "${x.mv}", "Attacco" to "${x.ad}", "Difesa" to "${x.dd}", "Corpo" to "${x.bp}", "Mente" to "${x.mp}")
        if (x.confermare == true) Tenue("Da controllare sulla vostra carta.")
      }
    } } },
    Parte.mobili to MOBILIO.map { x -> voce(x.id, x.nome, *x.esiti.orEmpty().map { it.testo }.toTypedArray()) {
      var apri by remember { mutableStateOf(false) }
      Riga(Modifier.fillMaxWidth().tocco(etichetta = if (apri) "Chiudi" else "Apri") { apri = !apri }, 5) { Disegno("arredi/${x.id}-40"); TitoloDoro(x.nome, Modifier.weight(1f), piccolo = true); Testo(if (apri) "−" else "+", stile = Stili.voce, colore = Vga.oro[13]) }
      if (apri) { for (y in x.esiti.orEmpty()) Riga { Secco(if (y.da == y.a) "${y.da}" else "${y.da}-${y.a}", Modifier.width(26.dp)); Testo(y.testo, Modifier.weight(1f)) }; x.invito?.let { Testo(it) } }
    } },
    Parte.magie to CARTE_MAGIA.map { x -> voce(x.id, x.nome, x.en, x.scuola.name, x.nota) { Riga { Disegno("icone/${x.scuola.name}"); TitoloDoro(x.nome, piccolo = true) }; Testo(x.nota); Tenue(x.en) } },
    Parte.eventi to EVENTI.map { x -> voce(x.id, x.nome, x.en, x.nota) { TitoloDoro(x.nome, piccolo = true); Testo(x.nota); Tenue(x.en) } },
    Parte.armi to ARMERIA.map { x -> voce(x.id, x.nome, x.nota) { TitoloDoro(x.nome + (x.costo?.takeIf { it > 0 }?.let { ", $it monete" } ?: ""), piccolo = true); Testo(descriviOggetto(x)); if (x.confermare == true) Tenue("Prezzo da controllare sulla vostra carta.") } },
  )
}

/** Regole, mostri, mobili, magie ed eventi: tutto cercabile a partita in corso, senza muovere niente. */
@Composable fun RegoleECarte(onChiudi: () -> Unit) {
  var q by remember { mutableStateOf("") }
  var parte by remember { mutableStateOf(Parte.regole) }
  Foglio("Regole e carte", "libro", onChiudi) {
    val parole = remember(q) { senzaAccenti(q).split(SPAZI).filter { it.isNotEmpty() } }
    val trovati = remember(parole) { INDICE.mapValues { (_, v) -> v.filter { x -> parole.all { it in x.testo } } } }
    Scrittura(q, { q = it }, Modifier.fillMaxWidth(), segnaposto = "Cerca: fossa, Mente a zero, goblin…")
    Scelta("Sezione", parte, Parte.entries.map { Opzione(it, it.nome + if (parole.isEmpty()) "" else " ${trovati.getValue(it).size}") }, muto = true, perRiga = 3) { parte = it }
    val qui = trovati.getValue(parte)
    if (qui.isEmpty()) Tenue("Qui niente. Guardate nelle altre sezioni, o cercate una parola più corta.")
    Column { qui.forEachIndexed { n, x -> key(x.chiave) { Column((if (n == 0) Modifier else Modifier.rigo().padding(top = 7.dp)).fillMaxWidth().padding(bottom = 4.dp), vano(2)) { x.disegna(this) } } } }
  }
}
