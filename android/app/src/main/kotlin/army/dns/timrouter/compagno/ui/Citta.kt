package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

private enum class Bottega(val nome: String) { armeria("Armeria"), abilita("Abilità"), emporio("Emporio"), zaino("Zaino") }

@Composable fun InCitta(p: Partita) {
  val g = LocalNegozio.current
  val vivi = inGioco(p)
  var id by remember { mutableStateOf(vivi.firstOrNull()?.id) }
  var b by remember { mutableStateOf(Bottega.armeria) }
  val e = vivi.firstOrNull { it.id == id } ?: vivi.firstOrNull()
  val c = p.campagna
  val ultima = p.cronaca.lastOrNull()
  val finita = c != null && c.fatte >= c.totale
  Pergamena {
    Capo("icone/citta", grande = false) {
      Titolo1("In città")
      Testo((if (ultima != null) "${ultima.titolo}: ${when (ultima.esito) { EsitoImpresa.successo -> "compiuta"; EsitoImpresa.fallita -> "fallita"; EsitoImpresa.ritirata -> "abbandonata" }} in ${ultima.round} round. " else "") + "Punti e incantesimi sono tornati al massimo.")
    }
    if (c != null) Testo(
      (if (finita) "La campagna contro ${minuscolo(c.signore.nome)} è compiuta." else "Campagna contro ${minuscolo(c.signore.nome)}: ${c.fatte} ${if (c.fatte == 1) "impresa compiuta" else "imprese compiute"} su ${c.totale}.") +
        if (c.ritorni > 0) " È già tornato ${c.ritorni} ${if (c.ritorni == 1) "volta" else "volte"}: +${c.ritorni} Corpo." else "",
    )
    Fila {
      if (c != null && finita) {
        val aperta = c.caccia == Caccia.aperta
        if (aperta) Tasto("Caccia ${aChi(c.signore.nome)}", icona = "mostro", tinta = Tinta.oro) { g.agisci(Azione.Prepara(TipoBozza.caccia)) }
        Tasto("Nuova campagna", icona = "campagna", tinta = if (aperta) Tinta.base else Tinta.oro) { g.agisci(Azione.Prepara(TipoBozza.campagna)) }
      } else Tasto("Prossima impresa", icona = "porta", tinta = Tinta.oro) { g.agisci(Azione.Prepara(if (c != null) TipoBozza.prossima else TipoBozza.singola)) }
      if (c == null) Tasto("Comincia una campagna", icona = "campagna") { g.agisci(Azione.Prepara(TipoBozza.campagna)) }
    }
    for (x in vivi) if (x.fama >= 7 && x.stato == StatoEroe.attivo) Avviso(bene = true, icona = "fama") {
      Testo("${x.nome} ha 7 Fama: si ritira con tutti gli onori, e artefatti e tesori vanno nelle sue sale.${if (c?.caccia == Caccia.aperta) " Può restare solo per la caccia al Signore di questa campagna." else ""}")
      Tasto("${x.nome} si ritira") { g.agisci(Azione.Ritira(x.id)) }
    }
    for (x in vivi) if (x.stato == StatoEroe.caduto) Avviso(icona = "caduto") {
      Testo("${x.nome} è caduto. Oro ed equipaggiamento sono andati a chi li ha raccolti; le abilità sono perdute.")
      Fila { Tasto("Nuovo ${classe(x).nome.lowercase()}") { g.agisci(Azione.Rimpiazza(x.id, false)) }; Tasto("Torna in vita") { g.agisci(Azione.Rimpiazza(x.id, true)) } }
    }
  }

  FilaEroi(vivi.size, inColonna = false) { for (x in vivi) RiquadroEroe(x, tocca = e?.id == x.id, pedina = false, onClick = { id = x.id }) { Riga { Disegno("icone/moneta"); Testo("${x.oro}") } } }

  if (e != null && e.stato == StatoEroe.attivo) Pannello(e.nome, "moneta", vano = 7, extra = { Secco("${e.oro} monete", colore = Vga.oro[13]) }) {
    Scelta("Bottega", b, Bottega.entries.map { Opzione(it, it.nome) }, muto = true) { b = it }
    key(e.id) {
      when (b) {
        Bottega.armeria -> Armeria(e)
        Bottega.abilita -> Maestri(e)
        Bottega.emporio -> EmporioArcano(p, e)
        Bottega.zaino -> {
          Fila { Segni(true, e.bp, e.bpMax); Segni(false, e.mp, e.mpMax) }
          Tenue("Fama ${e.fama}. ${e.stat.imprese} ${if (e.stat.imprese == 1) "impresa" else "imprese"}, ${e.stat.uccisioni} ${if (e.stat.uccisioni == 1) "mostro abbattuto" else "mostri abbattuti"}.")
          Monete(e)
          Zaino(p, e)
          if (classe(e).scuole > 0) Tenue("Incantesimi: ${e.scuole.joinToString { s -> SCUOLE.first { it.id == s }.nome.lowercase() }}. Si cambiano preparando la prossima impresa.")
        }
      }
    }
  }
}

@Composable private fun Armeria(e: Eroe) {
  val g = LocalNegozio.current
  Column { ARMERIA.filter { (it.costo ?: 0) > 0 }.forEachIndexed { n, o ->
    val costo = o.costo ?: 0
    VoceElenco(n == 0, destra = { Tasto("$costo", piccolo = true, tinta = if (e.oro >= costo && !vietatoA(o, e)) Tinta.oro else Tinta.base, acceso = e.oro >= costo, titolo = "Compra ${o.nome} per $costo monete") { g.agisci(Azione.Compra(e.id, o, costo)) } }) {
      Secco(o.nome); Tenue(descriviOggetto(o))
      if (vietatoA(o, e)) Tenue("${e.nome} non può usarlo.")
      if (o.confermare == true) Tenue("Prezzo da controllare sulla vostra carta.")
    }
  } }
  val daVendere = e.zaino.filter { (it.valore ?: 0) > 0 && !it.eArtefatto }
  if (daVendere.isNotEmpty()) {
    Titolo3("Da vendere")
    Column { daVendere.forEachIndexed { n, o ->
      VoceElenco(n == 0, destra = { Tasto("Vendi a ${o.valore}", piccolo = true) { g.agisci(Azione.Vendi(e.id, o.id, o.valore ?: 0)) } }) { Secco(o.nome); Tenue(if (o.tipo == TipoOggetto.tesoro) "Vale il prezzo pieno" else "Metà del prezzo") }
    } }
  }
}

@Composable private fun Maestri(e: Eroe) {
  val g = LocalNegozio.current
  var cat by remember { mutableStateOf(Categoria.avventura) }
  var mano by remember { mutableStateOf(false) }
  val costo = costoAbilita(e)
  val gratis = e.tomi > 0
  val frena = !gratis && e.imparato == true
  Testo(when {
    gratis -> "${e.nome} ha ${if (e.tomi == 1) "un'abilità gratis" else "${e.tomi} abilità gratis"}."
    e.imparato == true -> "${e.nome} ha già imparato qualcosa in questa sosta: se ne riparla dopo la prossima impresa."
    costo == null -> "${e.nome} conosce già tre abilità."
    else -> "La prossima abilità costa $costo monete. Una per sosta, tre in tutto, due per categoria."
  })
  if (e.abilita.isNotEmpty()) Column { e.abilita.forEachIndexed { n, a -> VoceElenco(n == 0, destra = { Tasto("Dimentica", piccolo = true) { g.agisci(Azione.Dimentica(e.id, a.id)) } }) { Secco(a.nome); Tenue(a.nota) } } }
  Scelta("Categoria", cat, Categoria.entries.map { Opzione(it, it.nome) }, muto = true) { cat = it }
  Column { ABILITA.filter { a -> a.cat == cat && e.abilita.none { it.id == a.id } }.forEachIndexed { n, a ->
    val no = ostacoli(e, a)
    val si = no.isEmpty() && !frena && (gratis || (costo != null && e.oro >= costo))
    VoceElenco(n == 0, destra = { Tasto(if (gratis) "Gratis" else "${costo ?: "Impara"}", piccolo = true, tinta = if (si) Tinta.oro else Tinta.base, acceso = si, titolo = "Impara ${a.nome}") { g.agisci(Azione.Impara(e.id, a.id, a.nome, a.nota, if (gratis) 0 else costo ?: 0, gratis)) } }) {
      Secco(a.nome); Tenue(a.nota); if (no.isNotEmpty()) Tenue("${no.joinToString(". ")}.")
    }
  } }
  Tasto("Un'abilità che non è in elenco", icona = "piu") { mano = true }
  if (mano) AbilitaAMano(e, if (gratis) 0 else costo ?: 0, gratis) { mano = false }
}

@Composable private fun AbilitaAMano(e: Eroe, prezzo: Int, tomo: Boolean, onChiudi: () -> Unit) {
  val g = LocalNegozio.current
  var nome by remember { mutableStateOf("") }
  var nota by remember { mutableStateOf("") }
  Foglio("Abilità scritta a mano", "abilita", onChiudi) {
    Campo("Nome", nome) { nome = it }
    Campo("Che cosa fa", nota, righe = 3) { nota = it }
    Tasto(if (prezzo > 0) "Impara per $prezzo" else "Impara", tinta = Tinta.oro, acceso = nome.isNotBlank() && e.oro >= prezzo) {
      g.agisci(Azione.Impara(e.id, "mia-${nome.trim().lowercase()}", nome.trim(), nota, prezzo, tomo)); onChiudi()
    }
  }
}

private val VETRINA = Oggetto("carta", "", TipoOggetto.artefatto, nota = "", artefatto = true)
@Composable private fun EmporioArcano(p: Partita, e: Eroe) {
  val g = LocalNegozio.current
  val (compra, vende) = CAMPAGNA.emporio
  var x by remember { mutableStateOf(VETRINA) }
  val pezzi = p.emporio
  Testo("La strega dell'Emporio Arcano espone tanti artefatti quanti ne dice un dado: ognuno costa $compra monete. Ricompra i vostri a $vende.")
  if (pezzi == null) Tiro("Quanti artefatti ha oggi?") { g.agisci(Azione.Emporio(it.somma)) }
  else Secco(if (pezzi > 0) "In vetrina ${if (pezzi == 1) "resta un artefatto" else "ci sono $pezzi artefatti"}: pescateli dal mazzo." else "Vetrina vuota fino alla prossima sosta.")
  if (pezzi != null && pezzi > 0) {
    Campo("Artefatto scelto", x.nome, segnaposto = "Nome sulla carta") { v -> x = ARTEFATTI.firstOrNull { it.nome.equals(v.trim(), ignoreCase = true) } ?: x.copy(nome = v) }
    Campo("Che cosa fa", x.nota.orEmpty(), righe = 2) { v -> x = x.copy(nota = v) }
    Tasto("Compra per $compra", icona = "artefatto", tinta = Tinta.oro, acceso = x.nome.isNotBlank() && e.oro >= compra) { g.agisci(Azione.Compra(e.id, x.copy(costo = null, artefatto = true), compra), Azione.Emporio(pezzi - 1)); x = VETRINA }
    if (e.oro < compra) Tenue("A ${e.nome} mancano ${compra - e.oro} monete.")
  }
  val suoi = e.zaino.filter { it.eArtefatto }
  if (suoi.isNotEmpty()) Column { suoi.forEachIndexed { n, o -> VoceElenco(n == 0, destra = { Tasto("Vendi a $vende", piccolo = true) { g.agisci(Azione.Vendi(e.id, o.id, vende)) } }) { Secco(o.nome); o.nota?.let { Tenue(it) } } } }
  Tenue("Attenzione: con due o più artefatti nel gruppo, la prima ferita di ogni impresa può richiamare il Cacciatore Astrale.")
}
