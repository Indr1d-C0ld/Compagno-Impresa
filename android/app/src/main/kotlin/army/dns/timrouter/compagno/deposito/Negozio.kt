package army.dns.timrouter.compagno.deposito

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import army.dns.timrouter.compagno.motore.Azione
import army.dns.timrouter.compagno.motore.FileEstraneo
import army.dns.timrouter.compagno.motore.OPZIONI
import army.dns.timrouter.compagno.motore.Partita
import army.dns.timrouter.compagno.motore.Passo
import army.dns.timrouter.compagno.motore.Storia
import army.dns.timrouter.compagno.motore.TipoBozza
import army.dns.timrouter.compagno.motore.creaPartita
import army.dns.timrouter.compagno.motore.daFile
import army.dns.timrouter.compagno.motore.diario
import army.dns.timrouter.compagno.motore.doveSiamo
import army.dns.timrouter.compagno.motore.inFile
import army.dns.timrouter.compagno.motore.inGioco
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** La partita aperta e l'elenco di quelle salvate. Lo stato si tocca solo dal filo principale; il disco ha un filo suo, in ordine. */
class Negozio private constructor(private val contesto: Context) {
  private val archivio = Archivio(contesto)
  private val note = contesto.getSharedPreferences("compagno", Context.MODE_PRIVATE)
  private val vita = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  @OptIn(ExperimentalCoroutinesApi::class) private val disco = Dispatchers.IO.limitedParallelism(1)

  var pronto by mutableStateOf(false); private set
  var schede by mutableStateOf(emptyList<Scheda>()); private set
  var storia by mutableStateOf<Storia?>(null); private set
  /** Il salvataggio non riesce: l'interfaccia lo dice e propone di esportare. */
  var guasto by mutableStateOf<String?>(null); private set
  /** L'ultima volta l'app si è chiusa per un errore con questa partita aperta. */
  var inciampo by mutableStateOf<String?>(null); private set
  val p: Partita? get() = storia?.p

  init {
    vita.launch {
      try {
        schede = withContext(disco) { archivio.elenco() }
        inciampo = note.getString(INCIAMPO, null)
        note.edit().remove(INCIAMPO).apply()
        note.getString(ULTIMA, null)?.let { carica(it) }
        if (storia == null) inciampo = null
      } catch (e: Exception) { guasto = e.message ?: e.toString() }
      pronto = true
    }
  }

  private suspend fun carica(id: String) {
    // La partita di adesso si legge fuori dal filo principale; i passi vecchi solo se si annulla.
    val s = withContext(disco) { archivio.carica(id)?.also { it.p } }
    ricorda(if (s == null) null else id)
    if (s != null) storia = s
  }
  fun apri(id: String) { vita.launch { try { carica(id) } catch (e: Exception) { guasto = e.message ?: e.toString() } } }
  fun chiudi() { ricorda(null); storia = null; inciampo = null }
  private fun ricorda(id: String?) = note.edit().putString(ULTIMA, id).apply()

  private fun salva(passo: Passo?) {
    val s = storia ?: return
    val p = s.p
    val scheda = Scheda(p.id, p.nome, s.punta, p.aggiornata, doveSiamo(p), inGioco(p).map { it.ritratto })
    schede = listOf(scheda) + schede.filter { it.id != p.id }
    vita.launch {
      guasto = try { withContext(disco) { archivio.scrivi(scheda, passo, s.primo, s.ultimo) }; null } catch (e: Exception) { e.message ?: e.toString() }
    }
  }

  private fun comincia(p: Partita) {
    ricorda(p.id)
    val s = Storia.nuova(p)
    storia = s
    salva(s.passo)
  }
  fun nuova(tipo: TipoBozza, nome: String) = comincia(creaPartita(UUID.randomUUID().toString(), nome, tipo, System.currentTimeMillis(), OPZIONI))
  fun elimina(id: String) { vita.launch { withContext(disco) { archivio.elimina(id) }; schede = schede.filter { it.id != id } } }

  fun agisci(vararg azioni: Azione) {
    val s = storia?.agisci(azioni.toList(), System.currentTimeMillis()) ?: return
    inciampo = null
    storia = s
    salva(s.passo)
  }
  /** Per le prove: mostra una partita senza salvarla. */
  internal fun mostra(q: Partita) { inciampo = null; storia = Storia.nuova(q) }
  fun annulla() = vai(-1)
  fun ripeti() = vai(1)
  /** Riapre la partita com'è, dopo un inciampo. */
  fun riprova() { inciampo = null }
  private fun vai(d: Int) { val s = storia ?: return; inciampo = null; storia = s.vai(d); if (storia !== s) salva(null) }

  /* ---- File ---- */

  private suspend fun partita(id: String?): Partita? = if (id == null || id == p?.id) p else withContext(disco) { archivio.carica(id)?.p }
  fun esporta(id: String?, dove: Uri) = scrivi(dove) { partita(id)?.let(::inFile) }
  fun esportaDiario(dove: Uri) = scrivi(dove) { p?.let(::diario) }
  private fun scrivi(dove: Uri, testo: suspend () -> String?) {
    vita.launch {
      try {
        val t = testo() ?: return@launch
        withContext(Dispatchers.IO) { checkNotNull(contesto.contentResolver.openOutputStream(dove, "wt")) { "il file non si apre" }.use { it.write(t.toByteArray()) } }
      } catch (e: Exception) { guasto = e.message ?: e.toString() }
    }
  }
  /** Restituisce che cosa non va, o null se la partita è aperta. */
  suspend fun importa(da: Uri): String? = try {
    val testo = withContext(Dispatchers.IO) { checkNotNull(contesto.contentResolver.openInputStream(da)).use { it.readNBytesCompat(20_000_000).decodeToString() } }
    val q = withContext(Dispatchers.Default) { daFile(testo) }
    // Se esiste già una partita con lo stesso codice, l'importata le si affianca.
    val gemella = schede.any { it.id == q.id }
    comincia(q.copy(id = if (gemella) UUID.randomUUID().toString() else q.id, nome = if (gemella) "${q.nome} (copia)" else q.nome, aggiornata = System.currentTimeMillis()))
    null
  } catch (e: FileEstraneo) { e.message } catch (_: Exception) { "Il file non si legge." }

  /* ---- Impostazioni di questo telefono ---- */

  /** Chi ha già chiesto al telefono caratteri grandi parte con i pixel grossi. */
  var taglia by mutableStateOf(note.getString(TAGLIA, null) ?: if (contesto.resources.configuration.fontScale >= 1.3f) "grossi" else "medi"); private set
  fun cambiaTaglia(t: String) { taglia = t; note.edit().putString(TAGLIA, t).apply() }

  companion object {
    private const val ULTIMA = "ultima-partita"
    private const val TAGLIA = "taglia-pixel"
    private const val INCIAMPO = "inciampo"
    @Volatile private var unico: Negozio? = null
    fun di(c: Context) = unico ?: synchronized(this) { unico ?: Negozio(c.applicationContext).also { unico = it } }

    /** Se una schermata si rompe, al prossimo avvio si propone di annullare l'ultimo passo invece di rompersi di nuovo. */
    fun sorveglia(c: Context) {
      val n = c.applicationContext.getSharedPreferences("compagno", Context.MODE_PRIVATE)
      val prima = Thread.getDefaultUncaughtExceptionHandler()
      Thread.setDefaultUncaughtExceptionHandler { filo, e ->
        n.edit().putString(INCIAMPO, e.toString().take(300)).commit()
        prima?.uncaughtException(filo, e)
      }
    }
  }
}

/** Legge al massimo `n` byte: un file sbagliato ed enorme non deve riempire la memoria. */
private fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
  val b = java.io.ByteArrayOutputStream()
  val pezzo = ByteArray(1 shl 16)
  while (b.size() < n) { val k = read(pezzo); if (k < 0) break; b.write(pezzo, 0, k) }
  return b.toByteArray()
}
