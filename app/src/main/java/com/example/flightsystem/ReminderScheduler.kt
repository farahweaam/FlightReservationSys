
package com.example.flightsystem

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

class ReminderScheduler(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "flymate_reminders"
        const val CHANNEL_NAME = "FlyMate Reminders"

        const val EXTRA_REMINDER_ID = "reminderId"
        const val EXTRA_RESERVATION_ID = "reservationId"
        const val EXTRA_TITLE = "title"
        const val EXTRA_DESCRIPTION = "description"

        private const val PREFS = "flymate_reminders"
        private const val REMINDERS_KEY = "scheduled_reminders"
    }

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for upcoming flights"
            }

            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(
        reminderId: Int,
        reservationId: Int,
        title: String,
        description: String,
        triggerAtMillis: Long
    ) {
        require(triggerAtMillis > System.currentTimeMillis()) {
            "Reminder time must be in the future."
        }

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            throw SecurityException("Exact alarm access is not enabled.")
        }

        val reminder = JSONObject().apply {
            put(EXTRA_REMINDER_ID, reminderId)
            put(EXTRA_RESERVATION_ID, reservationId)
            put(EXTRA_TITLE, title)
            put(EXTRA_DESCRIPTION, description)
            put("triggerAtMillis", triggerAtMillis)
        }

        saveReminder(reminderId, reminder)
        setAlarm(reminder)
    }

    private fun setAlarm(reminder: JSONObject) {
        val reminderId = reminder.getInt(EXTRA_REMINDER_ID)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(
                EXTRA_RESERVATION_ID,
                reminder.getInt(EXTRA_RESERVATION_ID)
            )
            putExtra(EXTRA_TITLE, reminder.getString(EXTRA_TITLE))
            putExtra(EXTRA_DESCRIPTION, reminder.getString(EXTRA_DESCRIPTION))
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.getLong("triggerAtMillis"),
            pendingIntent
        )
    }

    fun cancelReminder(reminderId: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val reminders = getSavedReminders()

        reminders.remove(reminderId.toString())

        prefs.edit()
            .putString(REMINDERS_KEY, reminders.toString())
            .apply()
    }

    private fun saveReminder(id: Int, reminder: JSONObject) {
        val reminders = getSavedReminders()
        reminders.put(id.toString(), reminder)

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(REMINDERS_KEY, reminders.toString())
            .apply()
    }

    private fun getSavedReminders(): JSONObject {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(REMINDERS_KEY, null)

        return if (saved.isNullOrEmpty()) {
            JSONObject()
        } else {
            JSONObject(saved)
        }
    }

    fun restoreReminders() {
        val reminders = getSavedReminders()
        val now = System.currentTimeMillis()

        val iterator = reminders.keys()

        while (iterator.hasNext()) {
            val key = iterator.next()
            val reminder = reminders.getJSONObject(key)

            if (reminder.getLong("triggerAtMillis") > now) {
                setAlarm(reminder)
            } else {
                iterator.remove()
            }
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(REMINDERS_KEY, reminders.toString())
            .apply()
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getIntExtra(
            ReminderScheduler.EXTRA_REMINDER_ID, -1
        )

        if (reminderId == -1) return

        val title = intent.getStringExtra(
            ReminderScheduler.EXTRA_TITLE
        ) ?: "FlyMate Reminder"

        val description = intent.getStringExtra(
            ReminderScheduler.EXTRA_DESCRIPTION
        ) ?: "You have an upcoming travel reminder."

        ReminderScheduler(context).cancelReminder(reminderId)
        ReminderScheduler(context).createNotificationChannel()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, ReminderScheduler.CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(description)
            .setAutoCancel(true)
            .build()

        manager.notify(reminderId, notification)
    }
}
