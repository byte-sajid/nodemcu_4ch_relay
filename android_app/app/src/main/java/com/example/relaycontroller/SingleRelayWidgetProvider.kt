package com.example.relaycontroller

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

open class SingleRelayWidgetProvider(private val channel: Int) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val cached = RelayRepository.getCachedRelays(context)
        val connected = RelayRepository.snapshot.value.connected
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(
                id,
                buildSingleView(context, channel, cached.getOrElse(channel - 1) { false }, connected)
            )
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = RelayRepository.fetchStatus(context)
                val relays = res.getOrElse { RelayRepository.getCachedRelays(context) }
                RelayAppWidgetProvider.updateAllWidgets(context, relays, res.isSuccess)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun updateAllSingleWidgets(context: Context, relays: List<Boolean>, connected: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(
                1 to Relay1WidgetProvider::class.java,
                2 to Relay2WidgetProvider::class.java,
                3 to Relay3WidgetProvider::class.java,
                4 to Relay4WidgetProvider::class.java
            )
            for ((channel, clazz) in providers) {
                val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
                if (ids.isEmpty()) continue
                val isOn = relays.getOrElse(channel - 1) { false }
                val views = buildSingleView(context, channel, isOn, connected)
                for (id in ids) {
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private fun buildSingleView(
            context: Context,
            channel: Int,
            isOn: Boolean,
            connected: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_single_relay)
            val names = RelayRepository.getRelayNames(context)
            val label = names.getOrElse(channel - 1) { "Relay $channel" }

            views.setTextViewText(R.id.single_widget_name, label)
            views.setTextViewText(
                R.id.single_widget_state,
                if (isOn) "ON" else "OFF"
            )
            views.setInt(
                R.id.single_widget_root,
                "setBackgroundResource",
                if (isOn) R.drawable.widget_btn_on else R.drawable.widget_btn_off
            )
            views.setTextColor(
                R.id.single_widget_name,
                if (isOn) Color.WHITE else Color.parseColor("#E2E8F0")
            )
            views.setTextColor(
                R.id.single_widget_state,
                when {
                    isOn -> Color.parseColor("#E0F2FE")
                    !connected -> Color.parseColor("#FCA5A5")
                    else -> Color.parseColor("#94A3B8")
                }
            )

            val toggleIntent = Intent(context, RelayActionReceiver::class.java).apply {
                action = RelayActionReceiver.ACTION_TOGGLE_RELAY
                putExtra(RelayActionReceiver.EXTRA_CHANNEL, channel)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                400 + channel,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.single_widget_root, pi)

            return views
        }
    }
}

class Relay1WidgetProvider : SingleRelayWidgetProvider(1)
class Relay2WidgetProvider : SingleRelayWidgetProvider(2)
class Relay3WidgetProvider : SingleRelayWidgetProvider(3)
class Relay4WidgetProvider : SingleRelayWidgetProvider(4)
