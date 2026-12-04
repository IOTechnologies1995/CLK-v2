package com.example.alarm
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.ClkRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: return
        ContextCompat.startForegroundService(context, Intent(context, AlarmPlaybackService::class.java).apply {
            intent.extras?.let { putExtras(it) }
        })
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ClkRepository(context.applicationContext)
                val alarms = repo.alarmsFlow.first()
                val alarm = alarms.firstOrNull { it.id == id } ?: return@launch
                if (alarm.repeatDays.isNotEmpty() && alarm.enabled) AlarmScheduler.scheduleAlarm(context, alarm)
                else if (alarm.enabled) repo.saveAlarms(alarms.map { if (it.id == id) it.copy(enabled = false) else it })
            } finally { pending.finish() }
        }
    }
}
