package com.example.swansevents

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class EventReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        val eventName = intent.getStringExtra("event_name")
            ?: "Your upcoming event"

        val reminderType = intent.getStringExtra("reminder_type")
            ?: "soon"

        val channelId = "event_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Event reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            val manager = context.getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Upcoming event")
            .setContentText("$eventName is coming up $reminderType.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val notificationId = intent.data?.toString()?.hashCode()
            ?: System.currentTimeMillis().toInt()

        try {
            NotificationManagerCompat.from(context).notify(
                notificationId,
                notification
            )
        } catch (_: SecurityException) {
            // Notification permission has not been granted.
        }
    }
}
