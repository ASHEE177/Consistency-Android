package com.consistency.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.consistency.app.data.ConsistencyDatabase

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val plans = ConsistencyDatabase.getDatabase(context).sessionDao().activePlans()
                plans.forEach { plan ->
                    plan.reminderMinutes.split(",").mapNotNull { it.toIntOrNull() }.forEachIndexed { index, minute ->
                        ReminderScheduler.schedule(context, plan.id, plan.name, minute, index)
                    }
                }
            } finally { pending.finish() }
        }
    }
}
