package com.example.relaycontroller

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

open class RelayQuickTileService(private val channel: Int) : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val cached = RelayRepository.getCachedRelays(applicationContext)
        updateTileUi(
            isOn = cached.getOrElse(channel - 1) { false },
            connected = RelayRepository.snapshot.value.connected
        )

        scope.launch {
            val res = RelayRepository.fetchStatus(applicationContext)
            val relays = res.getOrElse { RelayRepository.getCachedRelays(applicationContext) }
            updateTileUi(
                isOn = relays.getOrElse(channel - 1) { false },
                connected = res.isSuccess
            )
            RelayAppWidgetProvider.updateAllWidgets(applicationContext, relays, res.isSuccess)
        }
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        val currentOn = RelayRepository.getCachedRelays(applicationContext)
            .getOrElse(channel - 1) { false }
        val targetOn = !currentOn

        tile.state = Tile.STATE_UNAVAILABLE
        tile.updateTile()

        scope.launch {
            val res = RelayRepository.toggleRelay(applicationContext, channel, targetOn)
            val relays = res.getOrElse { RelayRepository.getCachedRelays(applicationContext) }
            updateTileUi(
                isOn = relays.getOrElse(channel - 1) { false },
                connected = res.isSuccess
            )
            RelayNotificationHelper.showOrUpdate(applicationContext, relays, res.isSuccess)
            RelayAppWidgetProvider.updateAllWidgets(applicationContext, relays, res.isSuccess)
        }
    }

    private fun updateTileUi(isOn: Boolean, connected: Boolean) {
        val tile = qsTile ?: return
        val names = RelayRepository.getRelayNames(applicationContext)
        tile.label = names.getOrElse(channel - 1) { "Relay $channel" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !connected -> "Offline"
                isOn -> "ON"
                else -> "OFF"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_launcher)
        tile.state = if (connected && isOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}

class Relay1TileService : RelayQuickTileService(1)
class Relay2TileService : RelayQuickTileService(2)
class Relay3TileService : RelayQuickTileService(3)
class Relay4TileService : RelayQuickTileService(4)
