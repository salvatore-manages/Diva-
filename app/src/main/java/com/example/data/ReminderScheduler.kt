package com.example.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

const val REMINDER_CHANNEL_ID = "blue_chaotic_reminders"
private const val EXTRA_MESSAGE = "extra_reminder_message"
private const val EXTRA_APP_NAME = "extra_app_name"

object ReminderScheduler {
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Daily Check-ins",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Funny, chaotic-friendly habit nudges"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showNotificationNow(context: Context, appName: String, message: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${appName.ifBlank { "BLUE" }}!!")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % 10000).toInt(), notification)
        } catch (e: SecurityException) {
            Log.w("ReminderScheduler", "Notification permission denied: ${e.message}")
        }
    }

    fun scheduleDailyReminders(
        context: Context,
        appName: String,
        times: List<String>,
        messages: List<String>
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel previous slots 0..9
        for (i in 0 until 10) {
            val pi = PendingIntent.getBroadcast(
                context,
                500 + i,
                Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
        }

        val pool = messages.ifEmpty { BlueCatalog.DEFAULT_MESSAGES["sassy"].orEmpty() }
        times.take(10).forEachIndexed { idx, timeStr ->
            val parts = timeStr.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return@forEachIndexed
            val min = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, min)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val msg = pool[idx % pool.size]
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(EXTRA_MESSAGE, msg)
                putExtra(EXTRA_APP_NAME, appName)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                500 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pi
                )
            } catch (e: Exception) {
                Log.w("ReminderScheduler", "Failed scheduling reminder $idx: ${e.message}")
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val message = intent.getStringExtra(EXTRA_MESSAGE)
            ?: "BABEEE... TIME TO CHECK IN WITH YOUR STREAK!!"
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "BLUE"
        ReminderScheduler.showNotificationNow(context, appName, message)
    }
}
