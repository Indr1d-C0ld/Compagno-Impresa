package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

private val DURATA = mapOf(Durata.impresa to "per tutta l'impresa", Durata.attacco to "al prossimo attacco", Durata.difesa to "alla prossima difesa", Durata.ferita to "fino alla prossima ferita")
private val DONI = mapOf("corpo" to "+1 Corpo massimo e guarigione", "oro" to "1000 monete", "abilita" to "un'abilità", "artefatto" to "un artefatto")

fun descrivi(e: Effetto): String {
  val per = e.per ?: 1
  val v = e.dado?.let { it.replace("1d6", "un dado").replace("2d6", "due dadi").replace("3d6", "tre dadi") + if (per > 1) " × $per" else "" } ?: ""
  val val0 = e.v
  val n = e.n ?: 0
  return when (e.t) {
    "bp" -> if (val0 == null) "Recupera $v di Corpo" else "${segno(val0)} Corpo"
    "mp" -> if (val0 == null) "Recupera $v di Mente" else "${segno(val0)} Mente"
    "tutto" -> "Recupera tutto il Corpo e tutta la Mente"
    "oro" -> if (val0 != null && val0 != 0) "${segno(val0)} monete" else "Monete: $v"
    "meta-oro" -> "Perde metà delle monete"
    "fata" -> "Paga 100 monete e torna in piena forma"
    "valore" -> "${e.nome}: vale ${val0 ?: v} monete in città"
    "oggetto" -> "Mette l'oggetto nello zaino"
    "mod" -> "${segno(val0 ?: 0)} dado ${when (e.cosa) { Cosa.ad -> "attacco"; Cosa.dd -> "difesa"; else -> "movimento" }} ${DURATA[e.durata ?: Durata.impresa]}"
    "max" -> "${segno(val0 ?: 1)} al massimo di ${if (e.cosa == Cosa.bp) "Corpo" else "Mente"}, per sempre"
    "magia" -> "Recupera ${if (e.dado != null) "$v di incantesimi" else if (val0 == 1) "un incantesimo" else "$val0 incantesimi"}${e.scuola?.let { " di ${it.name}" } ?: ""}"
    "cond" -> CONDIZIONI[e.id]?.nome ?: "Condizione"
    "tomo" -> "Un tomo: in città un'abilità gratis"
    "patto" -> "Cede 1 Mente massima per ${DONI[e.dono] ?: "un dono"}"
    "doppio" -> "Due attacchi in questo turno"
    "mostro" -> "${if (n > 1) "$n × " else ""}${e.nome ?: MOSTRI.trova(e.id)?.nome} in campo${e.taglia?.let { ", taglia $it" } ?: ""}"
    "soglia" -> "Eventi con ${if (val0 == 6) "6" else "$val0 o più"}${if ((e.carte ?: 1) > 1) ", ${e.carte} carte per volta" else ""}"
    "carneficina" -> "+1 dado attacco a tutti fino a fine impresa"
    "fine" -> "Il turno finisce qui"
    "pesca" -> if (n == 1) "Pescate un'altra carta" else "Pescate altre $n carte"
    "mobile" -> "Compare: ${MOBILIO.trova(e.id)?.nome?.lowercase()}"
    "ancora" -> "Al prossimo turno si può cercare di nuovo."
    "errante" -> if (n == 1) "Mostro errante" else "$n mostri erranti"
    "rivela" -> "Guardate le carte di una stanza vicina, poi rimettetele coperte."
    "porta" -> "Mettete una porta nuova"
    "carta" -> "Pescate ${if (n == 1) "una carta" else "$n carte"} ${if (e.mazzo == "artefatti") "artefatto (senza quel mazzo, due equipaggiamenti)" else "equipaggiamento"}"
    "schiera" -> "Tanti mostri quanti sono gli eroi"
    "attacco" -> "${e.nome} attacca con ${e.dadi} dadi${if (e.difesa == true) "" else ", senza difesa"}"
    "prova" -> "${e.nome}: serve ${e.min} o più"
    "bivio" -> "Un dado: con ${e.min} o più va bene"
    "tabella" -> "Si tira sulla tabella: ${MOBILIO.trova(e.id)?.nome?.lowercase()}"
    "assaggio" -> ASSAGGI[e.id]?.nome ?: "Assaggiare"
    "scudo" -> "Tira la difesa: ${if (e.serve == 1) "serve uno scudo bianco" else "servono ${e.serve} scudi bianchi"}"
    "mente" -> "Un dado per ogni Punto Mente: serve almeno un 6"
    else -> ""
  }
}

private val DI_GRUPPO = setOf("mostro", "soglia", "carneficina", "fine", "pesca", "mobile")
private fun conBonus(e: Eroe, b: Bonus?): Int {
  val per = b?.per ?: return b?.fisso ?: 0
  return maxOf(per[e.classe] ?: 0, if (disinnesca(e) == Disinnesco.attrezzi) per["attrezzi"] ?: 0 else 0)
}
private val NOTA = Effetto("nota")
fun restano(voci: List<Effetto>, chiuse: List<Int>) = voci.withIndex().count { (n, e) -> n !in chiuse && e.t != "ancora" && e.t != "nota" }

@Composable fun Fatto(testo: String) = Riga(Modifier.fillMaxWidth()) { Disegno("icone/fiducia"); Tenue(testo, Modifier.weight(1f)) }

/** Risolve uno per uno gli effetti di una carta o di un mobile. */
@Composable fun VociDaRisolvere(p: Partita, voci: List<Effetto>, chiuse: List<Int>, fonte: String, chi: Eroe?, scelta: Boolean = false) {
  val fatta = scelta && chiuse.isNotEmpty()
  Pila(vano = 4) {
    voci.forEachIndexed { n, e ->
      key(n) {
        e.testo?.let { Testo(it) }
        if (e.t != "nota") {
          if (n in chiuse) Fatto(descrivi(e)) else if (!fatta) Pila(vano = 4) { VoceDaRisolvere(p, e, n, fonte, chi) }
        }
      }
    }
  }
}

@Composable private fun ColumnScope.VoceDaRisolvere(p: Partita, e: Effetto, n: Int, fonte: String, chi: Eroe?) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  val vivi = attivi(p)
  val su = e.su
  val base = when {
    su != null -> vivi.filter { it.id in su }
    e.chi == Bersagli.tutti || e.chi == Bersagli.stanza -> vivi
    e.chi == Bersagli.scegli || e.chi == Bersagli.caso || e.chi == Bersagli.stesso -> emptyList()
    chi != null && vivo(chi) -> listOf(chi)
    else -> emptyList()
  }
  var presi by remember { mutableStateOf(base.map { it.id }) }
  var apri by remember { mutableStateOf(false) }
  fun chiudi() = g.agisci(Azione.FonteChiudi(n))
  fun aggiungi(vararg v: Effetto) = g.agisci(Azione.Voci(v.toList(), n))
  if (e.t == "ancora") return Avviso(bene = true) { Testo(descrivi(e)) }
  if (e.soloSenzaZargon == true && i.modo == Modo.zargon) return Tenue("Con Zargon al tavolo questa parte non vale.")
  val scelti = vivi.filter { it.id in presi }
  val uno = scelti.firstOrNull()
  val molti = e.chi == Bersagli.stanza || e.chi == Bersagli.tutti

  if (e.t in DI_GRUPPO) return Tasto(descrivi(e), Modifier.fillMaxWidth(), icona = when (e.t) { "mostro" -> "mostro"; "mobile" -> "tesoro"; else -> "evento" }) { g.agisci(Azione.Applica(emptyList(), e, fonte, chiudi = n)) }
  if (e.t == "rivela") { Testo(descrivi(e)); return Tasto("Fatto", icona = "fiducia") { chiudi() } }
  if (e.t == "porta") {
    val m = i.stanze.filterValues { it.stato == StatoStanza.coperta && !it.porta }.keys
    Secco("${descrivi(e)}. Dove porta?")
    return Fila {
      for (k in m) Tasto(nomeStanza(k).removePrefix("la stanza "), piccolo = true) { g.agisci(Azione.CambiaStanza(k) { it.copy(porta = true) }, Azione.FonteChiudi(n)) }
      Tasto(if (m.isEmpty()) "Fatto" else "Altrove", piccolo = true) { chiudi() }
    }
  }
  if (e.t == "errante" || e.t == "schiera") {
    val q = if (e.t == "schiera") vivi.size else e.n ?: 1
    Secco(descrivi(e))
    if (e.t == "errante") Nota("Pescate dagli scarti finché esce un mostro. Se non ce ne sono, nessuno arriva.")
    Fila { Tasto(if (q > 1) "Scegli $q mostri" else "Scegli il mostro", icona = "mostro") { apri = true }; Tasto("Nessuno") { chiudi() } }
    if (apri) PescaMostro(p, fisso = q, subito = true, titolo = "Mostro errante", onFatto = ::chiudi) { apri = false }
    return
  }
  if (e.t == "attacco") {
    Secco(descrivi(e))
    Fila { for (x in if (e.chi == Bersagli.stanza || e.chi == Bersagli.caso || e.chi == Bersagli.scegli) vivi else base) Tasto(x.nome, icona = "attacco", piccolo = true) {
      g.agisci(Azione.ApriDuello(nuovoDuello(Combattente(TipoCombattente.altro, "", e.nome, e.dadi), Combattente(TipoCombattente.eroe, x.id), difesa = e.difesa == true)))
    } }
    return Tasto("Attacchi finiti", icona = "fiducia") { chiudi() }
  }
  if (e.t == "tabella") {
    val m = MOBILIO.trova(e.id) ?: return
    val b = e.bonus?.fisso ?: 0
    Secco(descrivi(e))
    return Tiro("Tira due dadi${if (b != 0) " (+$b)" else ""}", n = 2) { r ->
      val t = minOf(12, r.somma + b)
      val esito = m.esiti?.firstOrNull { t in it.da..it.a }
      aggiungi(*conseguenze("${m.nome}, $t: ${esito?.testo ?: "niente."}", esito?.effetti, chi?.let { listOf(it.id) }))
    }
  }
  if (e.t == "assaggio") return Assaggia(p, e.id.orEmpty(), n, uno)

  Secco(descrivi(e) + if (!molti && uno != null) ": ${uno.nome}" else "")
  e.domanda?.let { Nota(it) }
  if (molti || su == null) Fila {
    for (x in vivi) Tasto(x.nome, volto = x.ritratto, piccolo = true, premuto = x.id in presi) { presi = if (!molti) listOf(x.id) else if (x.id in presi) presi - x.id else presi + x.id }
    if (e.chi == Bersagli.caso) Tasto("A caso", icona = "dado", piccolo = true) { presi = listOf(vivi[(casuale() * vivi.size).toInt()].id) }
  }
  when (e.t) {
    "carta" -> {
      Fila { Tasto("Scrivi la carta", icona = "zaino", acceso = uno != null) { apri = true }; Tasto("Fatto", icona = "fiducia") { chiudi() } }
      if (apri && uno != null) AggiungiOggetto(uno, if (e.mazzo == "artefatti") Scaffale.artefatti else Scaffale.armeria) { apri = false }
    }
    "prova" -> if (uno != null) {
      val b = conBonus(uno, e.bonus)
      Tiro("Prova${if (b != 0) " (+$b)" else ""}") { r ->
        val ok = r.somma + b >= (e.min ?: 5)
        aggiungi(((if (ok) e.ok else e.ko) ?: NOTA).copy(testo = "${e.nome}: ${r.somma}${if (b != 0) " + $b" else ""}, ${if (ok) "riuscito." else "fallito."}", su = listOf(uno.id)))
      }
    }
    "bivio" -> if (uno == null) Tasto("Nessuno") { chiudi() } else Tiro("Tira il dado") { r ->
      val c = if (r.somma >= (e.min ?: 4)) e.sopra else if (r.somma == e.mezzo) null else e.sotto
      aggiungi((c ?: NOTA).copy(testo = "Tiro ${r.somma}${if (c != null) "." else ": nessun effetto."}", su = listOf(uno.id)))
    }
    "scudo", "mente" -> when {
      scelti.size > 1 -> Tasto("Tirate uno per volta", icona = "dado") { aggiungi(*scelti.map { e.copy(chi = null, su = listOf(it.id)) }.toTypedArray()) }
      uno != null -> {
        val q = if (e.t == "scudo") contoDifesa(uno).totale else uno.mp
        Tiro("${uno.nome}: ${dadi(q)}", n = q, singoli = true, combattimento = e.t == "scudo") { r ->
          val ok = if (e.t == "scudo") r.f.count { it == Faccia.bianco } >= (e.serve ?: 1) else 6 in r.v
          aggiungi((if (ok) NOTA else e.ko ?: NOTA).copy(testo = "${uno.nome} ${if (ok) "si salva." else "non si salva."}", su = listOf(uno.id)))
        }
      }
    }
    else -> {
      // Tutto il resto cambia punti, monete, zaino o condizioni degli eroi scelti.
      val nd = quantiDadi(e.dado ?: "1d6")
      Fila {
        if (e.dado != null) Tiro("Tira ${if (nd == 1) "un dado" else "$nd dadi"}", n = nd) { g.agisci(Azione.Applica(presi, e, fonte, it.somma, if (e.ripetibile == true) null else n)) }
        else Tasto("Applica", icona = "fiducia", tinta = Tinta.oro, acceso = scelti.isNotEmpty()) { g.agisci(Azione.Applica(presi, e, fonte, chiudi = n)) }
        Tasto(if (e.ripetibile == true) "Finito" else "Non vale") { chiudi() }
      }
      val evita = e.evita
      val scudi = if (evita == null) emptyList() else vivi.flatMap { x -> carteDi(x).filter { !it.usata && (evita == "qualsiasi" || it.carta.scuola.name == evita) }.map { x to it.carta } }
      if (scudi.isNotEmpty()) Fila {
        Nota("Oppure sacrificate:")
        for ((x, c) in scudi) Tasto(c.nome, nota = x.nome, piccolo = true) { g.agisci(Azione.ScartaMagia(x.id, c.id, fonte), Azione.FonteChiudi(n)) }
      }
    }
  }
}

private fun conseguenze(testo: String, eff: List<Effetto>?, su: List<String>?): Array<Effetto> =
  if (eff.isNullOrEmpty()) arrayOf(NOTA.copy(testo = testo))
  else eff.mapIndexed { k, x -> x.copy(testo = if (k == 0) testo else x.testo, su = if (su != null && x.chi == null) su else x.su) }.toTypedArray()

/** Mangiare, bere, assaggiare: sceglie chi, tira, e le conseguenze finiscono fra le voci. */
@Composable fun Assaggia(p: Partita, id: String, n: Int? = null, chi: Eroe? = null) {
  val a = ASSAGGI[id] ?: return
  val g = LocalNegozio.current
  val vivi = attivi(p)
  var c by remember { mutableStateOf(chi?.id ?: eroeDiTurno(p)?.id ?: vivi.firstOrNull()?.id) }
  val e = vivi.firstOrNull { it.id == c }
  val b = e?.let { a.bonus?.get(classe(it).id) } ?: 0
  val nd = quantiDadi(a.dado)
  Pila(vano = 4) {
    Secco("${a.nome}: chi osa?")
    Fila { for (x in vivi) Tasto(x.nome, volto = x.ritratto, piccolo = true, premuto = c == x.id) { c = x.id } }
    a.bonus?.let { Nota("+1 a ${it.keys.mapNotNull { k -> CLASSI.trova(k)?.nome?.lowercase() }.joinToString(" e ")}. Ognuno può servirsi quante volte vuole.") }
    Fila {
      if (e != null) Tiro("${if (nd == 1) "Tira un dado" else "Tira $nd dadi"}${if (b != 0) " (+$b)" else ""}", n = nd) { r ->
        val t = r.somma + b
        val esito = a.esiti.firstOrNull { t in it.da..it.a }
        g.agisci(Azione.Voci(conseguenze("${e.nome}, $t: ${esito?.testo ?: "niente."}", esito?.effetti, listOf(e.id)).toList(), if (a.ripetibile == true) null else n))
      }
      if (n != null) Tasto(if (a.ripetibile == true) "Basta così" else "Nessuno") { g.agisci(Azione.FonteChiudi(n)) }
    }
  }
}
