package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

private val DADI_DIFESA = Regex("dad[oi] difesa")
/** Che cosa fa un oggetto, senza ripetere ciò che la sua nota dice già. */
private fun dati(o: Oggetto): String = buildList {
  val nota = o.nota.orEmpty()
  o.dadi?.takeIf { it != 0 }?.let { add("${dadi(it)} d'attacco") }
  o.dd?.takeIf { it != 0 && !DADI_DIFESA.containsMatchIn(nota) }?.let { add("+$it difesa") }
  o.valore?.takeIf { it != 0 && o.tipo == TipoOggetto.tesoro }?.let { add("vale $it") }
  if (nota.isEmpty()) {
    if (o.diagonale == true) add("diagonale")
    if (o.distanza == true) add("a distanza")
    if (o.lancio == true) add("si lancia")
    if (o.dueMani == true) add("due mani")
    o.movMax?.let { add("movimento $it dado") }
  }
}.joinToString()
fun descriviOggetto(o: Oggetto) = listOf(dati(o), o.nota.orEmpty()).filter { it.isNotEmpty() }.joinToString(". ")

enum class Scaffale(val nome: String) { armeria("Armeria"), pozioni("Pozioni"), artefatti("Artefatti"), mano("A mano") }

/** Aggiunge un oggetto trovato: dal catalogo o scritto dalla carta che avete in mano. */
@Composable fun AggiungiOggetto(eroe: Eroe, primo: Scaffale = Scaffale.armeria, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  var s by remember { mutableStateOf(primo) }
  var x by remember { mutableStateOf(Oggetto("carta", "", if (primo == Scaffale.artefatti) TipoOggetto.artefatto else TipoOggetto.altro, nota = "")) }
  fun prendi(o: Oggetto) { g.agisci(Azione.Prendi(eroe.id, o)); onChiudi() }
  Foglio("Oggetto per ${eroe.nome}", "zaino", onChiudi) {
    Scelta("Scaffale", s, Scaffale.entries.map { Opzione(it, it.nome) }, muto = true) { s = it }
    if (s != Scaffale.mano) Column { (when (s) { Scaffale.armeria -> ARMERIA; Scaffale.pozioni -> POZIONI; else -> ARTEFATTI }).forEachIndexed { n, o ->
      VoceElenco(n == 0, destra = { Tasto("Prendi", piccolo = true) { prendi(o) } }) { Secco(o.nome); Tenue(descriviOggetto(o)); if (vietatoA(o, eroe)) Tenue("${eroe.nome} non può usarlo.") }
    } } else {
      Campo("Nome sulla carta", x.nome) { x = x.copy(nome = it) }
      Scelta("Che cos'è", x.tipo, listOf(TipoOggetto.arma to "Arma", TipoOggetto.armatura to "Armatura", TipoOggetto.artefatto to "Artefatto", TipoOggetto.tesoro to "Tesoro", TipoOggetto.altro to "Altro").map { (v, t) -> Opzione(v, t) }) { x = x.copy(tipo = it) }
      if (x.tipo == TipoOggetto.arma) Passo("Dadi attacco", x.dadi ?: 1, max = 9, icona = "attacco") { x = x.copy(dadi = it) }
      if (x.tipo == TipoOggetto.armatura || x.tipo == TipoOggetto.artefatto) Passo("Dadi difesa in più", x.dd ?: 0, max = 5, icona = "difesa") { x = x.copy(dd = it) }
      if (x.tipo == TipoOggetto.arma || x.tipo == TipoOggetto.armatura) Spunta("È un artefatto", x.artefatto == true) { x = x.copy(artefatto = it) }
      if (x.tipo == TipoOggetto.tesoro) Campo("Valore in monete", x.valore?.takeIf { it > 0 }?.toString() ?: "", numero = true) { x = x.copy(valore = cifre(it).toIntOrNull() ?: 0) }
      Campo("Che cosa fa", x.nota.orEmpty(), righe = 2) { x = x.copy(nota = it) }
      Tasto("Metti nello zaino", Modifier.fillMaxWidth(), tinta = Tinta.oro, acceso = x.nome.isNotBlank()) { prendi(x) }
    }
  }
}
