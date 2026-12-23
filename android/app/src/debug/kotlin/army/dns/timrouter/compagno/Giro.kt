package army.dns.timrouter.compagno

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import army.dns.timrouter.compagno.deposito.Negozio
import army.dns.timrouter.compagno.motore.*
import army.dns.timrouter.compagno.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Solo nella versione di prova: disegna una dopo l'altra le partite scritte in files/giro.jsonl, in tutte le loro viste.
 * Se una situazione rompe una schermata, nel registro resta il numero della riga. Lo lancia `prove/giro.sh`.
 *
 *   --ei da N        comincia dalla riga N       --ei ferma V    si ferma sulla vista V della riga `da`, per fotografarla
 */
class Giro : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
    super.onCreate(savedInstanceState)
    Arte.apri(this)
    val g = Negozio.di(this)
    val da = intent.getIntExtra("da", 0)
    val ferma = intent.getIntExtra("ferma", -1)
    setContent {
      var vista by remember { mutableIntStateOf(0) }
      var riga by remember { mutableIntStateOf(-1) }
      LaunchedEffect(Unit) {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = false }
        val righe = File(filesDir, "giro.jsonl").readLines()
        val t0 = System.currentTimeMillis()
        var fatte = 0
        for (n in da until righe.size) {
          val p = withContext(Dispatchers.Default) { json.decodeFromString(Partita.serializer(), righe[n]) }
          g.mostra(p)
          riga = n
          for (v in if (ferma >= 0) listOf(ferma) else (0 until quante(p)).toList()) {
            vista = v
            Log.i("GIRO", "riga $n vista $v")
            repeat(2) { withFrameNanos { } }
            fatte++
          }
          if (ferma >= 0) return@LaunchedEffect
        }
        Log.i("GIRO", "FINITO: $fatte schermate in ${(System.currentTimeMillis() - t0) / 1000} s")
      }
      Radice(g) { ConFinestre { val p = g.p; if (riga >= 0 && p != null) key(riga, vista) { Una(g, p, vista) } } }
    }
  }
  private val dungeon = 14
  private val altrove = 9
  private fun quante(p: Partita) = if (p.luogo == Luogo.dungeon) dungeon else altrove

  @Composable private fun Una(g: Negozio, p: Partita, v: Int) {
    val e = p.eroi.getOrNull(p.seq % maxOf(1, p.eroi.size))
    CompositionLocalProvider(LocalOpzioni provides p.opzioni) {
      when {
        v == 0 || e == null -> Schermo(g, false)
        v <= Pagina.entries.size -> SchedaEroe(p, e.id, Pagina.entries[v - 1]) {}
        else -> when (v - Pagina.entries.size) {
          1 -> Magie(p, e) {}
          2 -> UsaAbilita(p, e) {}
          3 -> AggiungiOggetto(e, Scaffale.entries[p.seq % Scaffale.entries.size]) {}
          4 -> Opzioni(p) {}
          5 -> PescaMostro(p) {}
          6 -> Tavolo(p, Vista.mostri)
          7 -> Tavolo(p, Vista.mappa)
          8 -> Tavolo(p, Vista.diario)
          else -> RegoleECarte {}
        }
      }
    }
  }
}
