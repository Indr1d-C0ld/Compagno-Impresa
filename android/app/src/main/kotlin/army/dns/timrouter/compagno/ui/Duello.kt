package army.dns.timrouter.compagno.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import army.dns.timrouter.compagno.motore.*

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import java.util.Locale
import kotlin.math.roundToInt

private fun perc(q: Double) = "${(q * 100).roundToInt()}%"
fun eroeIn(e: Eroe) = Combattente(TipoCombattente.eroe, e.id)
fun mostroIn(m: Mostro) = Combattente(TipoCombattente.mostro, m.id)

@Composable private fun Lato(volto: String?, chi: String, dadi: Int, conto: Conto, titolo: String, corpo: Int? = null) = Column(verticalArrangement = vano(2), horizontalAlignment = CentroO) {
  if (volto != null) Quadretto("ritratti/$volto") else Box(Modifier.height(72.dp), Centro) { Disegno("icone/trappola-40") }
  TestoStretto(chi, stile = Stili.secco, colore = Vga.sangue)
  Testo("$dadi", stile = Stili.gotico, colore = Vga.sangue)
  TestoStretto("${if (dadi == 1) "dado" else "dadi"} $titolo", colore = Vga.bruno[6])
  if (conto.voci.size > 1) for (v in conto.voci) if (v.attiva) TestoStretto("${v.nome} ${segno(v.v)}")
  conto.fisso?.let { TestoStretto(it) }
  if (corpo != null) TestoStretto("Corpo $corpo", colore = Vga.bruno[6])
}

/** Un combattimento: chi, con che cosa, i due tiri e le ferite. */
@Composable fun Combattimento(p: Partita, d: Duello) {
  val i = p.impresa ?: return
  val g = LocalNegozio.current
  val f = LocalForma.current
  val c = contoDuello(p, d)
  val (ae, am) = c.ae to c.am
  val (de, dm) = c.de to c.dm
  fun cambia(v: (Duello) -> Duello) = g.agisci(Azione.CambiaDuello(v))
  fun chiudi() = g.agisci(Azione.ApriDuello(null))
  val attNome = d.att.nome ?: ae?.nome ?: am?.nome ?: "Attacco"

  if (de == null && dm == null) return Pergamena {
    Titolo2("$attNome attacca. Chi?")
    Azioni {
      if (d.att.tipo != TipoCombattente.eroe) for (e in attivi(p)) Tasto(e.nome, volto = e.ritratto, aSinistra = true) { cambia { it.copy(dif = eroeIn(e)) } }
      else for (m in i.mostri) Tasto(m.nome, volto = ritrattoMostro(m), nota = "Corpo ${m.bp}/${m.bpMax}", aSinistra = true) { cambia { it.copy(dif = mostroIn(m)) } }
    }
    Tasto("Lascia perdere", icona = "annulla") { chiudi() }
  }

  val difeso = de?.nome ?: dm!!.nome
  val tiroA = d.tiroA
  val tiroD = d.tiroD
  val finito = tiroA != null && (tiroD != null || c.dadiD == 0)
  val abbattuto = c.ferite >= c.bp && c.ferite > 0
  val scelteA = c.attacco.voci.filter { it.scelta }
  val scelteD = c.difesa.voci.filter { it.scelta }
  Pergamena {
    Box(Modifier.fillMaxWidth()) {
      Colonne(colonne = 2, vano = if (f.piccolo) 4 else 46, pari = false) {
        Lato(ae?.ritratto ?: am?.let(::ritrattoMostro), attNome, c.dadiA, c.attacco, "attacco")
        Lato(de?.ritratto ?: ritrattoMostro(dm!!), difeso, c.dadiD, c.difesa, "difesa", c.bp)
      }
      if (!f.piccolo) Disegno("icone/attacco-40", Modifier.align(CentroAlto).padding(top = 16.dp))
    }
    if (tiroA == null) {
      val v = c.previsione
      Box(Modifier.fillMaxWidth(), Centro) { TestoStretto("A segno ${perc(v.aSegno)}, in media ${String.format(Locale.ITALIAN, "%.1f", v.media)} ferite.${if (v.abbatte > 0) " ${if (de != null) "Può cadere" else "Abbattuto"}: ${perc(v.abbatte)}." else ""}", stile = Stili.corpo) }
      val armi = ae?.zaino?.filter { it.tipo == TipoOggetto.arma }.orEmpty()
      if (armi.size > 1 && d.att.dadi == null) Fila { for (o in armi) Tasto("${o.nome} (${o.dadi ?: 1})", piccolo = true, premuto = c.w?.id == o.id) { cambia { it.copy(arma = o.id) } } }
      if (scelteA.isNotEmpty() || scelteD.isNotEmpty()) Column {
        for (v in scelteA) Spunta("${v.nome} (${segno(v.v)})", v.attiva, v.nota) { x -> cambia { it.copy(scelteA = it.scelteA + (v.chiave to x)) } }
        for (v in scelteD) Spunta("${v.nome} (${segno(v.v)})", v.attiva, v.nota) { x -> cambia { it.copy(scelteD = it.scelteD + (v.chiave to x)) } }
      }
      Piega("Dadi in più o in meno", aperta = d.manA != 0 || d.manD != 0 || !d.difesa) {
        Passo("Attacco", d.manA, -10, 10, "attacco") { v -> cambia { it.copy(manA = v) } }
        Passo("Difesa", d.manD, -10, 10, "difesa") { v -> cambia { it.copy(manD = v) } }
        Spunta("Il bersaglio non si difende", !d.difesa) { v -> cambia { it.copy(difesa = !v) } }
      }
      key("attacco") { Tiro("$attNome: tira ${dadi(c.dadiA)}", n = c.dadiA, combattimento = true, icona = "attacco", largo = true) { r -> cambia { it.copy(tiroA = r.f) } } }
      Filo("Lascia perdere") { chiudi() }
    } else {
      Column(verticalArrangement = vano(4)) { Nota("Attacco: contano i teschi"); Facce(tiroA, vale = Faccia.teschio) }
      if (!finito) key("difesa") { Tiro("$difeso: difesa, ${dadi(c.dadiD)}", n = c.dadiD, combattimento = true, icona = "difesa", largo = true) { r -> cambia { it.copy(tiroD = r.f) } } }
      else {
        if (!tiroD.isNullOrEmpty()) Column(verticalArrangement = vano(4)) { Nota("Difesa: contano gli scudi ${if (c.para == Faccia.bianco) "bianchi" else "neri"}"); Facce(tiroD, vale = c.para) }
        Box(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Centro) {
          TestoStretto(
            when {
              c.schivata -> "Schivata!"
              c.invulnerabile -> "È invulnerabile"
              c.ferite == 0 -> "Nessuna ferita"
              am?.tipo == "astrale" -> "${c.ferite} ${if (c.ferite == 1) "artefatto distrutto" else "artefatti distrutti"}"
              else -> "${c.ferite} ${if (c.ferite == 1) "ferita" else "ferite"}${if (abbattuto) (if (de != null) ": è a zero!" else ": abbattuto!") else ""}"
            },
            stile = if (f.largo) Stili.gotico else Stili.voce, colore = Vga.sangue,
          )
        }
        Tasto(if (c.ferite > 0) "Segna e continua" else "Continua", Modifier.fillMaxWidth(), icona = "fiducia", tinta = Tinta.oro) { g.agisci(Azione.Ferite) }
        Filo("Tira di nuovo${if (ae != null && haAbilita(ae, "reroll")) " (abilità)" else ""}") { cambia { it.copy(tiroA = null, tiroD = null) } }
      }
    }
  }
}
