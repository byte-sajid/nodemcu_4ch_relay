package com.example.relaycontroller

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RelayActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_RELAY = "com.example.relaycontroller.ACTION_TOGGLE_RELAY"
        const val ACTION_ALL_ON = "com.example.relaycontroller.ACTION_ALL_ON"
        const val ACTION_ALL_OFF = "com.example.relaycontroller.ACTION_ALL_OFF"
        const val ACTION_SYNC = "com.example.relaycontroller.ACTION_SYNC"
        const val EXTRA_CHANNEL = "extra_channel"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = when (intent.action) {
                    ACTION_TOGGLE_RELAY -> {
                        val channel = intent.getIntExtra(EXTRA_CHANNEL, 1).coerceIn(1, 4)
                        val cached = RelayRepository.getCachedRelays(appContext)
                        val targetState = !cached[channel - 1]
                        RelayRepository.toggleRelay(appContext, channel, targetState)
                    }
                    ACTION_ALL_ON -> RelayRepository.setAllRelays(appContext, true)
                    ACTION_ALL_OFF -> RelayRepository.setAllRelays(appContext, false)
                    ACTION_SYNC -> RelayRepository.fetchStatus(appContext)
                    else -> RelayRepository.fetchStatus(appContext)
                }

                val relays = result.getOrElse { RelayRepository.getCachedRelays(appContext) }
                val connected = result.isSuccess

                RelayNotificationHelper.showOrUpdate(appContext, relays, connected)
                RelayAppWidgetProvider.updateAllWidgets(appContext, relays, connected)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
