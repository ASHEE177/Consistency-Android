package com.consistency.app.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.consistency.app.data.ConsistencyDatabase
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val planId = intent.getLongExtra("planId", -1L)
                val index = intent.getIntExtra("sessionIndex", 0)
                val plan = ConsistencyDatabase.getDatabase(context).sessionDao().getPlan(planId)
                val today = LocalDate.now()
                val start = plan?.let { LocalDate.parse(it.startDate) }
                val active = plan != null && !plan.paused && start != null && today >= start &&
                    (plan.durationDays == 0 || ChronoUnit.DAYS.between(start, today) < plan.durationDays)
                if (!active) {
                    ReminderScheduler.cancel(context, planId, index)
                    return@launch
                }
                val channelId = "consistency_reminders"
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= 26) {
                    manager.createNotificationChannel(NotificationChannel(channelId, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT))
                }
                val notification = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("Time for ${plan!!.name}")
                    .setContentText("Your scheduled habit session is waiting.")
                    .setAutoCancel(true)
                    .build()
                try { manager.notify(intent.getIntExtra("notificationId", 1), notification) } catch (_: SecurityException) { }
            } finally { pending.finish() }
        }
    }
}
