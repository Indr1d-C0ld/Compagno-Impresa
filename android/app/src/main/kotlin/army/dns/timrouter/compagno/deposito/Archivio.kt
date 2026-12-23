package army.dns.timrouter.compagno.deposito

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import army.dns.timrouter.compagno.motore.Partita
import army.dns.timrouter.compagno.motore.Passo
import army.dns.timrouter.compagno.motore.Storia
import army.dns.timrouter.compagno.motore.json
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Una partita nell'elenco della soglia. */
data class Scheda(val id: String, val nome: String, val punta: Int, val aggiornata: Long, val dove: String, val ritratti: List<String>)

/** Le partite in SQLite. Ogni passo è una riga: annullare funziona anche dopo aver chiuso l'app. */
class Archivio(contesto: Context) : SQLiteOpenHelper(contesto, "partite.db", null, 1) {
  override fun onConfigure(db: SQLiteDatabase) { db.enableWriteAheadLogging() }
  // Con il WAL, FULL scrive davvero su disco a ogni passo: una batteria che finisce non porta via la mossa.
  override fun onOpen(db: SQLiteDatabase) { db.rawQuery("PRAGMA synchronous = FULL", null).use { it.moveToFirst() } }
  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL("CREATE TABLE schede (id TEXT PRIMARY KEY, nome TEXT NOT NULL, punta INTEGER NOT NULL, aggiornata INTEGER NOT NULL, dove TEXT NOT NULL, ritratti TEXT NOT NULL)")
    db.execSQL("CREATE TABLE passi (partita TEXT NOT NULL, n INTEGER NOT NULL, cosa TEXT NOT NULL, tipo TEXT NOT NULL, dati BLOB NOT NULL, PRIMARY KEY (partita, n))")
  }
  override fun onUpgrade(db: SQLiteDatabase, vecchia: Int, nuova: Int) = Unit

  fun elenco(): List<Scheda> = readableDatabase.rawQuery("SELECT id, nome, punta, aggiornata, dove, ritratti FROM schede ORDER BY aggiornata DESC", null).use { c ->
    buildList { while (c.moveToNext()) add(Scheda(c.getString(0), c.getString(1), c.getInt(2), c.getLong(3), c.getString(4), c.getString(5).split(',').filter { it.isNotEmpty() })) }
  }

  fun carica(id: String): Storia? {
    val db = readableDatabase
    val punta = db.rawQuery("SELECT punta FROM schede WHERE id = ?", arrayOf(id)).use { if (it.moveToFirst()) it.getInt(0) else return null }
    var primo = 0
    val passi = db.rawQuery("SELECT n, cosa, tipo, dati FROM passi WHERE partita = ? ORDER BY n", arrayOf(id)).use { c ->
      buildList {
        while (c.moveToNext()) {
          if (isEmpty()) primo = c.getInt(0)
          val dati = c.getBlob(3)
          add(Passo(c.getString(1), c.getString(2)) { sciogli(dati) })
        }
      }
    }
    if (passi.isEmpty()) return null
    return Storia(passi, primo, punta.coerceIn(primo, primo + passi.size - 1))
  }

  /** Scrive un passo e toglie, nella stessa transazione, quelli annullati e quelli troppo vecchi. */
  fun scrivi(s: Scheda, passo: Passo?, minimo: Int, massimo: Int) {
    val dati = passo?.let { stringi(it.p) }
    val db = writableDatabase
    db.beginTransaction()
    try {
      if (passo != null) db.insertWithOnConflict("passi", null, ContentValues().apply {
        put("partita", s.id); put("n", s.punta); put("cosa", passo.cosa); put("tipo", passo.tipo); put("dati", dati)
      }, SQLiteDatabase.CONFLICT_REPLACE)
      db.delete("passi", "partita = ? AND (n < ? OR n > ?)", arrayOf(s.id, minimo.toString(), massimo.toString()))
      db.insertWithOnConflict("schede", null, ContentValues().apply {
        put("id", s.id); put("nome", s.nome); put("punta", s.punta); put("aggiornata", s.aggiornata); put("dove", s.dove); put("ritratti", s.ritratti.joinToString(","))
      }, SQLiteDatabase.CONFLICT_REPLACE)
      db.setTransactionSuccessful()
    } finally { db.endTransaction() }
  }

  fun elimina(id: String) {
    val db = writableDatabase
    db.beginTransaction()
    try {
      db.delete("passi", "partita = ?", arrayOf(id))
      db.delete("schede", "id = ?", arrayOf(id))
      db.setTransactionSuccessful()
    } finally { db.endTransaction() }
  }

  /** Compressa: una campagna lunga supererebbe i 2 MB che Android legge in una riga sola. */
  private fun stringi(p: Partita): ByteArray = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(json.encodeToString(p).toByteArray()) } }.toByteArray()
  private fun sciogli(b: ByteArray): Partita = json.decodeFromString(GZIPInputStream(b.inputStream()).use { it.readBytes().decodeToString() })
}
