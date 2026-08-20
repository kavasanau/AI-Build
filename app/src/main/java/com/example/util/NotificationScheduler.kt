package com.example.util

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.local.WorryScheduleEntity
import java.text.SimpleDateFormat
import java.util.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: "com.example.action.WORRY_REMINDER"
        Log.d("AlarmReceiver", "Received action: $action")

        when (action) {
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.MY_PACKAGE_REPLACED" -> {
                // Device rebooted: restore notification channel
                NotificationScheduler.createNotificationChannel(context)
            }
            "com.example.action.SNOOZE_10" -> {
                val notificationId = intent.getIntExtra("notification_id", NotificationScheduler.NOTIFICATION_ID_SESSION)
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(notificationId)

                // Schedule snooze alarm 10 minutes from now
                val snoozeTime = System.currentTimeMillis() + (10 * 60 * 1000)
                NotificationScheduler.scheduleSnoozeAlarm(context, snoozeTime)
            }
            "com.example.action.WORRY_REMINDER",
            "com.example.action.WORRY_START" -> {
                val title = intent.getStringExtra("title") ?: "🌿 Gentle Worry Time Reminder"
                val message = intent.getStringExtra("message") ?: "Your scheduled reflection session is starting soon. Find your calm space."
                val zone = intent.getStringExtra("zone") ?: "Living Room"
                val duration = intent.getIntExtra("duration", 20)
                val isAdvance = intent.getBooleanExtra("is_advance", true)

                NotificationScheduler.showGentleReminderNotification(
                    context = context,
                    title = title,
                    message = message,
                    zone = zone,
                    durationMinutes = duration,
                    isAdvanceNotice = isAdvance
                )
            }
            else -> {
                val title = intent.getStringExtra("title") ?: "🌿 Worry Time Reminder"
                val message = intent.getStringExtra("message") ?: "Time for your daily reflection session."
                NotificationScheduler.showGentleReminderNotification(
                    context = context,
                    title = title,
                    message = message
                )
            }
        }
    }
}

object NotificationScheduler {
    const val CHANNEL_ID = "worry_time_gentle_reminders"
    private const val CHANNEL_NAME = "Worry Time Gentle Reminders"
    private const val CHANNEL_DESC = "Gentle, mindful notifications when your scheduled reflection session is about to begin."

    const val NOTIFICATION_ID_REMINDER = 1001
    const val NOTIFICATION_ID_SESSION = 1002
    const val NOTIFICATION_ID_SNOOZE = 1003
    const val NOTIFICATION_ID_TEST = 1004

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = 0xFF6B8AFD.toInt()
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
                setSound(soundUri, audioAttributes)
                setShowBadge(true)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun showGentleReminderNotification(
        context: Context,
        title: String,
        message: String,
        zone: String = "Living Room",
        durationMinutes: Int = 20,
        isAdvanceNotice: Boolean = true,
        notificationId: Int = if (isAdvanceNotice) NOTIFICATION_ID_REMINDER else NOTIFICATION_ID_SESSION
    ) {
        createNotificationChannel(context)

        // Main Tap Intent -> Open Worry Session Tab in MainActivity
        val openSessionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("navigate_to_session", true)
            putExtra("target_zone", zone)
        }
        val openSessionPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 10,
            openSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 1: "Begin Session" Intent
        val startSessionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("navigate_to_session", true)
            putExtra("auto_start_timer", true)
        }
        val startSessionPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 20,
            startSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 2: "1-Min Breath" Intent
        val breatheIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("navigate_to_session", true)
            putExtra("open_breathing", true)
        }
        val breathePendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 30,
            breatheIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 3: "Snooze 10m" Broadcast Intent
        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.SNOOZE_10"
            putExtra("notification_id", notificationId)
            putExtra("zone", zone)
            putExtra("duration", durationMinutes)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 40,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subText = if (isAdvanceNotice) "Starts soon • $zone" else "Active • $zone (${durationMinutes}m)"

        val bigText = buildString {
            append(message)
            if (zone.isNotBlank()) {
                append("\n📍 Designated Zone: $zone")
            }
            append("\n⏱️ Planned Duration: $durationMinutes min")
            append("\n💡 Tip: Take 3 grounding breaths before opening your parked thoughts.")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setSubText(subText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(bigText)
                    .setSummaryText("Mindful Worry Reflection")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openSessionPendingIntent)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_media_play, "Reflect Now", startSessionPendingIntent)
            .addAction(android.R.drawable.ic_dialog_info, "Grounding Breath", breathePendingIntent)
            .addAction(android.R.drawable.ic_popup_sync, "Snooze 10m", snoozePendingIntent)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
        Log.d("NotificationScheduler", "Gentle reminder displayed (id=$notificationId): $title")
    }

    /**
     * Sends an immediate test reminder for instant user preview & feedback.
     */
    fun sendTestNotification(context: Context, advanceMinutes: Int = 15, zone: String = "Living Room") {
        val title = "🌿 Worry Time in $advanceMinutes Mins"
        val message = "Your scheduled reflection session at $zone is coming up soon. You can safely park new thoughts until then."
        showGentleReminderNotification(
            context = context,
            title = title,
            message = message,
            zone = zone,
            durationMinutes = 20,
            isAdvanceNotice = true,
            notificationId = NOTIFICATION_ID_TEST
        )
    }

    /**
     * Schedules a Snooze notification exactly 10 minutes in the future.
     */
    @SuppressLint("ScheduleExactAlarm")
    fun scheduleSnoozeAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.WORRY_START"
            putExtra("title", "⏳ Snooze Finished: Time to Reflect")
            putExtra("message", "Your 10-minute snooze is complete. Let's process your parked thoughts together.")
            putExtra("is_advance", false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_SNOOZE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            Log.d("NotificationScheduler", "Snooze alarm set for $triggerAtMillis")
        } catch (e: Exception) {
            Log.e("NotificationScheduler", "Failed to set snooze alarm: ${e.message}")
        }
    }

    /**
     * Schedules alarms for daily worry time based on timeString (HH:mm) and advance notice.
     */
    @SuppressLint("ScheduleExactAlarm")
    fun scheduleWorryTimeAlarm(
        context: Context,
        timeString: String,
        advanceMinutes: Int = 15,
        zone: String = "Living Room",
        durationMinutes: Int = 20
    ) {
        val parts = timeString.split(":")
        if (parts.size != 2) return
        val hour = parts[0].toIntOrNull() ?: 18
        val minute = parts[1].toIntOrNull() ?: 0

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 1. Advance Reminder Calendar (e.g. 15 mins before)
        val reminderCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -advanceMinutes)
            if (before(Calendar.getInstance())) {
                add(Calendar.DATE, 1)
            }
        }

        // 2. Start Time Calendar
        val sessionCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DATE, 1)
            }
        }

        // Advance reminder intent
        val reminderIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.WORRY_REMINDER"
            putExtra("title", "🌿 Worry Time in $advanceMinutes Mins")
            putExtra("message", "Your reflection slot begins at ${formatTime(hour, minute)} in $zone. Take a deep breath.")
            putExtra("zone", zone)
            putExtra("duration", durationMinutes)
            putExtra("is_advance", true)
        }
        val reminderPI = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_REMINDER,
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Session start intent
        val sessionIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.WORRY_START"
            putExtra("title", "✨ It's Worry Time ($zone)")
            putExtra("message", "Time for your scheduled $durationMinutes-minute Worry Session. Let's process today's thoughts.")
            putExtra("zone", zone)
            putExtra("duration", durationMinutes)
            putExtra("is_advance", false)
        }
        val sessionPI = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_SESSION,
            sessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (advanceMinutes > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminderCalendar.timeInMillis,
                        reminderPI
                    )
                } else {
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        reminderCalendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY,
                        reminderPI
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    sessionCalendar.timeInMillis,
                    sessionPI
                )
            } else {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    sessionCalendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    sessionPI
                )
            }

            Log.d("NotificationScheduler", "Scheduled Worry Time alarms for $timeString (advance=$advanceMinutes min)")
        } catch (e: Exception) {
            Log.e("NotificationScheduler", "Error scheduling alarm: ${e.message}")
        }
    }

    /**
     * Cancels all scheduled reminder alarms.
     */
    fun cancelAllReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val reminderIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.WORRY_REMINDER"
        }
        val reminderPI = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_REMINDER,
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sessionIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.action.WORRY_START"
        }
        val sessionPI = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_SESSION,
            sessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(reminderPI)
        alarmManager.cancel(sessionPI)
        Log.d("NotificationScheduler", "Cancelled all worry time alarms.")
    }

    private fun formatTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }
}

