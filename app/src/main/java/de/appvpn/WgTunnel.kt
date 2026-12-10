package de.appvpn
import android.content.Context
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayInputStream
class WgTunnel(context: Context) {
 private val backend = GoBackend(context.applicationContext)
 private val tunnel = object : Tunnel {
  override fun getName() = "AppVPN"
  override fun onStateChange(newState: Tunnel.State) = Unit
 }
 fun connect(text: String) {
  val config = Config.parse(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)))
  backend.setState(tunnel, Tunnel.State.UP, config)
 }
 fun disconnect() { backend.setState(tunnel, Tunnel.State.DOWN, null) }
}
