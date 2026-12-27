package com.example.systemhelper

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class StealthNotifService : NotificationListenerService() {

    private val channelId = "decoy_alerts"

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!StealthState.isDecoyActive) return
        if (sbn.packageName !in StealthState.getSilencedPackages(this)) return
        if (sbn.id == 999 && sbn.packageName == packageName) return

        cancelNotification(sbn.key)
        StealthState.pendingIgAlerts++
        showWaitingNotification()
    }

    private fun showWaitingNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "System Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, DecoyPinActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("An app is waiting")
            .setContentText("Tap to verify")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(999, notif)
    }
}
