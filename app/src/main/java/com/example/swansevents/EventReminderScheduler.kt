package com.example.swansevents

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Locale
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth

object EventReminderScheduler {

    fun scheduleReminders(
        context: Context,
        eventId: String,
        eventName: String,
        startTime: String
    ) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
            ?: return

        val dateFormats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )

        val eventDate = dateFormats.firstNotNullOfOrNull { format ->
            try {
                SimpleDateFormat(format, Locale.getDefault()).apply {
                    isLenient = false
                }.parse(startTime)
            } catch (_: Exception) {
                null
            }
        } ?: return

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        val reminderOffsets = listOf(
            24 * 60 * 60 * 1000L to "24 hours before",
            60 * 60 * 1000L to "1 hour before"
        )

        reminderOffsets.forEachIndexed { index, (offset, reminderType) ->

            val reminderTime = eventDate.time - offset

            if (reminderTime > System.currentTimeMillis()) {

                val intent = Intent(
                    context,
                    EventReminderReceiver::class.java
                ).apply {
                    putExtra("event_name", eventName)
                    putExtra("reminder_type", reminderType)
                    data = Uri.parse("swansEvents://reminder/$userId/$eventId/$index")
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    eventId.hashCode() * 10 + index,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )

                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            }
        }
    }

    fun cancelReminders(
        context: Context,
        eventId: String
    ) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
            ?: return

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        repeat(2) { index ->

            val intent = Intent(
                context,
                EventReminderReceiver::class.java
            ).apply {
                data = Uri.parse("swansEvents://reminder/$userId/$eventId/$index")
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                eventId.hashCode() * 10 + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}