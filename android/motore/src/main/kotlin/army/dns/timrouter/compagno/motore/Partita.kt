package army.dns.timrouter.compagno.motore

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/* ---------- Costruttori ---------- */

val OPZIONI = Opzioni(dadiFisici = false, dado = Dado(3, 2, 1), passoSicuro = true, mappa = true, astrale = true)
fun missioneVuota() = Missione("", "", "", "", "", StatoSecondaria.aperta)
fun signoreVuoto() = Signore("", 8, 4, 4, 4, 5, Stile.mischia, 0, "")
fun nuovoDuello(att: Combattente, dif: Combattente? = null, consuma: Boolean = false, difesa: Boolean = true) =
  Duello(att, dif, null, difesa, emptyMap(), emptyMap(), 0, 0, null, null, consuma)

fun creaEroe(id: String, classeId: String, giocatore: Int, nome: String? = null): Eroe {
  val c = CLASSI.trova(classeId) ?: CLASSI[4]
  return Eroe(
    id = id, classe = c.id, nome = nome?.trim()?.ifEmpty { null } ?: c.nome, giocatore = giocatore, ritratto = c.ritratto,
    bpMax = c.bp, bp = c.bp, mpMax = c.mp, mp = c.mp, dd = c.dd, oro = 0, fama = 0, titolo = "", stato = StatoEroe.attivo,
    scuole = emptyList(), magie = emptyList(), zaino = listOf(daArticolo(ARMERIA.trova(c.arma)!!, "$id-arma").copy(inUso = true)), abilita = emptyList(), tomi = 0,
    mods = emptyList(), cond = emptyList(), note = "", stat = Conti(0, 0, 0, 0, 0),
  )
}

/** Un articolo diventa un oggetto con un codice suo: il prezzo di listino si dimentica, resta quello di vendita. */
fun daArticolo(a: Oggetto, id: String) =
  a.copy(id = id, rif = a.id, costo = null, confermare = null, valore = a.valore ?: a.costo?.takeIf { it != 0 }?.let { it / 2 })

fun creaBozza(p: Partita, tipo: TipoBozza): Bozza {
  val primo = inGioco(p).firstOrNull()?.id ?: ""
  val c = p.campagna
  return Bozza(
    passo = 0, tipo = tipo, modo = Modo.solo, moduli = Moduli(eventi = true, mobilio = true, artefatti = true, abilita = true), primo = primo, anziano = primo,
    dadiPiano = null, signore = c?.signore ?: signoreVuoto(), piano = c?.piano ?: "", totale = c?.totale,
    missione = if (tipo == TipoBozza.caccia) missioneVuota().copy(
      titolo = "Caccia: ${c?.signore?.nome ?: "l'ultimo Signore"}",
      obiettivo = "Trovate e abbattete il Signore del Male. Prende il posto del Signore Misterioso sulla carta impresa.",
    ) else missioneVuota(),
    extra = null, teschi = Teschi(null, null, null), stanze = stanzeVuote(), porte = emptyList(),
  )
}

/** Partita nuova con i quattro eroi classici e gli incantesimi divisi come nella prima impresa del libretto. */
fun creaPartita(id: String, nome: String, tipo: TipoBozza, ora: Long, opzioni: Opzioni = OPZIONI): Partita {
  val p = Partita(
    v = 2, id = id, nome = nome, creata = ora, aggiornata = ora, seq = 10, luogo = Luogo.preparazione, opzioni = opzioni,
    eroi = listOf("barbaro", "nano", "elfo", "mago").mapIndexed { k, c -> creaEroe("e${k + 1}", c, k + 1) },
    campagna = null, bozza = null, impresa = null, cronaca = emptyList(), emporio = null,
  )
  daiScuole(p.eroi[2], listOf(Scuola.terra))
  daiScuole(p.eroi[3], listOf(Scuola.fuoco, Scuola.aria, Scuola.acqua))
  p.bozza = creaBozza(p, tipo)
  return p
}

private fun daiScuole(e: Eroe, scuole: List<Scuola>) {
  e.scuole = scuole
  e.magie = CARTE_MAGIA.filter { it.scuola in scuole }.map { MagiaEroe(it.id, false) }
}

fun mostroDa(tipo: String, nome: String? = null, tipoSuo: String? = null, bp: Int? = null, taglia: Int? = null, tagliaDado: String? = null): NuovoMostro {
  val t = MOSTRI.trova(tipo) ?: MOSTRI[0]
  return NuovoMostro(tipoSuo ?: t.id, nome ?: t.nome, t.mv, t.ad, t.dd, bp ?: t.bp, t.mp, t.stile, t.incantesimi ?: 0, t.nonMorto == true, t.nota ?: "", taglia = taglia, tagliaDado = tagliaDado)
}

/* ---------- Riduttore ---------- */

/** Applica un'azione e restituisce una partita nuova: quella ricevuta non cambia, così annullare è sempre possibile. */
fun riduci(prima: Partita, z: Azione): Partita {
  val p = prima.copia()
  Mossa(p).fai(z)
  return p
}

/** Una mossa sola, su una copia della partita. */
private class Mossa(private val p: Partita) {
  private fun nuovoId() = "x${++p.seq}"
  private fun eroe(id: String?) = p.eroi.firstOrNull { it.id == id }

  private fun scrivi(testo: String, tono: Tono? = null) {
    val i = p.impresa ?: return
    i.registro = (i.registro + Voce(++p.seq, i.round, testo, tono)).takeLast(500)
  }

  /* ---- Eroi ---- */

  private fun cambiaBp(e: Eroe, v: Int, fonte: String) {
    val prima = e.bp
    e.bp = stringi(e.bp + v, 0, e.bpMax)
    val d = e.bp - prima
    if (d < 0) {
      e.stat.subite -= d
      e.mods = e.mods.filter { it.durata != Durata.ferita }
      scrivi("${e.nome} perde ${-d} Corpo ($fonte): ${e.bp} su ${e.bpMax}.", Tono.male)
      val i = p.impresa
      if (i != null && i.astrale == Astrale.no && p.opzioni.astrale && i.moduli.artefatti && artefattiInGioco(p) >= 2) i.astrale = Astrale.tira
      if (e.bp == 0 && e.stato == StatoEroe.attivo) { e.stato = StatoEroe.morente; scrivi("${e.nome} è a zero Corpo!", Tono.male) }
    } else if (d > 0) {
      scrivi("${e.nome} recupera $d Corpo ($fonte): ${e.bp} su ${e.bpMax}.", Tono.bene)
      if (e.stato == StatoEroe.morente) e.stato = StatoEroe.attivo
    }
  }
  private fun cambiaMp(e: Eroe, v: Int, fonte: String) {
    val prima = e.mp
    e.mp = stringi(e.mp + v, 0, e.mpMax)
    val d = e.mp - prima
    if (d < 0) scrivi("${e.nome} perde ${-d} Mente ($fonte)${if (e.mp == 0) ": è a zero, tira 1 dado movimento, 1 attacco e 2 difesa" else ""}.", Tono.male)
    if (d > 0) scrivi("${e.nome} recupera $d Mente ($fonte).", Tono.bene)
  }
  private fun cambiaOro(e: Eroe, v: Int, fonte: String) {
    val prima = e.oro
    e.oro = max(0, e.oro + v)
    if (e.oro > prima) e.stat.oro += e.oro - prima
    if (e.oro != prima) scrivi("${e.nome}: ${if (e.oro > prima) "+" else "−"}${abs(e.oro - prima)} monete ($fonte).", Tono.oro)
  }
  private fun menteDa(e: Eroe, o: Oggetto) { o.mpMax?.let { e.mpMax += it; e.mp += it } }
  private fun dai(e: Eroe, o: Oggetto, usa: Boolean = false) {
    e.zaino += o
    menteDa(e, o)
    if (usa) impugna(e, o.id)
    scrivi("${e.nome} prende: ${o.nome}.", Tono.oro)
  }
  private fun leva(e: Eroe, id: String): Oggetto? {
    val o = e.zaino.firstOrNull { it.id == id } ?: return null
    e.zaino = e.zaino.filter { it.id != id }
    o.mpMax?.let { e.mpMax -= it; e.mp = min(e.mp, e.mpMax) }
    return o.copy(inUso = false)
  }
  private fun impugna(e: Eroe, id: String) {
    val o = e.zaino.firstOrNull { it.id == id } ?: return
    if (o.usato && o.tipo != TipoOggetto.arma) { o.inUso = false; return }
    for (x in e.zaino) if (if (o.tipo == TipoOggetto.arma) x.tipo == TipoOggetto.arma else x.posto != null && x.posto == o.posto) x.inUso = false
    o.inUso = true
  }
  private fun massimo(e: Eroe, cosa: Cosa?, v: Int) {
    if (cosa == Cosa.bp) { e.bpMax = max(1, e.bpMax + v); e.bp = stringi(e.bp + max(0, v), 0, e.bpMax) }
    else { e.mpMax = max(1, e.mpMax + v); e.mp = stringi(e.mp + max(0, v), 0, e.mpMax) }
  }
  private fun riposa(e: Eroe) {
    e.bp = e.bpMax
    e.mp = e.mpMax
    e.magie = e.magie.map { it.copy(usata = false) }
    e.abilita = e.abilita.map { it.copy(usata = false) }
  }
  private fun usaMagia(e: Eroe, carta: String) { e.magie = e.magie.map { if (it.id == carta) it.copy(usata = true) else it } }

  /* ---- Mostri ---- */

  private fun aggiungiMostri(m: NuovoMostro, n: Int, subito: Boolean) {
    val i = p.impresa!!
    val bp = m.bpMax + difficoltaDi(p).bp + if (m.signore == true) p.campagna?.ritorni ?: 0 else 0
    repeat(n) {
      // Numero progressivo per distinguere le miniature uguali.
      val simili = i.mostri.filter { it.nome == m.nome || it.nome.startsWith("${m.nome} ") }
      var nome = m.nome
      if (simili.isNotEmpty() || n > 1) {
        val usati = simili.map { if (it.nome == m.nome) 1 else it.nome.substring(m.nome.length + 1).trim().toIntOrNull()?.takeIf { k -> k != 0 } ?: 1 }.toSet()
        val num = generateSequence(1) { it + 1 }.first { it !in usati }
        simili.firstOrNull { it.nome == m.nome }?.nome = "${m.nome} 1"
        nome = "${m.nome} $num"
      }
      i.mostri += Mostro(
        nuovoId(), m.tipo, nome, m.mv, m.ad, m.dd, bp, bp, m.mp, m.stile, m.incantesimi ?: 0, m.nonMorto, m.nota,
        agito = false, subito = subito, signore = m.signore, taglia = m.taglia, tagliaDado = m.tagliaDado,
      )
    }
    scrivi("${if (n > 1) "$n × " else ""}${m.nome} in campo.", Tono.male)
  }
  private fun uccidi(m: Mostro, da: Eroe?) {
    val i = p.impresa!!
    i.mostri = i.mostri.filter { it.id != m.id }
    i.uccisi += Ucciso(m.nome, da?.id)
    if (MOSTRI.trova(m.tipo) != null && m.tipo != "astrale" && m.signore != true) i.scarti = (listOf(m.tipo) + i.scarti).distinct().take(8)
    scrivi("${m.nome} è abbattuto${if (da != null) " da ${da.nome}" else ""}.", Tono.bene)
    if (da == null) return
    da.stat.uccisioni++
    if ((m.taglia ?: 0) != 0) cambiaOro(da, m.taglia!!, m.nome)
    if (m.tagliaDado != null) i.bottini += Bottino(nuovoId(), da.id, m.tagliaDado, m.nome)
    if (m.signore == true) i.signoreUcciso = da.id
  }

  /* ---- Turni ---- */

  private fun iniziaTurno() {
    val i = p.impresa!!
    val e = eroeDiTurno(p)!!
    i.fase = Fase.eroe
    i.mov = Movimento.daFare; i.tiroMov = emptyList(); i.residuo = 0; i.azione = false; i.doppio = false; i.vento = false; i.mosso = false
    i.procedura = null; i.duello = null
    if (i.urlo == e.id) i.urlo = null
    scrivi("Tocca a ${e.nome}.", Tono.passo)
  }
  private fun chiudiTurno() {
    val e = eroeDiTurno(p) ?: return
    e.cond = e.cond.filter { it.id != "dominato" }
    for (m in p.impresa!!.mostri) m.subito = false
  }
  private fun avanza() {
    val i = p.impresa!!
    val k = dopoChi(p)
    var dopoMostri = i.fase == Fase.mostri
    repeat(i.ordine.size * 2 + 1) {
      if (!dopoMostri && i.turno == k && (i.mostri.isNotEmpty() || i.moduli.eventi)) {
        i.fase = Fase.mostri
        i.evento = TiroEvento(null, i.mostri.isNotEmpty() || !i.moduli.eventi)
        i.procedura = null
        i.duello = null
        for (m in i.mostri) m.agito = false
        scrivi(if (i.mostri.isNotEmpty()) "Turno dei mostri." else "Nessun mostro in campo: si tira per gli eventi.", Tono.passo)
        return
      }
      dopoMostri = false
      i.turno++
      if (i.turno >= i.ordine.size) { i.turno = 0; i.round++; scrivi("Round ${i.round}.", Tono.passo) }
      if (vivo(eroeDiTurno(p))) return iniziaTurno()
    }
    concludi(EsitoImpresa.fallita)
  }

  private fun concludi(esito: EsitoImpresa) {
    val i = p.impresa!!
    if (i.epilogo != null) return
    val c = p.campagna
    val vinta = esito == EsitoImpresa.successo
    var finale = false
    if (c != null && !i.caccia) {
      if (vinta) { c.fatte = min(c.totale, c.fatte + 1); finale = c.fatte >= c.totale }
      c.note += "${i.missione.titolo.ifEmpty { "Impresa" }}: ${when (esito) { EsitoImpresa.successo -> "compiuta"; EsitoImpresa.ritirata -> "abbandonata"; else -> "fallita" }}"
    }
    if (finale) c!!.caccia = Caccia.aperta
    if (vinta) for (e in attivi(p)) e.stat.imprese++
    i.fase = Fase.epilogo
    i.procedura = null
    i.duello = null
    i.epilogo = Epilogo(esito, finale, famaData = finale, ricompensa = null, premi = emptyMap(), caccia = i.caccia)
    if (finale) {
      for (e in attivi(p)) e.fama++
      scrivi("Campagna compiuta: +1 Fama a ogni eroe ancora in piedi.", Tono.oro)
    }
    scrivi(when (esito) { EsitoImpresa.successo -> "Impresa compiuta!"; EsitoImpresa.ritirata -> "Il gruppo si ritira."; else -> "Impresa fallita." }, if (vinta) Tono.bene else Tono.male)
  }

  /** L'azione consuma l'attimo dell'eroe: se si stava muovendo, il movimento finisce lì (salvo Agilità). */
  private fun usaAzione() {
    val i = p.impresa!!
    if (i.fase != Fase.eroe) return
    i.azione = true
    if (i.mov == Movimento.inCorso && eroeDiTurno(p)?.let { haAbilita(it, "agility") } != true) i.mov = Movimento.fatto
  }

  private fun entra(b: Bozza) {
    val vivi = attivi(p)
    fun scelto(id: String) = if (vivi.any { it.id == id }) id else vivi[0].id
    if (b.tipo == TipoBozza.campagna) p.campagna = Campagna(
      b.signore.copy(nome = b.signore.nome.trim().ifEmpty { "Il Signore del Male" }), b.piano, b.totale ?: durataCampagna(3), 0, p.campagna?.ritorni ?: 0, Caccia.no, emptyList(),
    )
    for (e in vivi) { riposa(e); e.mods = emptyList(); e.cond = emptyList(); e.imparato = false }
    val stanze = b.stanze.mapValues { it.value.copy() }
    for (d in b.porte) stanze[d]?.porta = true
    val titolo = b.missione.titolo.trim().ifEmpty { if (b.modo != Modo.libretto) "Impresa pescata" else "Impresa del libretto" }
    p.impresa = Impresa(
      modo = b.modo, moduli = b.moduli, caccia = b.tipo == TipoBozza.caccia, round = 1, ordine = ordineDa(vivi.map { it.id }, scelto(b.primo)), anziano = scelto(b.anziano), turno = 0, fase = Fase.eroe,
      mov = Movimento.daFare, tiroMov = emptyList(), residuo = 0, azione = false, doppio = false, vento = false, mosso = false,
      evento = TiroEvento(null, true), soglia = 5, cartePerEvento = 1, carneficina = false, urlo = null, mostri = emptyList(), uccisi = emptyList(), scarti = emptyList(),
      stanze = stanze, porteCorridoio = b.porte.count { it == CORRIDOIO }, indizi = 0, missione = b.missione.copy(titolo = titolo),
      procedura = null, duello = null, bottini = emptyList(), astrale = Astrale.no, signoreUcciso = null, mazzo = statoMappa(b.stanze).carte, registro = emptyList(), epilogo = null,
    )
    p.bozza = null
    p.luogo = Luogo.dungeon
    p.emporio = null
    scrivi("Si entra nel dungeon: $titolo.", Tono.passo)
    iniziaTurno()
  }

  /* ---- Effetti di carte, mobili e pozioni ---- */

  private fun effetto(ids: List<String>, e: Effetto, valore: Int?, fonte: String) {
    val i = p.impresa!!
    val v = valore ?: e.v ?: 0
    val segno = e.v ?: 0
    for (h in ids.mapNotNull { eroe(it) }.filter { it.stato == StatoEroe.attivo || it.stato == StatoEroe.morente }) when (e.t) {
      "bp" -> cambiaBp(h, v, fonte)
      "mp" -> cambiaMp(h, v, fonte)
      "tutto" -> { cambiaBp(h, 99, fonte); cambiaMp(h, 99, fonte) }
      "oro" -> cambiaOro(h, v * (e.per ?: 1), fonte)
      "meta-oro" -> cambiaOro(h, -diviso(h.oro, 2), fonte)
      "fata" -> if (h.oro >= 100) { cambiaOro(h, -100, fonte); cambiaBp(h, 99, fonte); cambiaMp(h, 99, fonte) }
      "valore" -> dai(h, Oggetto(nuovoId(), e.nome ?: "Tesoro", TipoOggetto.tesoro, valore = (if (e.dado != null) v else segno) * (e.per ?: 1), nota = "Si vende in città."))
      "oggetto" -> ARMERIA.trova(e.id)?.let { dai(h, daArticolo(it, nuovoId())) }
      "mod" -> {
        h.mods += Mod(nuovoId(), e.cosa!!, segno, fonte, e.durata ?: Durata.impresa)
        scrivi("${h.nome}: ${if (segno > 0) "+" else "−"}${abs(segno)} dadi ${when (e.cosa) { Cosa.ad -> "attacco"; Cosa.dd -> "difesa"; else -> "movimento" }} ($fonte).", if (segno > 0) Tono.bene else Tono.male)
      }
      "max" -> {
        val q = e.v ?: 1
        massimo(h, e.cosa, q)
        scrivi("${h.nome}: massimo ${if (e.cosa == Cosa.bp) "Corpo" else "Mente"} ${if (q > 0) "+" else ""}$q, per sempre.", Tono.bene)
      }
      "magia" -> {
        var n = max(1, v)
        h.magie = h.magie.map { m ->
          val c = CARTE_MAGIA.trova(m.id)
          if (n > 0 && m.usata && (e.scuola == null || c?.scuola == e.scuola)) { n--; scrivi("${h.nome} recupera ${c?.nome}.", Tono.bene); m.copy(usata = false) } else m
        }
      }
      "cond" -> {
        val c = CONDIZIONI[e.id]
        if (c != null && h.cond.none { it.id == e.id }) { h.cond += Cond(e.id!!, c.nome); scrivi("${h.nome}: ${c.nome.lowercase()} ($fonte).", Tono.male) }
      }
      "tomo" -> { h.tomi++; scrivi("${h.nome} trova un tomo: in città potrà imparare gratis un'abilità a caso.", Tono.oro) }
      "patto" -> {
        massimo(h, Cosa.mp, -1)
        scrivi("${h.nome} cede al demone 1 Punto Mente massimo.", Tono.male)
        when (e.dono) {
          "corpo" -> { massimo(h, Cosa.bp, 1); cambiaBp(h, 99, fonte) }
          "oro" -> cambiaOro(h, 1000, fonte)
          "abilita" -> h.tomi++
          "artefatto" -> scrivi("${h.nome} sceglie un artefatto: aggiungetelo al suo zaino.", Tono.oro)
        }
      }
      "doppio" -> { i.doppio = true; scrivi("${h.nome} può attaccare due volte in questo turno.", Tono.bene) }
    }
    when (e.t) {
      "mostro" -> aggiungiMostri(
        mostroDa(e.id ?: "goblin", nome = e.nome?.ifEmpty { null }, bp = e.bp?.takeIf { it != 0 }, taglia = e.taglia?.takeIf { it != 0 }, tagliaDado = e.tagliaDado), e.n ?: 1, i.fase == Fase.eroe,
      )
      "soglia" -> {
        i.soglia = e.v ?: 5
        i.cartePerEvento = e.carte ?: 1
        scrivi("Da ora gli eventi scattano con ${if (i.soglia == 6) "6" else "${i.soglia} o più"}${if (i.cartePerEvento > 1) ", e si pescano ${i.cartePerEvento} carte" else ""}.")
      }
      "carneficina" -> { i.carneficina = true; scrivi("Carneficina: +1 dado attacco a eroi e mostri fino a fine impresa.", Tono.male) }
      "fine" -> { i.azione = true; i.mov = Movimento.fatto; scrivi("Il turno dell'eroe finisce qui.") }
      "pesca" -> (i.procedura as? Procedura.PescaEvento)?.let { i.procedura = it.copy(daPescare = it.daPescare + (e.n ?: 1)) }
      "mobile" -> {
        val s = (i.procedura as? Procedura.CercaMobile)?.stanza?.let { i.stanze[it] }
        if (s != null && e.id != null) s.arredi += Arredo(nuovoId(), e.id, false)
        scrivi("Compare un mobile: ${MOBILIO.trova(e.id)?.nome?.lowercase()}.")
      }
    }
  }
  private fun chiudiVoce(n: Int?) {
    val i = p.impresa!!
    val pr = i.procedura as? Procedura.ConVoci ?: return
    if (n != null && n !in pr.chiuse) i.procedura = pr.con(chiuse = pr.chiuse + n)
  }

  /* ---- Le azioni ---- */

  fun fai(z: Azione) {
    when (z) {
      is Azione.CambiaOpzioni -> p.opzioni = z.v(p.opzioni)
      is Azione.Rinomina -> p.nome = z.nome
      is Azione.CambiaBozza -> p.bozza = p.bozza?.let(z.v)
      is Azione.Prepara -> { p.bozza = creaBozza(p, z.tipo); p.luogo = Luogo.preparazione }
      is Azione.LasciaBozza -> { p.bozza = null; p.luogo = Luogo.citta }
      is Azione.EroeNuovo -> {
        val e = creaEroe(nuovoId(), z.classe, min(5, p.eroi.size + 1))
        val omonimi = p.eroi.count { it.classe == z.classe }
        if (omonimi > 0) e.nome = "${e.nome} ${omonimi + 1}"
        p.eroi += e
        p.bozza?.let { if (it.primo.isEmpty()) p.bozza = it.copy(primo = e.id, anziano = e.id) }
      }
      is Azione.EroeTogli -> {
        p.eroi = p.eroi.filter { it.id != z.eroe }
        val f = inGioco(p).firstOrNull()?.id ?: ""
        p.bozza = p.bozza?.let { b -> b.copy(primo = if (b.primo == z.eroe) f else b.primo, anziano = if (b.anziano == z.eroe) f else b.anziano) }
      }
      is Azione.CambiaEroe -> cambiaEroe(z)
      is Azione.CambiaScuole -> eroe(z.eroe)?.let { daiScuole(it, z.scuole) }
      is Azione.Entra -> p.bozza?.let { if (attivi(p).isNotEmpty()) entra(it) }
      is Azione.Emporio -> p.emporio = z.pezzi
      is Azione.Rimpiazza -> {
        val e = eroe(z.eroe) ?: return
        if (z.torna) { e.stato = StatoEroe.attivo; e.eredita = false; e.bp = e.bpMax; e.mp = e.mpMax }
        else {
          val n = creaEroe(nuovoId(), e.classe, e.giocatore, e.nome.replace(Regex(" (II|III|IV|V)$"), "") + " II")
          daiScuole(n, e.scuole)
          p.eroi = p.eroi.map { if (it.id == e.id) n else it }
        }
      }
      is Azione.Ritira -> eroe(z.eroe)?.let { e ->
        e.stato = StatoEroe.ritirato
        e.titolo = if (e.titolo.isNotEmpty()) "Lord/Lady, ${e.titolo}" else "Lord/Lady"
        e.zaino = e.zaino.filter { !(it.eArtefatto || it.tipo == TipoOggetto.tesoro) }
        e.oro = 0
      }
      is Azione.Compra -> {
        val e = eroe(z.eroe)?.takeIf { it.oro >= z.prezzo } ?: return
        e.oro -= z.prezzo
        val o = daArticolo(z.o, nuovoId())
        e.zaino += o
        menteDa(e, o)
        if (o.tipo == TipoOggetto.armatura && e.zaino.none { it.usato && it.posto == o.posto }) impugna(e, o.id)
      }
      is Azione.Vendi -> eroe(z.eroe)?.let { e -> if (leva(e, z.oggetto) != null) { e.oro += z.prezzo; e.stat.oro += z.prezzo } }
      is Azione.Impara -> {
        val e = eroe(z.eroe)?.takeIf { it.oro >= z.prezzo } ?: return
        e.oro -= z.prezzo
        if (z.tomo) e.tomi = max(0, e.tomi - 1) else e.imparato = true
        e.abilita += AbilitaEroe(z.abilita, z.nome, z.nota, false)
        massimiDi(e, z.abilita, 1)
      }
      is Azione.Dimentica -> {
        val e = eroe(z.eroe)?.takeIf { haAbilita(it, z.abilita) } ?: return
        e.abilita = e.abilita.filter { it.id != z.abilita }
        massimiDi(e, z.abilita, -1)
      }
      is Azione.Prendi -> eroe(z.eroe)?.let { dai(it, daArticolo(z.o, nuovoId()), z.usa) }
      is Azione.Togli -> eroe(z.eroe)?.let { e -> leva(e, z.oggetto)?.let { scrivi("${e.nome} lascia: ${it.nome}.") } }
      is Azione.Passa -> {
        val da = eroe(z.da) ?: return
        val a = eroe(z.al) ?: return
        val o = leva(da, z.oggetto) ?: return
        a.zaino += o
        menteDa(a, o)
        scrivi("${da.nome} passa ${o.nome} a ${a.nome}.")
      }
      is Azione.Impugna -> eroe(z.eroe)?.let { impugna(it, z.oggetto) }
      else -> p.impresa?.let { nelDungeon(it, z) }
    }
  }

  private fun massimiDi(e: Eroe, abilita: String, verso: Int) {
    val m = ABILITA.trova(abilita)?.max ?: return
    m.bp?.let { massimo(e, Cosa.bp, it * verso) }
    m.mp?.let { massimo(e, Cosa.mp, it * verso) }
  }

  /** Corpo, Mente e monete passano dal registro; il resto si scrive e basta. */
  private fun cambiaEroe(z: Azione.CambiaEroe) {
    val k = p.eroi.indexOfFirst { it.id == z.eroe }
    val prima = p.eroi.getOrNull(k) ?: return
    val v = z.v(prima)
    val e = v.copy(bp = min(prima.bp, v.bpMax), mp = min(prima.mp, v.mpMax), oro = prima.oro)
    p.eroi = p.eroi.toMutableList().also { it[k] = e }
    val gioca = p.impresa != null && p.impresa?.epilogo == null
    val fonte = z.nota ?: "a mano"
    if (v.bp != prima.bp) { if (gioca) cambiaBp(e, v.bp - e.bp, fonte) else e.bp = stringi(v.bp, 0, e.bpMax) }
    if (v.mp != prima.mp) { if (gioca) cambiaMp(e, v.mp - e.mp, fonte) else e.mp = stringi(v.mp, 0, e.mpMax) }
    if (v.oro != prima.oro) cambiaOro(e, v.oro - e.oro, fonte)
  }

  private fun nelDungeon(i: Impresa, z: Azione) {
    val attivo = eroeDiTurno(p)
    when (z) {
      is Azione.MovTira -> {
        val e = attivo ?: return
        val c = contoMovimento(p, e)
        val tot = z.dadi.sum() + c.bonus
        i.tiroMov = z.dadi; i.residuo = tot; i.mov = Movimento.inCorso; i.mosso = true
        scrivi("${e.nome} muove: ${z.dadi.joinToString(" + ")}${if (c.bonus != 0) " + ${c.bonus}" else ""} = $tot caselle.")
      }
      is Azione.MovPassi -> i.residuo = max(0, i.residuo + z.n)
      is Azione.MovFine -> i.mov = Movimento.fatto
      is Azione.Agisce -> attivo?.let { usaAzione(); scrivi("${it.nome}: ${z.testo}") }
      is Azione.TurnoFine -> { chiudiTurno(); avanza() }
      is Azione.CambiaProcedura -> i.procedura = z.v
      is Azione.PortaStanza -> {
        val mappa = p.opzioni.mappa && i.stanze.values.any { it.stato == StatoStanza.coperta }
        i.procedura = Procedura.ApriStanza(if (mappa) 0 else 1, null, 0, 0, null)
      }
      is Azione.StanzaAperta -> {
        val pr = i.procedura as? Procedura.ApriStanza ?: return
        pr.stanza?.let { i.stanze[it] }?.let { s -> s.stato = StatoStanza.esplorata; i.mazzo = max(0, i.mazzo - s.carte); s.carte = 0 }
        if (pr.porta == CORRIDOIO) i.porteCorridoio++ else pr.porta?.let { i.stanze[it]?.porta = true }
        val verso = pr.porta?.let { "; nuova porta verso ${if (it == CORRIDOIO) "il corridoio" else nomeStanza(it)}" } ?: ""
        scrivi("${attivo?.nome ?: "Il gruppo"} apre ${pr.stanza?.let(::nomeStanza) ?: "una stanza"}$verso.")
        i.procedura = null
      }
      is Azione.PortaCorridoio -> {
        val libere = tuttoRaggiungibile(i) && i.stanze.values.any { it.stato != StatoStanza.pietra }
        i.procedura = Procedura.ApriCorridoio(0, if (libere) emptyList() else listOf(PortaCorridoio(null, null, "")))
      }
      is Azione.CorridoioFatto -> {
        val pr = i.procedura as? Procedura.ApriCorridoio ?: return
        i.porteCorridoio = max(0, i.porteCorridoio - 1)
        val dove = pr.porte.mapNotNull { it.stanza }
        for (s in dove) i.stanze[s]?.porta = true
        val quante = when (pr.porte.size) { 0 -> "nessuna porta nuova"; 1 -> "una porta nuova"; else -> "due porte nuove" }
        scrivi("Porta sul corridoio: $quante${if (dove.isNotEmpty()) " (stanza ${dove.joinToString(" e ") { numeroStanza(it).toString() }})" else ""}.")
        i.procedura = null
      }
      is Azione.CercaMobile -> {
        val e = attivo ?: return
        usaAzione()
        var arredo = z.arredo
        val s = z.stanza?.let { i.stanze[it] }
        if (arredo == null && s != null) { arredo = nuovoId(); s.arredi += Arredo(arredo, z.mobile, false) }
        i.procedura = Procedura.CercaMobile(z.stanza, arredo, z.mobile, null, 0, emptyList(), emptyList())
        scrivi("${e.nome} cerca: ${MOBILIO.trova(z.mobile)?.nome?.lowercase() ?: "un mobile"}${z.stanza?.let { ", ${nomeStanza(it)}" } ?: ""}.")
      }
      is Azione.MobileTiro -> {
        val pr = i.procedura as? Procedura.CercaMobile ?: return
        val e = MOBILIO.trova(pr.mobile)?.esiti?.firstOrNull { z.tiro + pr.bonus in it.da..it.a }
        i.procedura = pr.copy(tiro = z.tiro, chiuse = emptyList(), voci = e?.effetti ?: emptyList())
        scrivi("Tiro ${z.tiro}${if (pr.bonus != 0) " + ${pr.bonus}" else ""}: ${e?.testo ?: "niente"}")
      }
      is Azione.Voci -> {
        if (i.procedura !is Procedura.ConVoci) return
        chiudiVoce(z.chiudi)
        val pr = i.procedura as Procedura.ConVoci
        i.procedura = pr.con(voci = pr.voci + z.aggiungi)
        for (e in z.aggiungi) if (!e.testo.isNullOrEmpty()) scrivi(e.testo)
      }
      is Azione.MobileFatto -> {
        val pr = i.procedura as? Procedura.CercaMobile ?: return
        pr.stanza?.let { i.stanze[it] }?.let { s -> s.arredi = s.arredi.map { if (it.id == pr.arredo) it.copy(cercato = !z.ancora, ancora = z.ancora) else it } }
        i.procedura = null
      }
      is Azione.CercaTesoro -> {
        val e = attivo ?: return
        usaAzione()
        z.stanza?.let { i.stanze[it] }?.let { it.cercata += e.id }
        scrivi("${e.nome} cerca tesori${z.stanza?.let { " ne${nomeStanza(it)}" } ?: ""}.")
      }
      is Azione.PortaSegreta -> {
        val e = attivo ?: return
        usaAzione()
        if (z.trovata) { val s = z.stanza?.let { i.stanze[it] }; if (s != null) s.porta = true else i.porteCorridoio++ }
        scrivi("${e.nome} cerca porte segrete: ${if (z.trovata) "trovata${z.stanza?.let { ", verso ${nomeStanza(it)}" } ?: ""}" else "niente"}.")
      }
      is Azione.CambiaStanza -> {
        val s = i.stanze[z.stanza] ?: return
        val v = z.v(s.copy())
        // La partenza è una sola: spostarla libera quella di prima.
        if (v.stato == StatoStanza.partenza) for (x in i.stanze.values) if (x !== s && x.stato == StatoStanza.partenza) x.stato = StatoStanza.esplorata
        s.stato = v.stato; s.carte = v.carte; s.porta = v.porta; s.cercata = v.cercata; s.arredi = v.arredi
      }
      is Azione.ArredoMetti -> i.stanze[z.stanza]?.let { it.arredi += Arredo(nuovoId(), z.tipo, false) }
      is Azione.ArredoTogli -> i.stanze[z.stanza]?.let { s -> s.arredi = s.arredi.filter { it.id != z.arredo } }
      is Azione.Indizi -> { i.indizi = stringi(i.indizi + z.n, 0, 9); if (z.n > 0) scrivi("Indizio trovato: sono ${i.indizi}.", Tono.bene) }
      is Azione.CambiaMissione -> i.missione = z.v(i.missione)
      is Azione.MettiMostri -> {
        aggiungiMostri(z.m, z.n, z.subito)
        (i.procedura as? Procedura.ApriStanza)?.let { i.procedura = it.copy(mostri = it.mostri + z.n) }
      }
      is Azione.CambiaMostro -> {
        val m = i.mostri.firstOrNull { it.id == z.mostro }?.let { z.v(it.copy()) } ?: return
        m.bp = min(m.bp, m.bpMax)
        i.mostri = i.mostri.map { if (it.id == m.id) m else it }
        if (m.bp <= 0) uccidi(m, if (i.fase == Fase.eroe) attivo else null)
      }
      is Azione.MostroVia -> i.mostri = i.mostri.filter { it.id != z.mostro }
      is Azione.MostroAgito -> i.mostri.firstOrNull { it.id == z.mostro }?.let { m ->
        m.agito = true
        if (m.salta == true) { m.salta = false; scrivi("${m.nome} salta il turno.") }
      }
      is Azione.MostriFine -> { for (m in i.mostri) { m.agito = false; m.subito = false; m.salta = false }; avanza() }
      is Azione.EventoTiro -> {
        val scatta = z.n >= i.soglia
        scrivi("Tiro eventi: ${z.n}. ${if (scatta) "Si pesca!" else "Il dungeon tace."}", if (scatta) Tono.male else null)
        if (scatta) i.procedura = Procedura.PescaEvento(null, i.cartePerEvento, emptyList(), emptyList())
        i.evento = TiroEvento(z.n, i.evento.chiuso || !scatta)
      }
      is Azione.EventoCarta -> {
        val pr = i.procedura as? Procedura.PescaEvento ?: return
        val c = EVENTI.trova(z.carta)
        i.procedura = pr.copy(carta = z.carta, chiuse = emptyList(), voci = c?.effetti ?: emptyList())
        if (c != null) scrivi("Evento: ${c.nome}.", Tono.male)
      }
      is Azione.EventoRisolto -> {
        val pr = i.procedura as? Procedura.PescaEvento ?: return
        if (pr.daPescare > 1) i.procedura = Procedura.PescaEvento(null, pr.daPescare - 1, emptyList(), emptyList())
        else { i.procedura = null; i.evento = i.evento.copy(chiuso = true) }
      }
      is Azione.ApriDuello -> i.duello = z.v
      is Azione.CambiaDuello -> i.duello = i.duello?.let(z.v)
      is Azione.Ferite -> ferite(i, attivo)
      is Azione.Lancia -> lancia(i, attivo, z)
      is Azione.ScartaMagia -> eroe(z.eroe)?.takeIf { e -> e.magie.any { it.id == z.carta } }?.let { e ->
        usaMagia(e, z.carta)
        scrivi("${e.nome} sacrifica ${CARTE_MAGIA.trova(z.carta)?.nome}: ${z.fonte} non ha effetto.", Tono.bene)
      }
      is Azione.Applica -> { effetto(z.eroi, z.e, z.valore, z.fonte); chiudiVoce(z.chiudi) }
      is Azione.FonteChiudi -> chiudiVoce(z.n)
      is Azione.TiroCondizione -> {
        val e = eroe(z.eroe) ?: return
        val c = CONDIZIONI[z.cond] ?: return
        if (if (c.scudo) z.faccia == Faccia.bianco else z.dado >= 5) {
          e.cond = e.cond.filter { it.id != z.cond }
          scrivi("${e.nome} è di nuovo libero.", Tono.bene)
          return
        }
        if (z.dado <= 2) when (c.danno) { Cosa.bp -> cambiaBp(e, -1, c.nome.lowercase()); Cosa.mp -> cambiaMp(e, -1, c.nome.lowercase()); else -> {} }
        scrivi("${e.nome} salta il turno.")
        i.mov = Movimento.fatto
        i.azione = true
      }
      is Azione.CondizioneVia -> eroe(z.eroe)?.let { e -> e.cond = e.cond.filter { it.id != z.cond } }
      is Azione.ModVia -> eroe(z.eroe)?.let { e -> e.mods = e.mods.filter { it.id != z.mod } }
      is Azione.Bevi -> {
        val e = eroe(z.eroe) ?: return
        val o = leva(e, z.oggetto) ?: return
        scrivi("${e.nome} beve ${o.nome}.")
        for (f in o.effetti ?: emptyList()) effetto(listOf(e.id), f, if (f.dado != null) z.valore else null, o.nome)
      }
      is Azione.AbilitaUsa -> {
        val e = eroe(z.eroe) ?: return
        val a = e.abilita.firstOrNull { it.id == z.abilita } ?: return
        e.abilita = e.abilita.map { if (it === a) it.copy(usata = true) else it }
        scrivi("${e.nome} usa ${a.nome}.")
        if (a.id == "shout") i.urlo = e.id
      }
      is Azione.Cade -> {
        val e = eroe(z.eroe) ?: return
        e.stato = StatoEroe.caduto; e.bp = 0; e.cond = emptyList(); e.mods = emptyList(); e.abilita = emptyList(); e.eredita = e.zaino.isNotEmpty() || e.oro > 0
        scrivi("${e.nome} è caduto.", Tono.male)
        if (p.eroi.none { it.stato == StatoEroe.attivo || it.stato == StatoEroe.morente }) concludi(EsitoImpresa.fallita)
        else if (i.fase == Fase.eroe && attivo?.id == e.id) avanza()
      }
      is Azione.Eredita -> {
        val e = eroe(z.eroe) ?: return
        val a = eroe(z.al)
        if (a != null) {
          for (o in e.zaino) { a.zaino += o.copy(inUso = false); menteDa(a, o) }
          a.oro += e.oro
          scrivi("${a.nome} raccoglie l'equipaggiamento di ${e.nome}.")
        } else scrivi("L'equipaggiamento di ${e.nome} è perduto.", Tono.male)
        e.zaino = emptyList(); e.oro = 0; e.eredita = false
      }
      is Azione.RiscuotiBottino -> {
        i.bottini.firstOrNull { it.id == z.bottino }?.let { b -> eroe(b.eroe)?.let { cambiaOro(it, z.valore, b.fonte) } }
        i.bottini = i.bottini.filter { it.id != z.bottino }
      }
      is Azione.TiroAstrale -> {
        val n = artefattiInGioco(p)
        i.astrale = Astrale.fatto
        if (z.valore <= n) { scrivi("Tiro ${z.valore} su $n artefatti: arriva il Cacciatore Astrale!", Tono.male); aggiungiMostri(mostroDa("astrale"), 1, true) }
        else scrivi("Tiro ${z.valore} su $n artefatti: nessuno ha fiutato la magia.")
      }
      is Azione.Concludi -> concludi(z.esito)
      is Azione.TiroRicompensa -> {
        val ep = i.epilogo ?: return
        i.epilogo = ep.copy(ricompensa = z.dado, premi = emptyMap())
        val r = ricompensa(z.dado)
        if (r.tipo == "mente" || r.tipo == "corpo") for (e in attivi(p)) cambiaOro(e, 300, "ricompensa di campagna")
      }
      is Azione.Premio -> {
        val ep = i.epilogo ?: return
        val e = eroe(z.eroe) ?: return
        if (ep.ricompensa == null || (ep.premi[z.eroe] ?: 0) != 0) return
        i.epilogo = ep.copy(premi = ep.premi + (z.eroe to z.dado))
        val r = ricompensa(ep.ricompensa)
        if (z.dado == 6 && r.tipo == "mente") massimo(e, Cosa.mp, 1)
        if (z.dado == 6 && r.tipo == "corpo") massimo(e, Cosa.bp, 1)
      }
      is Azione.CacciaEsito -> {
        val c = p.campagna ?: return
        c.caccia = if (z.vinta) Caccia.vinta else Caccia.persa
        if (!z.vinta) c.ritorni++
        val e = eroe(z.eroe)
        if (z.vinta && e != null) {
          e.fama++
          e.titolo = if (e.titolo.isNotEmpty()) "${e.titolo}, Flagello" else "Flagello"
          scrivi("${e.nome} riceve il titolo di Flagello e +1 Fama.", Tono.oro)
        }
      }
      is Azione.Citta -> {
        val ep = i.epilogo
        p.cronaca = (p.cronaca + Cronaca(
          i.missione.titolo, ep?.esito ?: EsitoImpresa.ritirata, i.round, i.uccisi.size, p.eroi.filter { it.stato == StatoEroe.caduto }.map { it.nome }, i.indizi, i.registro,
        )).takeLast(40)
        if (ep?.ricompensa == 6) for (e in attivi(p)) if ((ep.premi[e.id] ?: 0) == 0) e.tomi++
        for (e in p.eroi) {
          e.mods = emptyList(); e.cond = emptyList(); e.imparato = false
          if (e.stato == StatoEroe.morente) e.stato = StatoEroe.attivo
          if (e.stato == StatoEroe.attivo) riposa(e)
        }
        p.impresa = null; p.luogo = Luogo.citta; p.emporio = null
      }
      else -> error("Azione non prevista nel dungeon: ${z.a}")
    }
  }

  private fun ferite(i: Impresa, attivo: Eroe?) {
    val d = i.duello ?: return
    val c = contoDuello(p, d)
    val chi = c.ae?.nome ?: c.am?.nome ?: d.att.nome ?: "L'attacco"
    val contro = c.de?.nome ?: c.dm?.nome ?: "nessuno"
    val astrale = c.am?.tipo == "astrale"
    val danno = when {
      c.ferite == 0 -> "Nessun danno."
      astrale -> "${c.ferite} artefatti distrutti."
      else -> "${c.ferite} ${if (c.ferite == 1) "ferita" else "ferite"}."
    }
    scrivi(
      "$chi attacca $contro: ${c.teschi} ${if (c.teschi == 1) "teschio" else "teschi"}, ${c.scudi} ${if (c.scudi == 1) "parata" else "parate"}${if (c.schivata) ", schivata" else ""}. $danno",
      if (c.ferite == 0) null else if (c.de != null) Tono.male else Tono.bene,
    )
    if (c.de != null) {
      c.de.mods = c.de.mods.filter { it.durata != Durata.difesa }
      if (astrale) {
        repeat(c.ferite) { c.de.zaino.firstOrNull { it.eArtefatto }?.let { leva(c.de, it.id); scrivi("Il Cacciatore Astrale distrugge ${it.nome}.", Tono.male) } }
        if (artefattiInGioco(p) == 0) { i.mostri = i.mostri.filter { it.tipo != "astrale" }; scrivi("Senza più artefatti, il Cacciatore Astrale svanisce.", Tono.bene) }
      } else if (c.ferite > 0) cambiaBp(c.de, -c.ferite, chi)
    }
    if (c.dm != null && c.ferite > 0) {
      c.dm.dorme = false
      c.dm.bp = max(0, c.dm.bp - c.ferite)
      c.ae?.let { it.stat.inflitte += c.ferite }
      if (c.dm.bp == 0) uccidi(c.dm, c.ae ?: if (i.fase == Fase.eroe) attivo else null)
    }
    if (c.ae != null && d.att.dadi == null) c.ae.mods = c.ae.mods.filter { it.durata != Durata.attacco }
    if (d.consuma) { if (i.doppio) i.doppio = false else usaAzione() }
    i.mostri.firstOrNull { it.id == c.am?.id }?.let { if (i.fase == Fase.mostri) it.agito = true; it.subito = false }
    i.duello = null
  }

  private fun lancia(i: Impresa, attivo: Eroe?, z: Azione.Lancia) {
    val e = eroe(z.eroe) ?: return
    val c = CARTE_MAGIA.trova(z.carta) ?: return
    if (e.magie.none { it.id == z.carta }) return
    usaMagia(e, z.carta)
    val be = eroe(z.bersaglio)
    val bm = i.mostri.firstOrNull { it.id == z.bersaglio }
    scrivi("${e.nome} lancia ${c.nome}${(be?.nome ?: bm?.nome)?.let { " su $it" } ?: ""}.")
    // Una cura lanciata in punto di morte non costa l'azione.
    if (e.stato == StatoEroe.attivo && e.id == attivo?.id && i.fase == Fase.eroe) usaAzione()
    if (be != null) when (c.tipo) {
      "cura" -> cambiaBp(be, c.cura ?: 4, c.nome)
      "mod" -> c.mod?.let { effetto(listOf(be.id), Effetto("mod", cosa = it.cosa, v = it.v, durata = it.durata), null, c.nome) }
      "vento" -> if (be.id == attivo?.id) i.vento = true else be.mods += Mod(nuovoId(), Cosa.mov, 2, c.nome, Durata.ferita)
    }
    if (bm != null) when (c.tipo) {
      "salta" -> bm.salta = true
      "sonno" -> if (6 in z.dadi) scrivi("${bm.nome} resiste al sonno.") else { bm.dorme = true; scrivi("${bm.nome} si addormenta.", Tono.bene) }
      "danno" -> {
        val f = max(0, (c.danno ?: 1) - z.dadi.count { it >= 5 })
        if (f == 0) scrivi("${bm.nome} resiste.")
        else {
          scrivi("${bm.nome} subisce $f ${if (f == 1) "ferita" else "ferite"}.", Tono.bene)
          bm.dorme = false
          bm.bp = max(0, bm.bp - f)
          e.stat.inflitte += f
          if (bm.bp == 0) uccidi(bm, e)
        }
      }
      "attacco" -> i.duello = nuovoDuello(Combattente(TipoCombattente.eroe, e.id, c.nome, c.dadi ?: 5), Combattente(TipoCombattente.mostro, bm.id))
    }
  }
}

/* ---------- Domande che la guida deve porre prima di andare avanti ---------- */

sealed interface Avviso {
  data class Morente(val eroe: Eroe) : Avviso
  data class Eredita(val eroe: Eroe) : Avviso
  data object Astrale : Avviso
  data class Bottino(val id: String, val eroe: Eroe, val dado: String, val fonte: String) : Avviso
  data class Subito(val mostro: Mostro) : Avviso
}

fun avvisi(p: Partita): List<Avviso> {
  val i = p.impresa?.takeIf { it.epilogo == null } ?: return emptyList()
  return buildList {
    for (e in p.eroi) if (e.stato == StatoEroe.morente) add(Avviso.Morente(e))
    for (e in p.eroi) if (e.stato == StatoEroe.caduto && e.eredita == true) add(Avviso.Eredita(e))
    if (i.astrale == Astrale.tira) add(Avviso.Astrale)
    for (b in i.bottini) p.eroi.firstOrNull { it.id == b.eroe }?.let { add(Avviso.Bottino(b.id, it, b.dado, b.fonte)) }
    if (i.fase == Fase.eroe) for (m in i.mostri) if (m.subito == true) add(Avviso.Subito(m))
  }
}
