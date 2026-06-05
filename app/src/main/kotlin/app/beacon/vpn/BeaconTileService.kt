package app.beacon.vpn

import android.content.Intent
import android.net.VpnService
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.beacon.MainActivity
import app.beacon.log.AppJournal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BeaconTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val status = BeaconVpnEvents.state.value.status
        when (status) {
            VpnStatus.Connected, VpnStatus.Connecting -> {
                scope.launch {
                    runCatching { AndroidVpnController.disconnect(applicationContext) }
                        .onFailure { AppJournal.error("vpn-tile", "disconnect failed: ${it.message}") }
                    updateTile()
                }
            }
            VpnStatus.Disconnected, VpnStatus.Disconnecting -> {
                if (VpnService.prepare(this) != null) {
                    AppJournal.info("vpn-tile", "vpn permission required, opening activity")
                    startActivityAndCollapseCompat(MainActivity.connectFromTileIntent(this))
                } else {
                    scope.launch {
                        runCatching { AndroidVpnController.connect(applicationContext) }
                            .onFailure { AppJournal.error("vpn-tile", "connect failed: ${it.message}") }
                        updateTile()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, app.beacon.R.drawable.ic_beacon_tile)
        when (BeaconVpnEvents.state.value.status) {
            VpnStatus.Connected -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "Beacon: VPN вкл"
                tile.subtitle = "Нажми, чтобы отключить"
            }
            VpnStatus.Connecting -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.label = "Beacon: подключение"
                tile.subtitle = "Подожди..."
            }
            VpnStatus.Disconnecting -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.label = "Beacon: отключение"
                tile.subtitle = "Подожди..."
            }
            VpnStatus.Disconnected -> {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Beacon: VPN выкл"
                tile.subtitle = "Нажми, чтобы подключить"
            }
        }
        tile.updateTile()
    }

    @Suppress("DEPRECATION")
    private fun startActivityAndCollapseCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(android.app.PendingIntent.getActivity(
                this,
                1001,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            ))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
