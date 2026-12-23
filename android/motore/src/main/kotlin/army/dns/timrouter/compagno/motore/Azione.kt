package army.dns.timrouter.compagno.motore

/**
 * Tutto ciò che si può fare a una partita. `a` è il nome che la stessa azione ha nella versione web.
 * Le azioni `Cambia…` portano una funzione che riceve la scheda com'è adesso e restituisce quella nuova.
 */
sealed class Azione(val a: String, val id: String = "") {
  /* Partita e preparazione */
  class CambiaOpzioni(val v: (Opzioni) -> Opzioni) : Azione("opzioni")
  class Rinomina(val nome: String) : Azione("rinomina")
  class CambiaBozza(val v: (Bozza) -> Bozza) : Azione("bozza")
  class Prepara(val tipo: TipoBozza) : Azione("prepara")
  data object LasciaBozza : Azione("lascia-bozza")
  class EroeNuovo(val classe: String) : Azione("eroe-nuovo")
  class EroeTogli(val eroe: String) : Azione("eroe-togli", eroe)
  class CambiaEroe(val eroe: String, val nota: String? = null, val v: (Eroe) -> Eroe) : Azione("eroe", eroe)
  class CambiaScuole(val eroe: String, val scuole: List<Scuola>) : Azione("scuole", eroe)
  data object Entra : Azione("entra")

  /* Turno di un eroe */
  class MovTira(val dadi: List<Int>) : Azione("mov-tira")
  class MovPassi(val n: Int) : Azione("mov-passi")
  data object MovFine : Azione("mov-fine")
  class Agisce(val testo: String) : Azione("azione")
  data object TurnoFine : Azione("turno-fine")
  class CambiaProcedura(val v: Procedura?) : Azione("procedura")
  data object PortaStanza : Azione("porta-stanza")
  data object StanzaAperta : Azione("stanza-aperta")
  data object PortaCorridoio : Azione("porta-corridoio")
  data object CorridoioFatto : Azione("corridoio-fatto")
  class CercaMobile(val stanza: String?, val arredo: String?, val mobile: String) : Azione("cerca-mobile")
  class MobileTiro(val tiro: Int) : Azione("mobile-tiro")
  class Voci(val aggiungi: List<Effetto>, val chiudi: Int? = null) : Azione("voci")
  class MobileFatto(val ancora: Boolean) : Azione("mobile-fatto")
  class CercaTesoro(val stanza: String?) : Azione("cerca-tesoro")
  class PortaSegreta(val stanza: String?, val trovata: Boolean) : Azione("porta-segreta")
  class CambiaStanza(val stanza: String, val v: (Stanza) -> Stanza) : Azione("stanza", stanza)
  class ArredoMetti(val stanza: String, val tipo: String) : Azione("arredo")
  class ArredoTogli(val stanza: String, val arredo: String) : Azione("arredo-togli", arredo)
  class Indizi(val n: Int) : Azione("indizi")
  class CambiaMissione(val v: (Missione) -> Missione) : Azione("missione")

  /* Mostri ed eventi */
  class MettiMostri(val m: NuovoMostro, val n: Int, val subito: Boolean = false) : Azione("mostro")
  class CambiaMostro(val mostro: String, val v: (Mostro) -> Mostro) : Azione("mostro-cambia", mostro)
  class MostroVia(val mostro: String) : Azione("mostro-via", mostro)
  class MostroAgito(val mostro: String) : Azione("mostro-agito", mostro)
  data object MostriFine : Azione("mostri-fine")
  class EventoTiro(val n: Int) : Azione("evento-tiro")
  class EventoCarta(val carta: String?) : Azione("evento-carta")
  data object EventoRisolto : Azione("evento-risolto")

  /* Combattimento, magie ed effetti */
  class ApriDuello(val v: Duello?) : Azione("duello")
  class CambiaDuello(val v: (Duello) -> Duello) : Azione("duello-cambia")
  data object Ferite : Azione("ferite")
  class Lancia(val eroe: String, val carta: String, val bersaglio: String?, val dadi: List<Int> = emptyList()) : Azione("lancia")
  class ScartaMagia(val eroe: String, val carta: String, val fonte: String) : Azione("scarta-magia")
  class Applica(val eroi: List<String>, val e: Effetto, val fonte: String, val valore: Int? = null, val chiudi: Int? = null) : Azione("effetto")
  class FonteChiudi(val n: Int) : Azione("fonte-chiudi")
  class TiroCondizione(val eroe: String, val cond: String, val dado: Int, val faccia: Faccia? = null) : Azione("condizione")
  class CondizioneVia(val eroe: String, val cond: String) : Azione("condizione-via")
  class ModVia(val eroe: String, val mod: String) : Azione("mod-via")

  /* Oggetti e abilità */
  class Prendi(val eroe: String, val o: Oggetto, val usa: Boolean = false) : Azione("prendi")
  class Togli(val eroe: String, val oggetto: String) : Azione("togli")
  class Passa(val da: String, val al: String, val oggetto: String) : Azione("passa")
  class Impugna(val eroe: String, val oggetto: String) : Azione("impugna")
  class Bevi(val eroe: String, val oggetto: String, val valore: Int? = null) : Azione("bevi")
  class AbilitaUsa(val eroe: String, val abilita: String) : Azione("abilita-usa", abilita)

  /* Ciò che non può aspettare, e la fine */
  class Cade(val eroe: String) : Azione("cade")
  class Eredita(val eroe: String, val al: String?) : Azione("eredita")
  class RiscuotiBottino(val bottino: String, val valore: Int) : Azione("bottino", bottino)
  class TiroAstrale(val valore: Int) : Azione("astrale")
  class Concludi(val esito: EsitoImpresa) : Azione("concludi")
  class TiroRicompensa(val dado: Int) : Azione("ricompensa")
  class Premio(val eroe: String, val dado: Int) : Azione("premio")
  class CacciaEsito(val vinta: Boolean, val eroe: String? = null) : Azione("caccia-esito")

  /* Città */
  data object Citta : Azione("citta")
  class Compra(val eroe: String, val o: Oggetto, val prezzo: Int) : Azione("compra")
  class Vendi(val eroe: String, val oggetto: String, val prezzo: Int) : Azione("vendi")
  class Impara(val eroe: String, val abilita: String, val nome: String, val nota: String, val prezzo: Int, val tomo: Boolean = false) : Azione("impara", abilita)
  class Dimentica(val eroe: String, val abilita: String) : Azione("dimentica", abilita)
  class Emporio(val pezzi: Int) : Azione("emporio")
  class Rimpiazza(val eroe: String, val torna: Boolean) : Azione("rimpiazza")
  class Ritira(val eroe: String) : Azione("ritira")
}
