package app.beacon.vpn

import android.content.Context
import app.beacon.data.SharedPrefsProfileRepository
import app.beacon.log.AppJournal
import app.beacon.core.singbox.RoutingPlatform
import app.beacon.core.singbox.SingBoxConfigBuilder
import app.beacon.core.singbox.SingBoxConfigSettings

object AndroidVpnController {
    suspend fun connect(context: Context) {
        val repository = SharedPrefsProfileRepository(context.applicationContext)
        val profile = repository.currentActiveProfile()
            ?: throw IllegalStateException("сначала добавь ключ")
        val settings = repository.currentSettings()
        AppJournal.info("vpn-tile", "building config for quick toggle profile=${profile.name}")
        val config = SingBoxConfigBuilder().build(
            profile = profile,
            settings = SingBoxConfigSettings(
                dnsMode = settings.dnsMode,
                customDnsServers = settings.customDnsServers,
                ipv6Enabled = settings.ipv6Enabled,
                routing = settings.routing.ensureDefaults(),
                platform = RoutingPlatform.Android
            )
        )
        SingBoxVpnGateway(context.applicationContext).connect(config)
    }

    suspend fun disconnect(context: Context) {
        AppJournal.info("vpn-tile", "disconnect requested from quick toggle")
        SingBoxVpnGateway(context.applicationContext).disconnect()
    }
}
