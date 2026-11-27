package com.example.relaycontroller

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RelayScheduleReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_RUN_SCHEDULE = "com.example.relaycontroller.ACTION_RUN_SCHEDULE"
        const val EXTRA_CHANNEL = "extra_channel"
        const val EXTRA_TURN_ON = "extra_turn_on"
        const val EXTRA_LABEL = "extra_label"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_SCHEDULE) return
        val appContext = context.applicationContext
        val channel = intent.getIntExtra(EXTRA_CHANNEL, 0)
        val turnOn = intent.getBooleanExtra(EXTRA_TURN_ON, false)
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Schedule"

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                RelayRepository.appendLog("Schedule \"$label\" triggered")
                val locked = RelayRepository.getLockedChannels(appContext)
                val result = if (channel == 0) {
                    if (locked.any { it }) {
                        RelayRepository.applyPattern(appContext, List(4) { turnOn })
                    } else {
                        RelayRepository.setAllRelays(appContext, turnOn)
                    }
                } else if (channel in 1..4 && !locked[channel - 1]) {
                    RelayRepository.toggleRelay(appContext, channel, turnOn)
                } else {
                    Result.success(RelayRepository.getCachedRelays(appContext))
                }
                val relays = result.getOrElse { RelayRepository.getCachedRelays(appContext) }
                RelayAppWidgetProvider.updateAllWidgets(appContext, relays, result.isSuccess)
                RelayNotificationHelper.showOrUpdate(appContext, relays, result.isSuccess)
            } finally {
                pending.finish()
            }
        }
    }
}
