package com.example.relaycontroller

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object RelayNotificationHelper {
    const val CHANNEL_ID = "relay_quick_control_channel"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Relay Quick Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Dismissible quick controls for individual NodeMCU relays"
                setShowBadge(false)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun showOrUpdate(context: Context, relays: List<Boolean>, connected: Boolean) {
        if (!RelayRepository.isNotificationEnabled(context)) {
            cancel(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val compactView = buildRemoteViews(
            context = context,
            layoutId = R.layout.notification_relay_control,
            relays = relays,
            connected = connected,
            expanded = false
        )
        val expandedView = buildRemoteViews(
            context = context,
            layoutId = R.layout.notification_relay_expanded,
            relays = relays,
            connected = connected,
            expanded = true
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setContentIntent(openAppIntent)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun buildRemoteViews(
        context: Context,
        layoutId: Int,
        relays: List<Boolean>,
        connected: Boolean,
        expanded: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val names = RelayRepository.getRelayNames(context)
        val activeCount = relays.count { it }

        views.setTextViewText(
            R.id.notif_title,
            if (connected) {
                "NodeMCU • $activeCount/4 Active"
            } else {
                "NodeMCU • Offline (${RelayRepository.getIp(context)})"
            }
        )

        val buttonIds = listOf(
            R.id.notif_relay_1,
            R.id.notif_relay_2,
            R.id.notif_relay_3,
            R.id.notif_relay_4
        )

        buttonIds.forEachIndexed { index, btnId ->
            val isOn = relays.getOrElse(index) { false }
            val shortName = names[index].take(8)
            val label = if (expanded) {
                "$shortName\n${if (isOn) "ON" else "OFF"}"
            } else {
                "R${index + 1} ${if (isOn) "ON" else "OFF"}"
            }

            views.setTextViewText(btnId, label)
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
                310 + index,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(btnId, pi)
        }

        if (expanded) {
            views.setOnClickPendingIntent(
                R.id.notif_btn_all_on,
                actionPendingIntent(context, RelayActionReceiver.ACTION_ALL_ON, 301)
            )
            views.setOnClickPendingIntent(
                R.id.notif_btn_all_off,
                actionPendingIntent(context, RelayActionReceiver.ACTION_ALL_OFF, 302)
            )
            views.setOnClickPendingIntent(
                R.id.notif_btn_sync,
                actionPendingIntent(context, RelayActionReceiver.ACTION_SYNC, 303)
            )
        }

        return views
    }

    private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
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
