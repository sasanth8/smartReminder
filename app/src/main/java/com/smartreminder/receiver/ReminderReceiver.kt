package com.smartreminder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartreminder.utils.NotificationHelper

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra("taskId", -1)
        val title = intent.getStringExtra("title") ?: "Reminder"
        val desc = intent.getStringExtra("desc") ?: "You have a task to complete!"

        // Attempt to launch the activity directly (Works if screen is off, or if app has SYSTEM_ALERT_WINDOW, or on older Androids)
        try {
            val alarmIntent = Intent(context, com.smartreminder.ui.AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra("taskId", taskId)
                putExtra("title", title)
                putExtra("desc", desc)
            }
            context.startActivity(alarmIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Show the high priority notification with Full-Screen Intent as a fallback
        NotificationHelper.showNotification(context, taskId, title, desc)
    }
}
