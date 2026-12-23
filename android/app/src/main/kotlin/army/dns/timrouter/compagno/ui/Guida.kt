package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** Che cosa fare adesso: una cosa per volta, la più urgente. */
@Composable fun Guida(p: Partita) {
  val i = p.impresa ?: return
  if (i.epilogo != null) return FineImpresa(p)
  i.duello?.let { return Combattimento(p, it) }
  val a = avvisi(p)
  if (a.isNotEmpty()) return Urgente(p, a.first(), a.size - 1)
  when (val pr = i.procedura) {
    is Procedura.ApriStanza -> ApriStanza(p, pr)
    is Procedura.ApriCorridoio -> ApriCorridoio(p, pr)
    is Procedura.CercaMobile -> CercaNelMobile(p, pr)
    is Procedura.PescaEvento -> EventoPescato(p, pr)
    null -> if (i.fase == Fase.mostri) FaseMostri(p) else Turno(p)
  }
}

/* ---------- Cose che non possono aspettare ---------- */

@Composable private fun Urgente(p: Partita, a: Avviso, altri: Int) {
  val g = LocalNegozio.current
  var magie by remember { mutableStateOf(false) }
  val vivi = attivi(p)
  Pergamena(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
    when (a) {
      is Avviso.Morente -> {
        val e = a.eroe
        val pozioni = e.zaino.filter { o -> o.tipo == TipoOggetto.pozione && o.effetti?.any { it.t == "bp" || it.t == "tutto" } == true }
        val cure = e.magie.any { !it.usata && "guarigione" in it.id }
        Capo("ritratti/${e.ritratto}") { Titolo1(e.nome); Testo("È a zero Corpo. ${if (pozioni.isNotEmpty() || cure) "Può salvarsi subito, con ciò che ha addosso." else "Non ha pozioni né cure proprie: cade."}") }
        for (o in pozioni) Riga(Modifier.fillMaxWidth()) { Secco(o.nome, Modifier.weight(1f)); Bevi(e, o) }
        if (cure) Tasto("Lancia una cura su di sé", icona = "libro") { magie = true }
        Tasto("${e.nome} è caduto", Modifier.fillMaxWidth(), icona = "caduto", tinta = Tinta.rosso) { g.agisci(Azione.Cade(e.id)) }
        Filo("Si salva in un altro modo, con 1 Corpo") { g.agisci(Azione.CambiaEroe(e.id, "salvato") { it.copy(bp = 1, stato = StatoEroe.attivo) }) }
        if (magie) Magie(p, e, soloCure = true) { magie = false }
      }
      is Avviso.Eredita -> {
        val e = a.eroe
        Titolo2("Chi raccoglie le cose di ${e.nome}?")
        Testo("${(e.zaino.map { it.nome.lowercase() } + if (e.oro > 0) listOf("${e.oro} monete") else emptyList()).joinToString()}. Le può prendere un eroe nella stessa stanza o nello stesso corridoio; altrimenti vanno perse.")
        Azioni { for (x in vivi) Tasto(x.nome, volto = x.ritratto, aSinistra = true) { g.agisci(Azione.Eredita(e.id, x.id)) } }
        Tasto("Nessuno, sono perdute") { g.agisci(Azione.Eredita(e.id, null)) }
      }
      is Avviso.Astrale -> {
        val n = artefattiInGioco(p)
        Capo("ritratti/astrale") { Titolo2("Il Cacciatore Astrale fiuta la magia"); Testo("Prima ferita dell'impresa, e avete $n artefatti. Due dadi: con $n o meno arriva.") }
        Tiro("Tira 2 dadi", n = 2, largo = true) { g.agisci(Azione.TiroAstrale(it.somma)) }
        Nota("Se arriva, sta accanto a chi ha più artefatti e attacca subito. I suoi teschi non parati distruggono artefatti, non Corpo.")
      }
      is Avviso.Bottino -> {
        val n = quantiDadi(a.dado)
        Titolo2("Bottino di ${a.eroe.nome}")
        Testo("${a.fonte} aveva con sé delle monete.")
        Tiro("Tira ${dadi(n)}", n = n, largo = true) { g.agisci(Azione.RiscuotiBottino(a.id, it.somma)) }
      }
      is Avviso.Subito -> {
        val m = a.mostro
        Capo("ritratti/${ritrattoMostro(m)}") { Titolo2("${m.nome} attacca subito!"); ValoriMostro(p, m) }
        Tasto("Attacca", Modifier.fillMaxWidth(), icona = "attacco", tinta = Tinta.oro) { g.agisci(Azione.ApriDuello(nuovoDuello(mostroIn(m), vivi.singleOrNull()?.let(::eroeIn)))) }
        Tasto("Non può raggiungere nessuno") { g.agisci(Azione.CambiaMostro(m.id) { it.copy(subito = false) }) }
      }
    }
    if (altri > 0) Nota("Poi ${if (altri == 1) "c'è un'altra cosa" else "ci sono altre $altri cose"} da sbrigare.")
  }
}

/* ---------- Turno di un eroe ---------- */

private fun chiViene(p: Partita): String {
  val i = p.impresa!!
  if (i.turno == dopoChi(p) && i.fase == Fase.eroe) { if (i.mostri.isNotEmpty()) return "i mostri"; if (i.moduli.eventi) return "il tiro eventi" }
  for (k in 1..i.ordine.size) { val id = i.ordine[(i.turno + k) % i.ordine.size]; val e = p.eroi.firstOrNull { it.id == id }; if (e != null && vivo(e)) return e.nome }
  return "nessuno"
}

/** Un passo del turno: il segno, il titolo e che cosa si può fare. */
@Composable private fun Tappa(icona: String, titolo: String, fatta: Boolean = false, azioni: (@Composable () -> Unit)? = null, contenuto: (@Composable ColumnScope.() -> Unit)? = null) {
  val largo = LocalForma.current.largo
  Column(Modifier.fillMaxWidth().rigo(true).padding(top = 6.dp), vano(3)) {
    Riga(vano = 5) { Disegno("icone/${if (fatta) "fiducia" else icona}"); Titolo3(titolo, barrato = fatta) }
    if (contenuto != null) Column(Modifier.padding(start = 21.dp), vano(3), content = contenuto)
    if (azioni != null) Azioni(if (largo) Modifier.padding(start = 21.dp) else Modifier, azioni)
  }
}

private enum class Apri { magie, tesoro, mobile, segreta, trappola, abilita, zaino }

@Composable private fun Turno(p: Partita) {
  val i = p.impresa ?: return
  val e = eroeDiTurno(p) ?: return
  val g = LocalNegozio.current
  var apri by remember { mutableStateOf<Apri?>(null) }
  val chiudi = { apri = null }
  val mov = contoMovimento(p, e)
  val blocco = e.cond.firstOrNull { CONDIZIONI[it.id]?.let { c -> c.danno != null || c.scudo } == true }
  val infinito = i.modo != Modo.libretto
  val fermo = i.mov == Movimento.fatto

  if (blocco != null && !(i.azione && fermo)) {
    val c = CONDIZIONI.getValue(blocco.id)
    return Pergamena {
      Capo("ritratti/${e.ritratto}") { Titolo1(e.nome); Titolo2(c.nome) }
      Testo(c.testo)
      Tiro("Tira il dado", combattimento = c.scudo, largo = true) { r -> g.agisci(Azione.TiroCondizione(e.id, blocco.id, if (c.scudo) 0 else r.somma, if (c.scudo) r.f.first() else null)) }
      Filo("Un compagno lo ha liberato") { g.agisci(Azione.CondizioneVia(e.id, blocco.id)) }
    }
  }
  Pergamena {
    Capo("ritratti/${e.ritratto}") {
      Titolo1(e.nome)
      Fila {
        for (cuore in listOf(true, false)) Box(Modifier.cornice("incavo").padding(horizontal = 6.dp, vertical = 4.dp)) { Segni(cuore, if (cuore) e.bp else e.mp, if (cuore) e.bpMax else e.mpMax) }
      }
      Stati(e)
    }
    if (e.cond.any { it.id == "dominato" }) Avviso(icona = "mostro") { Testo(CONDIZIONI.getValue("dominato").testo) }
    if (bloccati(i) && i.mostri.isEmpty() && infinito && p.opzioni.mappa) Avviso(icona = "cerca") { Testo("Nessuna porta nota porta avanti: chi cerca porte segrete ne trova di sicuro una.") }

    Tappa("passi", "Movimento", fermo) {
      when (i.mov) {
        Movimento.daFare -> if (mov.sicuro) {
          Tasto("Muove di ${mov.dadi * 4 + mov.bonus} caselle", icona = "passi", tinta = Tinta.oro) { g.agisci(Azione.MovTira(List(mov.dadi) { 4 })) }
          Nota(mov.nota)
        } else {
          Tiro("Tira ${dadi(mov.dadi)}${if (mov.bonus != 0) " (${segno(mov.bonus)})" else ""}", n = mov.dadi, icona = "passi") { g.agisci(Azione.MovTira(it.v)) }
          if (mov.voci.size > 1) Nota(mov.voci.drop(1).joinToString { "${it.nome} ${segno(it.v)}" })
        }
        Movimento.inCorso -> {
          Fila(vano = 5) {
            Testo("${i.residuo}", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Stili.gotico, Vga.sangue)
            Row(horizontalArrangement = vano(4)) { for (n in 1..3) Tasto("−$n", piccolo = true, acceso = i.residuo >= n, titolo = "Togli $n") { g.agisci(Azione.MovPassi(-n)) } }
            Tasto("Si ferma qui") { g.agisci(Azione.MovFine) }
          }
          if (i.tiroMov.isNotEmpty() && !mov.sicuro && i.tiroMov.all { it <= 6 }) Numeri(i.tiroMov)
        }
        Movimento.fatto -> {}
      }
    }

    if (i.azione) Tappa("azione", if (i.doppio) "Azione, con due attacchi" else "Un'azione", true) {
      if (i.mostri.isNotEmpty()) Filo("Attacca ancora, per un'abilità o un artefatto") { g.agisci(Azione.ApriDuello(nuovoDuello(eroeIn(e)))) }
    } else Tappa("azione", if (i.doppio) "Azione, con due attacchi" else "Un'azione", azioni = {
      val w = arma(e)
      val pronte = e.magie.count { !it.usata }
      Tasto("Attacca", icona = "attacco", nota = "${w?.nome ?: "A mani nude"}, ${dadi(contoAttacco(p, e, w).totale)}", tinta = if (i.mostri.isNotEmpty()) Tinta.oro else Tinta.base, acceso = i.mostri.isNotEmpty(), aSinistra = true) {
        g.agisci(Azione.ApriDuello(nuovoDuello(eroeIn(e), i.mostri.singleOrNull()?.let(::mostroIn), consuma = true)))
      }
      if (e.magie.isNotEmpty()) Tasto("Incantesimo", icona = "libro", nota = "$pronte pronti", acceso = pronte > 0, aSinistra = true) { apri = Apri.magie }
      if (i.moduli.mobilio) Tasto("Cerca in un mobile", icona = "cerca", aSinistra = true) { apri = Apri.mobile }
      Tasto("Cerca tesori", icona = "tesoro", acceso = i.mostri.isEmpty() || p.opzioni.mappa, aSinistra = true) { apri = Apri.tesoro }
      Tasto("Porte segrete", icona = "porta", aSinistra = true) { apri = Apri.segreta }
      Tasto(if (infinito) "Trappola nota" else "Trappole", icona = "trappola", aSinistra = true) { apri = Apri.trappola }
      Tasto("Altro", icona = "dado", aSinistra = true) { g.agisci(Azione.Agisce("azione speciale.")) }
    })

    Tappa("porta", "Quando vuole, gratis", azioni = {
      Tasto("Apre una stanza", icona = "porta", aSinistra = true) { g.agisci(Azione.PortaStanza) }
      if (infinito) Tasto("Porta sul corridoio", icona = "corridoio", nota = if (p.opzioni.mappa && i.porteCorridoio > 0) "${i.porteCorridoio} da aprire" else null, aSinistra = true) { g.agisci(Azione.PortaCorridoio) }
      Tasto("Pozioni e oggetti", icona = "zaino", aSinistra = true) { apri = Apri.zaino }
      if (e.abilita.isNotEmpty()) Tasto("Abilità", icona = "abilita", aSinistra = true) { apri = Apri.abilita }
      if (infinito) Tasto("Indizio trovato", icona = "indizio", nota = "${i.indizi} di 4", acceso = i.indizi < 4, aSinistra = true) { g.agisci(Azione.Indizi(1)) }
    })
    Tasto("Fine turno, poi ${chiViene(p)}", Modifier.fillMaxWidth(), icona = "turno", tinta = if (i.azione && fermo) Tinta.oro else Tinta.base) { g.agisci(Azione.TurnoFine) }
    FinisciImpresa(filo = true)
  }
  when (apri) {
    Apri.magie -> Magie(p, e, onChiudi = chiudi)
    Apri.abilita -> UsaAbilita(p, e, chiudi)
    Apri.zaino -> SchedaEroe(p, e.id, Pagina.zaino, chiudi)
    Apri.mobile -> DoveCerca(p, chiudi)
    Apri.tesoro -> Tesoro(p, e, chiudi)
    Apri.segreta -> Segreta(p, chiudi)
    Apri.trappola -> Foglio("Trappola", "trappola", chiudi) {
      Testo(if (infinito) "Se un indizio ha svelato una trappola dietro una porta, chi sta accanto alla porta può provare a disinnescarla prima di aprire. Se fallisce, scatta e la porta si apre." else "Si cercano senza mostri in vista. Chi ha gli attrezzi, o il nano, può disinnescare una trappola trovata.")
      Trappola(p, e)
      Tasto(if (infinito) "Segna l'azione" else "Ha cercato trappole: segna l'azione", icona = "fiducia") { g.agisci(Azione.Agisce(if (infinito) "si occupa di una trappola." else "cerca trappole.")); chiudi() }
    }
    null -> {}
  }
}

private fun aperte(i: Impresa) = i.stanze.filterValues { it.stato == StatoStanza.esplorata || it.stato == StatoStanza.partenza }

@Composable private fun DoveCerca(p: Partita, onChiudi: () -> Unit) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  var altro by remember { mutableStateOf(false) }
  var dove by remember { mutableStateOf<String?>(null) }
  if (altro) return SceltaMobile(onChiudi = onChiudi) { g.agisci(Azione.CercaMobile(dove, null, it)); onChiudi() }
  Foglio("Cerca in un mobile", "cerca", onChiudi) {
    Testo("L'eroe deve starci accanto. Ogni mobile si cerca una volta sola.")
    for ((s, st) in i.stanze) if (st.arredi.isNotEmpty()) Column(verticalArrangement = vano(4)) {
      Titolo3(titoloStanza(s))
      Catalogo { for (a in st.arredi) Casella("arredi/${a.tipo}-40", MOBILIO.trova(a.tipo)?.nome.orEmpty(), if (a.cercato) "già cercato" else null, acceso = !a.cercato, fondo = false) { g.agisci(Azione.CercaMobile(s, a.id, a.tipo)); onChiudi() } }
    }
    Titolo3("Un mobile non segnato")
    val esplorate = aperte(i).keys
    if (esplorate.isNotEmpty()) Tendina("In quale stanza", dove, listOf(Opzione<String?>(null, "Non la segno")) + esplorate.map { Opzione(it, titoloStanza(it)) }) { dove = it }
    Tasto("Scegli il mobile", icona = "piu") { altro = true }
  }
}

@Composable private fun Tesoro(p: Partita, e: Eroe, onChiudi: () -> Unit) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  var fatto by remember { mutableStateOf(false) }
  var oggetto by remember { mutableStateOf(false) }
  var mostro by remember { mutableStateOf(false) }
  var stanza by remember { mutableStateOf<String?>(null) }
  if (oggetto) return AggiungiOggetto(e, Scaffale.pozioni, onChiudi)
  if (mostro) return PescaMostro(p, fisso = 1, subito = true, titolo = "Mostro errante", onChiudi = onChiudi)
  val stanze = aperte(i)
  val gia = stanze[stanza]?.let { if (i.moduli.mobilio) it.cercata.isNotEmpty() else e.id in it.cercata } == true
  Foglio("Cerca tesori", "tesoro", onChiudi) {
    if (!fatto) {
      Testo("Solo in una stanza, senza mostri. ${if (i.moduli.mobilio) "Con il mazzo Mobilio ogni stanza si cerca una volta sola, per tutto il gruppo." else "Ogni eroe può cercare una volta per stanza."}")
      if (i.mostri.isNotEmpty()) Tenue("Ci sono ancora mostri in campo: controllate che non siano in questa stanza.")
      if (stanze.isNotEmpty()) Tendina("In quale stanza", stanza, listOf(Opzione<String?>(null, "Non la segno")) + stanze.map { (k, x) -> Opzione(k, titoloStanza(k) + if (x.cercata.isNotEmpty()) " (già cercata)" else "") }) { stanza = it }
      if (gia) Tenue("Questa stanza è già stata cercata.")
      Tasto("Cerca e pesca una carta tesoro", Modifier.fillMaxWidth(), icona = "tesoro", tinta = Tinta.oro, acceso = !gia) { g.agisci(Azione.CercaTesoro(stanza)); fatto = true }
    } else {
      Testo("Pescate una carta tesoro. Che cosa c'è scritto?")
      Fila { for (n in listOf(10, 15, 20, 25, 35, 50, 100)) Tasto("$n", icona = "moneta", piccolo = true) { g.agisci(Azione.CambiaEroe(e.id, "tesoro") { it.copy(oro = it.oro + n) }); onChiudi() } }
      Azioni {
        Tasto("Una pozione o un oggetto", icona = "pozione", aSinistra = true) { oggetto = true }
        Tasto("Mostro errante", icona = "mostro", nota = "Attacca subito", aSinistra = true) { mostro = true }
        Tasto("Trappola", icona = "trappola", nota = "−1 Corpo", aSinistra = true) { g.agisci(Azione.CambiaEroe(e.id, "trappola nel tesoro") { it.copy(bp = maxOf(0, it.bp - 1)) }); onChiudi() }
        Tasto("Niente", icona = "no", aSinistra = true, onClick = onChiudi)
      }
    }
  }
}

@Composable private fun Segreta(p: Partita, onChiudi: () -> Unit) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  val infinito = i.modo != Modo.libretto
  val senza = statoMappa(i.stanze).senzaPorta
  fun segna(stanza: String?, trovata: Boolean) { g.agisci(Azione.PortaSegreta(stanza, trovata)); onChiudi() }
  Foglio("Porte segrete", "porta", onChiudi) {
    Testo(if (infinito) "Nel dungeon infinito se ne trova una, sempre, ma solo se non c'è altro modo di raggiungere stanze inesplorate o di tornare all'inizio. La mette chi ha cercato." else "Si cercano senza mostri in vista. Guardate la mappa del libretto.")
    if (infinito && p.opzioni.mappa) Avviso(icona = "mappa") { Testo(if (bloccati(i)) "Secondo la mappa siete bloccati: la porta c'è." else "Secondo la mappa c'è ancora una porta da aprire: non si trova niente.") }
    if (senza.isNotEmpty()) { Secco("Porta verso"); Fila { for (s in senza) Tasto(nomeStanza(s), piccolo = true) { segna(s, true) } } }
    Fila { Tasto("Trovata, sul corridoio", icona = "corridoio") { segna(null, true) }; Tasto("Niente", icona = "no") { segna(null, false) } }
  }
}

/* ---------- Turno dei mostri ---------- */

@Composable private fun FaseMostri(p: Partita) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  val attesa = i.mostri.filter { !it.agito }
  val vivi = attivi(p)
  if (!i.evento.chiuso) return Pergamena {
    Capo("icone/evento", grande = false) { Titolo1("Eventi"); Testo("Nessun mostro in campo: un dado, una volta per round. Con ${if (i.soglia == 6) "6" else "${i.soglia} o più"} si ${if (i.cartePerEvento > 1) "pescano ${i.cartePerEvento} carte" else "pesca una carta"}.") }
    Tiro("Tira per gli eventi", largo = true) { g.agisci(Azione.EventoTiro(it.somma)) }
  }
  Pergamena {
    Capo("icone/mostro", grande = false) {
      val tiro = i.evento.tiro ?: 0
      Titolo1(if (i.mostri.isNotEmpty()) "I mostri" else "Tutto tace")
      Testo(when {
        i.mostri.isEmpty() -> if (tiro > 0) "Il dado ha fatto $tiro: nessun evento." else "Nessun mostro in campo."
        i.modo == Modo.solo -> "Li muove chi guida ${p.eroi.firstOrNull { it.id == i.anziano }?.nome}, uno per volta, nell'ordine che preferisce."
        else -> "Li muove Zargon."
      })
    }
    if (i.urlo != null) Avviso(bene = true) { Testo("Urlo minaccioso: ogni mostro si difende con un dado in meno.") }
    i.mostri.forEach { m ->
      key(m.id) {
        Row(Modifier.fillMaxWidth().rigo(true).padding(top = 6.dp), vano(5)) {
          Disegno("ritratti/${ritrattoMostro(m)}-40", Modifier.velo(m.agito), fondo = "nicchia-40")
          Column(Modifier.weight(1f), vano(3)) {
            Titolo3(m.nome)
            ValoriMostro(p, m)
            if (m.agito) Fatto("Ha agito")
            else if (m.dorme == true || m.salta == true) {
              Testo(if (m.dorme == true) "Dorme: salta il turno." else "Salta questo turno.")
              if (m.dorme == true && m.mp > 0) Nota("Se la carta lo prevede, provi a svegliarsi.")
              Tasto("Avanti", piccolo = true) { g.agisci(Azione.MostroAgito(m.id)) }
            } else {
              if (i.modo == Modo.solo && attesa.firstOrNull { it.stile == m.stile }?.id == m.id) Copione(m)
              Fila {
                Tasto("Attacca", icona = "attacco", piccolo = true) { g.agisci(Azione.ApriDuello(nuovoDuello(mostroIn(m), vivi.singleOrNull()?.let(::eroeIn)))) }
                if (m.stile == Stile.magia && m.incantesimi > 0) Tasto("Lancia, ne ha ${m.incantesimi}", icona = "fuoco", piccolo = true) { g.agisci(Azione.CambiaMostro(m.id) { it.copy(incantesimi = it.incantesimi - 1) }, Azione.MostroAgito(m.id)) }
                Tasto("Solo movimento", icona = "passi", piccolo = true) { g.agisci(Azione.MostroAgito(m.id)) }
              }
            }
          }
        }
      }
    }
    Tasto(when (attesa.size) { 0 -> "Avanti"; 1 -> "Passa oltre, uno non ha agito"; else -> "Passa oltre, ${attesa.size} non hanno agito" }, Modifier.fillMaxWidth(), icona = "turno", tinta = if (attesa.isEmpty()) Tinta.oro else Tinta.base) { g.agisci(Azione.MostriFine) }
  }
}

/* ---------- Fine impresa ---------- */

/** Chiudere l'impresa: si apre una scelta, perché da qui si passa a ricompense e città. */
@Composable fun FinisciImpresa(filo: Boolean = false, onFatto: () -> Unit = {}) {
  val g = LocalNegozio.current
  var apri by remember { mutableStateOf(false) }
  fun con(e: EsitoImpresa) { g.agisci(Azione.Concludi(e)); apri = false; onFatto() }
  if (filo) Filo("Impresa finita?") { apri = true } else Tasto("Finisci l'impresa", icona = "corona") { apri = true }
  if (apri) Foglio("Com'è finita?", "corona", { apri = false }) {
    Tasto("Compiuta", Modifier.fillMaxWidth(), icona = "corona", nota = "Obiettivo raggiunto, si torna in città", tinta = Tinta.oro) { con(EsitoImpresa.successo) }
    Tasto("Fallita", Modifier.fillMaxWidth(), icona = "caduto", nota = "Non si può ritentare la stessa carta") { con(EsitoImpresa.fallita) }
    Tasto("Abbandonata", Modifier.fillMaxWidth(), icona = "passi", nota = "Uscite vivi, senza ricompensa") { con(EsitoImpresa.ritirata) }
  }
}

@Composable private fun FineImpresa(p: Partita) {
  val i = p.impresa ?: return
  val ep = i.epilogo ?: return
  val g = LocalNegozio.current
  val c = p.campagna
  val vinta = ep.esito == EsitoImpresa.successo
  var oggetto by remember { mutableStateOf<String?>(null) }
  val vivi = attivi(p)
  val caccia = ep.caccia && c != null
  val aperta = caccia && c?.caccia == Caccia.aperta
  val premiata = ep.finale || (caccia && c?.caccia == Caccia.vinta)
  val r = ep.ricompensa?.let(::ricompensa)
  Pergamena {
    Capo("icone/${if (vinta) "corona" else "caduto"}", grande = false) {
      Titolo1(if (vinta) "Vittoria!" else if (ep.esito == EsitoImpresa.ritirata) "Ritirata" else "Sconfitta")
      Testo("${i.missione.titolo}, ${i.round} round, ${i.uccisi.size} ${if (i.uccisi.size == 1) "mostro abbattuto" else "mostri abbattuti"}, ${i.indizi} indizi.")
    }
    if (vinta && i.missione.ricompensa.isNotEmpty()) Avviso(bene = true) { Testo("Ricompensa dell'impresa: ${i.missione.ricompensa}") }
    if (vinta && vivi.isNotEmpty()) Spartisci(vivi)
    if (i.missione.secondaria.isNotEmpty()) Testo("Missione secondaria: ${i.missione.secondaria} (${when (i.missione.statoSecondaria) { StatoSecondaria.aperta -> "non risolta"; StatoSecondaria.vera -> "era vera"; StatoSecondaria.falsa -> "era una diceria falsa"; StatoSecondaria.compiuta -> "compiuta" }}).")
    if (c != null && !caccia) Testo(if (vinta) "Campagna: ${c.fatte} ${if (c.fatte == 1) "impresa" else "imprese"} su ${c.totale}." else "Nessun secondo tentativo: per avanzare serve un'impresa nuova. Restate a ${c.fatte} su ${c.totale}.")
    if (ep.finale) Avviso(bene = true, icona = "fama") { Testo("Campagna compiuta: +1 Fama a ogni eroe ancora in piedi. In città potrete dare la caccia ${c?.let { aChi(it.signore.nome) }}.") }
    if (aperta) {
      Titolo2("${c?.signore?.nome} è caduto?")
      Testo("Chi ha dato il colpo di grazia diventa Flagello e guadagna 1 Fama.")
      Azioni { for (e in vivi) Tasto(e.nome, volto = e.ritratto, tinta = if (i.signoreUcciso == e.id) Tinta.oro else Tinta.base, aSinistra = true) { g.agisci(Azione.CacciaEsito(true, e.id)) } }
      Tasto("È fuggito: tornerà con +1 Corpo", icona = "no") { g.agisci(Azione.CacciaEsito(false)) }
    }
    if (premiata) {
      if (r == null) { Titolo2("Ricompensa di campagna"); Tiro("Tira il più anziano", largo = true) { g.agisci(Azione.TiroRicompensa(it.somma)) } }
      else {
        Titolo2("Ricompensa: ${ep.ricompensa}")
        Testo(r.testo)
        when (r.tipo) {
          "mente", "corpo" -> for (e in vivi) key(e.id) {
            val v = ep.premi[e.id]
            if (v != null) Testo("${e.nome}: $v${if (v == 6) ", +1 ${if (r.tipo == "mente") "Mente" else "Corpo"} massimo!" else ", niente di più."}")
            else Tiro("Dado di ${e.nome}") { g.agisci(Azione.Premio(e.id, it.somma)) }
          }
          "equipaggiamento" -> Azioni { for (e in vivi) Tasto("Oggetto per ${e.nome}", icona = "zaino", aSinistra = true) { oggetto = e.id } }
          "abilita" -> {
            Testo("In città ognuno potrà imparare un'abilità gratis. Chi preferisce l'artefatto lo aggiunga qui.")
            Azioni { for (e in vivi) Tasto("Artefatto per ${e.nome}", icona = "artefatto", acceso = e.id !in ep.premi, aSinistra = true) { g.agisci(Azione.Premio(e.id, 1)); oggetto = e.id } }
          }
        }
      }
    }
    Tasto("Si torna in città", Modifier.fillMaxWidth(), icona = "citta", tinta = Tinta.oro, acceso = !(premiata && r == null) && !(aperta && vinta)) { g.agisci(Azione.Citta) }
  }
  p.eroi.firstOrNull { it.id == oggetto }?.let { AggiungiOggetto(it, if (r?.tipo == "abilita") Scaffale.artefatti else Scaffale.armeria) { oggetto = null } }
}

/** Le monete promesse dall'impresa, date a tutti con un gesto invece che eroe per eroe. */
@Composable private fun Spartisci(eroi: List<Eroe>) {
  val g = LocalNegozio.current
  var v by remember { mutableStateOf("") }
  val n = v.toIntOrNull() ?: 0
  Riga {
    Disegno("icone/moneta")
    Scrittura(v, { v = cifre(it, 5) }, Modifier.width(66.dp), segnaposto = "Monete", numero = true)
    Tasto(if (n > 0) "$n a testa" else "A testa", acceso = n > 0) { g.agisci(*eroi.map { e -> Azione.CambiaEroe(e.id, "ricompensa") { it.copy(oro = it.oro + n) } }.toTypedArray()); v = "" }
  }
  Nota("Per dividere o dare ad altri, dopo, usate le schede degli eroi.")
}
