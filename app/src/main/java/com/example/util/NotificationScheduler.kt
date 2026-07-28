package com.example.util

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Worry Time Reminder"
        val message = intent.getStringExtra("message") ?: "Keep your mind clear. Let's process your thoughts together."
        NotificationScheduler.showNotification(context, title, message)
    }
}

object NotificationScheduler {
    private const val CHANNEL_ID = "worry_time_reminders"
    private const val CHANNEL_NAME = "Worry Time Reminders"
    private const val CHANNEL_DESC = "Notifications reminding you of your daily scheduled reflection session."

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, title: String, message: String) {
        createNotificationChannel(context)
        
        // Launcher Activity Intent
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            // Signal to MainActivity to open Worry Session immediately
            putExtra("navigate_to_session", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Generate a simple system notification icon or fallback to launcher round icon
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // Safe standard system icon
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), builder.build())
        Log.d("NotificationScheduler", "Showed notification: $title")
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleWorryTimeAlarm(context: Context, timeString: String) {
        // Parse timeString "HH:MM"
        val parts = timeString.split(":")
        if (parts.size != 2) return
        val hour = parts[0].toIntOrNull() ?: 18
        val minute = parts[1].toIntOrNull() ?: 0

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Reminder 30 mins before
        val reminderCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            add(Calendar.MINUTE, -30)
            if (before(Calendar.getInstance())) {
                add(Calendar.DATE, 1)
            }
        }

        // Worry Session Alarm
        val sessionCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DATE, 1)
            }
        }

        // 30 mins Reminder Intent
        val reminderIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("title", "Your Worry Session Starts Soon")
            putExtra("message", "Your reflection session starts in 30 minutes. Take a peaceful breath.")
        }
        val reminderPI = PendingIntent.getBroadcast(
            context,
            1001,
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Session Intent
        val sessionIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("title", "It's Worry Time")
            putExtra("message", "Time for your scheduled Worry Session. Let's process today's thoughts.")
        }
        val sessionPI = PendingIntent.getBroadcast(
            context,
            1002,
            sessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                reminderCalendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                reminderPI
            )
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                sessionCalendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                sessionPI
            )
            Log.d("NotificationScheduler", "Scheduled reminders for Worry Time: $timeString")
        } catch (e: Exception) {
            Log.e("NotificationScheduler", "Error scheduling alarm: ${e.message}")
        }
    }
}
