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

class RelayAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val cached = RelayRepository.getCachedRelays(context)
        val snap = RelayRepository.snapshot.value
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(
                widgetId,
                buildRemoteViews(context, cached, snap.connected)
            )
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = RelayRepository.fetchStatus(context)
                val relays = res.getOrElse { RelayRepository.getCachedRelays(context) }
                updateAllWidgets(context, relays, res.isSuccess)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun updateAllWidgets(context: Context, relays: List<Boolean>, connected: Boolean) {
            SingleRelayWidgetProvider.updateAllSingleWidgets(context, relays, connected)

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, RelayAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val views = buildRemoteViews(context, relays, connected)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            relays: List<Boolean>,
            connected: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_relay_control)
            val names = RelayRepository.getRelayNames(context)
            val activeCount = relays.count { it }

            views.setTextViewText(
                R.id.widget_title,
                if (connected) "NodeMCU • $activeCount/4 ON" else "NodeMCU • Offline"
            )
            views.setTextColor(
                R.id.widget_title,
                if (connected) Color.parseColor("#E2E8F0") else Color.parseColor("#FCA5A5")
            )

            val openAppIntent = PendingIntent.getActivity(
                context,
                200,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)

            views.setOnClickPendingIntent(
                R.id.widget_btn_sync,
                broadcastIntent(context, RelayActionReceiver.ACTION_SYNC, 201)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_all_off,
                broadcastIntent(context, RelayActionReceiver.ACTION_ALL_OFF, 202)
            )

            val buttonIds = listOf(
                R.id.widget_relay_1,
                R.id.widget_relay_2,
                R.id.widget_relay_3,
                R.id.widget_relay_4
            )

            buttonIds.forEachIndexed { index, btnId ->
                val isOn = relays.getOrElse(index) { false }
                val shortName = names[index].take(10)
                views.setTextViewText(btnId, "$shortName\n${if (isOn) "ON" else "OFF"}")
                views.setInt(
                    btnId,
                    "setBackgroundResource",
                    if (isOn) R.drawable.widget_btn_on else R.drawable.widget_btn_off
                )
                views.setTextColor(
                    btnId,
                    if (isOn) Color.parseColor("#FFFFFF") else Color.parseColor("#CBD5E1")
                )

                val toggleIntent = Intent(context, RelayActionReceiver::class.java).apply {
                    action = RelayActionReceiver.ACTION_TOGGLE_RELAY
                    putExtra(RelayActionReceiver.EXTRA_CHANNEL, index + 1)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    210 + index,
                    toggleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(btnId, pi)
            }

            return views
        }

        private fun broadcastIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, RelayActionReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
