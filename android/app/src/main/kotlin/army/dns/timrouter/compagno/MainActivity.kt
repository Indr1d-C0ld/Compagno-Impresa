package army.dns.timrouter.compagno

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import army.dns.timrouter.compagno.deposito.Negozio
import army.dns.timrouter.compagno.ui.App
import army.dns.timrouter.compagno.ui.Arte

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
    super.onCreate(savedInstanceState)
    Arte.apri(this)
    val negozio = Negozio.di(this)
    Negozio.sorveglia(this)
    setContent { App(negozio) }
  }
}
