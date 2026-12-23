package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

private val COSA = mapOf(Cosa.ad to "attacco", Cosa.dd to "difesa", Cosa.mov to "movimento")
private val DURATE = mapOf(Durata.impresa to "per l'impresa", Durata.attacco to "prossimo attacco", Durata.difesa to "prossima difesa", Durata.ferita to "fino a una ferita")
fun segno(n: Int) = if (n > 0) "+$n" else "−${kotlin.math.abs(n)}"
fun dadi(n: Int) = if (n == 1) "$n dado" else "$n dadi"

/** Condizioni e bonus addosso a un eroe. `tocca`: si possono togliere. */
@Composable fun Stati(e: Eroe, tocca: Boolean = false) {
  if (e.mods.isEmpty() && e.cond.isEmpty() && e.mp > 0) return
  val g = LocalNegozio.current
  Fila {
    if (e.mp <= 0) Gettone("Mente a zero", bene = false)
    for (c in e.cond) Gettone(c.nome, bene = false, onTogli = if (tocca) ({ g.agisci(Azione.CondizioneVia(e.id, c.id)) }) else null)
    for (m in e.mods) Gettone("${segno(m.v)} ${COSA[m.cosa]}${if (tocca) ", ${DURATE[m.durata]}" else ""}", bene = m.v > 0, onTogli = if (tocca) ({ g.agisci(Azione.ModVia(e.id, m.id)) }) else null)
  }
}

/* ---------- La compagnia ---------- */

/** Un eroe in un riquadro: ritratto, nome e, sotto, ciò che serve a chi guarda. */
@Composable fun RiquadroEroe(e: Eroe, tocca: Boolean, pedina: Boolean, onClick: () -> Unit, sotto: @Composable () -> Unit) {
  val f = LocalForma.current
  val giu = e.stato == StatoEroe.caduto || e.stato == StatoEroe.ritirato
  val colNome = when { tocca -> Vga.oro[14]; giu -> Vga.ferro[8]; else -> Vga.osso[13] }
  val m = Modifier.tocco(etichetta = "Apri la scheda", onClick = onClick).cornice(if (tocca) "incavo-oro" else "incavo").padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 5.dp)
  val volto: @Composable () -> Unit = { Box { Disegno("ritratti/${e.ritratto}-40", Modifier.velo(giu), fondo = "nicchia-40"); if (pedina) Pedina(e.giocatore) } }
  when {
    f.largo -> Row(m.fillMaxWidth(), vano(4)) { volto(); Column(Modifier.weight(1f), vano(2)) { Testo(e.nome, stile = Stili.secco, colore = colNome, righe = 1); sotto() } }
    f.basso -> Row(m, alCentro(4), CentroV) { Testo(e.nome, Modifier.weight(1f, fill = false), Stili.fitto, colNome, 1); sotto() }
    else -> Column(m, vano(2), CentroO) { volto(); Testo(e.nome, Modifier.padding(top = 1.dp), Stili.fitto, colNome, 1); sotto() }
  }
}
/** I riquadri degli eroi, secondo lo spazio. */
@Composable fun FilaEroi(quanti: Int, inColonna: Boolean, contenuto: @Composable () -> Unit) {
  val f = LocalForma.current
  when {
    f.largo && inColonna -> Colonne(colonne = 1, vano = 4, contenuto = contenuto)
    f.largo -> Colonne(minimo = 90, vano = 4, contenuto = contenuto)
    else -> Colonne(colonne = if (quanti >= 5) 3 else quanti.coerceAtLeast(1), massimo = if (f.basso) 0 else 58, vano = 4, contenuto = contenuto)
  }
}
@Composable private fun Puntini(cuore: Boolean, n: Int) = Row(horizontalArrangement = vano(1), verticalAlignment = CentroV) {
  Disegno("segni/${if (cuore) "cuore" else "goccia"}-pieno"); Secco("$n", colore = if (cuore) Vga.rosso[12] else Vga.blu[12])
}

@Composable fun Compagnia(p: Partita) {
  var apri by remember { mutableStateOf<String?>(null) }
  val i = p.impresa
  val t = eroeDiTurno(p)
  val lista = i?.ordine?.mapNotNull { id -> p.eroi.firstOrNull { it.id == id } } ?: p.eroi
  val largo = LocalForma.current.largo
  FilaEroi(lista.size, inColonna = true) {
    for (e in lista) RiquadroEroe(e, tocca = t?.id == e.id && i?.fase == Fase.eroe, pedina = true, onClick = { apri = e.id }) {
      if (e.stato == StatoEroe.caduto) Riga { Disegno("icone/caduto"); Tenue("Caduto") }
      else if (largo) { Segni(true, e.bp, e.bpMax, perRiga = 5); Segni(false, e.mp, e.mpMax, perRiga = 5) }
      else Riga { Puntini(true, e.bp); Puntini(false, e.mp) }
    }
  }
  apri?.let { SchedaEroe(p, it, onChiudi = { apri = null }) }
}

/* ---------- La scheda ---------- */

enum class Pagina { stato, zaino, magie, abilita }

@Composable fun SchedaEroe(p: Partita, id: String, primo: Pagina = Pagina.stato, onChiudi: () -> Unit) {
  val e = p.eroi.firstOrNull { it.id == id } ?: return
  val g = LocalNegozio.current
  var pag by remember { mutableStateOf(primo) }
  fun cambia(v: (Eroe) -> Eroe) = g.agisci(Azione.CambiaEroe(id, v = v))
  Foglio(e.nome, "corpo", onChiudi) {
    Scelta("Pagina", pag, listOfNotNull(Opzione(Pagina.stato, "Stato"), Opzione(Pagina.zaino, "Zaino"), if (e.magie.isNotEmpty()) Opzione(Pagina.magie, "Magie") else null, Opzione(Pagina.abilita, "Abilità")), muto = true) { pag = it }
    when (pag) {
      Pagina.stato -> {
        val w = arma(e)
        Row(Modifier.fillMaxWidth(), vano(5)) {
          Disegno("ritratti/${e.ritratto}-40", fondo = "nicchia-40")
          Column(Modifier.weight(1f), vano(4)) {
            Tenue("${classe(e).nome}${if (e.titolo.isNotEmpty()) ", ${e.titolo}" else ""}. Attacca con ${if (w != null) "${w.nome.lowercase()} (${dadi(w.dadi ?: 1)})" else "le mani (1 dado)"}, si difende con ${contoDifesa(e).totale}.")
            Stati(e, tocca = true)
          }
        }
        Passo("Corpo, su ${e.bpMax}", e.bp, max = e.bpMax, icona = "corpo") { v -> cambia { it.copy(bp = v) } }
        Passo("Mente, su ${e.mpMax}", e.mp, max = e.mpMax, icona = "mente") { v -> cambia { it.copy(mp = v) } }
        Monete(e)
        Campo("Note", e.note, righe = 2) { v -> cambia { it.copy(note = v) } }
        Piega("Correggi la scheda") {
          Campo("Nome", e.nome) { v -> cambia { it.copy(nome = v.trim().ifEmpty { it.nome }) } }
          Passo("Corpo massimo", e.bpMax, 1, 20) { v -> cambia { it.copy(bpMax = v) } }
          Passo("Mente massima", e.mpMax, 1, 20) { v -> cambia { it.copy(mpMax = v) } }
          Passo("Dadi difesa di base", e.dd, max = 9) { v -> cambia { it.copy(dd = v) } }
          Passo("Fama", e.fama, max = 9) { v -> cambia { it.copy(fama = v) } }
          if (e.stato == StatoEroe.caduto) Tasto("Riporta in gioco", icona = "corpo") { cambia { it.copy(stato = StatoEroe.attivo, eredita = false, bp = 1) } }
        }
      }
      Pagina.zaino -> Zaino(p, e)
      Pagina.magie -> Column { carteDi(e).forEachIndexed { n, (carta, usata) ->
        VoceElenco(n == 0, destra = { Tasto(if (usata) "Usata" else "Pronta", piccolo = true, premuto = usata) { cambia { x -> x.copy(magie = x.magie.map { if (it.id == carta.id) it.copy(usata = !usata) else it }) } } }) {
          Riga { Disegno("icone/${carta.scuola.name}"); Secco(carta.nome) }
          Tenue(carta.nota)
        }
      } }
      Pagina.abilita -> {
        if (e.abilita.isEmpty()) Tenue("Nessuna abilità. Si imparano in città con le monete, dal mazzo Abilità Eroiche.")
        Column { e.abilita.forEachIndexed { n, a ->
          val unaVolta = ABILITA.trova(a.id)?.unaVolta == true
          VoceElenco(n == 0, destra = if (unaVolta) ({ Tasto(if (a.usata) "Usata" else "Pronta", piccolo = true, premuto = a.usata) { cambia { x -> x.copy(abilita = x.abilita.map { if (it === a) it.copy(usata = !a.usata) else it }) } } }) else null) { Secco(a.nome); Tenue(a.nota) }
        } }
      }
    }
  }
}

fun cifre(s: String, quante: Int = 6) = s.filter { it in '0'..'9' }.take(quante)

@Composable fun Monete(e: Eroe) {
  val g = LocalNegozio.current
  var v by remember { mutableStateOf("") }
  val n = v.toIntOrNull() ?: 0
  fun fai(s: Int) { g.agisci(Azione.CambiaEroe(e.id) { it.copy(oro = maxOf(0, it.oro + s * n)) }); v = "" }
  Riga(Modifier.fillMaxWidth()) {
    Disegno("icone/moneta"); Secco("${e.oro} monete", Modifier.weight(1f))
    Scrittura(v, { v = cifre(it) }, Modifier.width(60.dp), segnaposto = "Quante", numero = true)
    Tasto("+", piccolo = true, acceso = n > 0, titolo = "Aggiungi le monete", stile = Stili.voce) { fai(1) }
    Tasto("−", piccolo = true, acceso = n > 0, titolo = "Togli le monete", stile = Stili.voce) { fai(-1) }
  }
}

@Composable fun Zaino(p: Partita, e: Eroe) {
  val g = LocalNegozio.current
  var aggiungi by remember { mutableStateOf(false) }
  var passa by remember { mutableStateOf<Oggetto?>(null) }
  Column { e.zaino.forEachIndexed { n, o ->
    VoceElenco(n == 0, destra = {
      if ((o.tipo == TipoOggetto.arma || o.tipo == TipoOggetto.armatura) && !vietatoA(o, e)) Tasto(if (o.usato) "In uso" else "Usa", piccolo = true, premuto = o.usato) { g.agisci(Azione.Impugna(e.id, o.id)) }
      if (o.tipo == TipoOggetto.pozione && p.impresa != null) Bevi(e, o)
      Tasto(icona = "zaino", piccolo = true, titolo = "Passa o lascia ${o.nome}") { passa = o }
    }) {
      Secco(o.nome)
      descriviOggetto(o).takeIf { it.isNotEmpty() }?.let { Tenue(it) }
      if (vietatoA(o, e)) Tenue("${e.nome} non può usarlo, ma può passarlo.")
    }
  } }
  if (e.zaino.isEmpty()) Tenue("Zaino vuoto.")
  Tasto("Aggiungi un oggetto", icona = "piu") { aggiungi = true }
  if (aggiungi) AggiungiOggetto(e, onChiudi = { aggiungi = false })
  passa?.let { o ->
    Foglio(o.nome, "zaino", { passa = null }) {
      Testo("Si passa a un eroe vicino.")
      Azioni { for (x in p.eroi) if (x.id != e.id && x.stato != StatoEroe.caduto && x.stato != StatoEroe.ritirato) Tasto(x.nome, volto = x.ritratto, aSinistra = true) { g.agisci(Azione.Passa(e.id, x.id, o.id)); passa = null } }
      Tasto("Lascialo per sempre", tinta = Tinta.rosso) { g.agisci(Azione.Togli(e.id, o.id)); passa = null }
    }
  }
}

@Composable fun Bevi(e: Eroe, o: Oggetto) {
  val g = LocalNegozio.current
  if (o.effetti?.any { it.dado != null } == true) Tiro("Bevi", icona = "pozione") { g.agisci(Azione.Bevi(e.id, o.id, it.somma)) }
  else Tasto("Bevi", icona = "pozione", piccolo = true) { g.agisci(Azione.Bevi(e.id, o.id)) }
}

/* ---------- Incantesimi e abilità ---------- */

/** Scelta e lancio di un incantesimo, con i dadi di resistenza del mostro. */
@Composable fun Magie(p: Partita, e: Eroe, soloCure: Boolean = false, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  var carta by remember { mutableStateOf<String?>(null) }
  var b by remember { mutableStateOf<String?>(null) }
  val c = carteDi(e).firstOrNull { it.carta.id == carta }?.carta
  val mostri = p.impresa?.mostri.orEmpty()
  val m = mostri.firstOrNull { it.id == b }
  fun lancia(chi: String?, dadi: List<Int> = emptyList()) { carta?.let { g.agisci(Azione.Lancia(e.id, it, chi, dadi)) }; onChiudi() }
  Foglio(c?.nome ?: "Incantesimi di ${e.nome}", c?.scuola?.name ?: "libro", onChiudi) {
    if (c == null) Column { carteDi(e).filter { !soloCure || it.carta.tipo == "cura" }.forEachIndexed { n, (x, usata) ->
      VoceElenco(n == 0, destra = { Tasto(if (usata) "Usato" else "Lancia", piccolo = true, tinta = if (usata) Tinta.base else Tinta.oro, acceso = !usata) { carta = x.id } }) { Riga { Disegno("icone/${x.scuola.name}"); Secco(x.nome) }; Tenue(x.nota) }
    } }
    else if (m == null) {
      Testo(c.nota)
      Secco(if (c.bersaglio == "mostro") "Su quale mostro?" else "Su quale eroe?")
      Azioni {
        if (c.bersaglio == "eroe") for (x in p.eroi) { if (x.stato == StatoEroe.attivo || (x.stato == StatoEroe.morente && c.tipo == "cura")) Tasto(x.nome, volto = x.ritratto, nota = "Corpo ${x.bp}/${x.bpMax}", aSinistra = true) { lancia(x.id) } }
        else for (x in mostri) Tasto(x.nome, volto = ritrattoMostro(x), nota = if (c.tipo == "sonno") (if (x.mp > 0) "Mente ${x.mp}" else "Senza Mente: immune") else "Corpo ${x.bp}/${x.bpMax}", acceso = c.tipo != "sonno" || x.mp > 0, aSinistra = true) {
          if (c.tipo == "danno" || c.tipo == "sonno") b = x.id else lancia(x.id)
        }
      }
      if (c.bersaglio == "mostro" && mostri.isEmpty()) Tenue("Nessun mostro in campo.")
      if (c.tipo == "nota" || c.tipo == "salta") Tasto("Lancia senza bersaglio") { lancia(null) }
      Tasto("Un altro incantesimo", icona = "annulla") { carta = null }
    } else {
      val nd = when (c.tipo) { "sonno" -> m.mp; "danno" -> c.dadi ?: 0; else -> 0 }
      Testo("${m.nome} prova a resistere: ${if (c.tipo == "sonno") "si salva con almeno un 6." else "ogni 5 o 6 toglie una ferita."}")
      Tiro("${m.nome}: tira ${dadi(nd)}", n = nd, singoli = true, largo = true) { lancia(m.id, it.v) }
    }
  }
}

/** Abilità da usare nel turno: segna l'uso e applica l'effetto a chi scegliete. */
@Composable fun UsaAbilita(p: Partita, e: Eroe, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  var chi by remember { mutableStateOf<String?>(null) }
  fun usa(id: String, su: String) {
    val d = ABILITA.trova(id) ?: return
    g.agisci(Azione.AbilitaUsa(e.id, id), *d.effetti.orEmpty().map { Azione.Applica(listOf(if (it.chi == Bersagli.scegli) su else e.id), it, d.nome) }.toTypedArray())
    onChiudi()
  }
  Foglio("Abilità di ${e.nome}", "abilita", onChiudi) {
    Column { e.abilita.mapNotNull { a -> ABILITA.trova(a.id)?.let { a to it } }.forEachIndexed { n, (a, d) ->
      VoceElenco(n == 0, destra = {
        if (d.unaVolta == true) Tasto(if (a.usata) "Usata" else "Usa", piccolo = true, tinta = if (a.usata) Tinta.base else Tinta.oro, acceso = !a.usata) { if (d.effetti?.any { it.chi == Bersagli.scegli } == true) chi = a.id else usa(a.id, e.id) }
        else Tenue("Sempre attiva")
      }) { Secco(a.nome); Tenue(a.nota); d.effetti?.let { Tenue(it.joinToString(". ", transform = ::descrivi)) } }
    } }
    chi?.let { quale ->
      Secco("Per chi?")
      Azioni { for (x in p.eroi) if (vivo(x)) Tasto(x.nome, volto = x.ritratto, aSinistra = true) { usa(quale, x.id) } }
    }
  }
}
