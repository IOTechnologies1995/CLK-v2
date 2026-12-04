package com.example.alarm

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.CyberSoundEngine
import com.example.model.CyberSound
import kotlinx.coroutines.flow.MutableStateFlow

class AlarmPlaybackService : Service() {
    private lateinit var engine: CyberSoundEngine
    override fun onCreate() {
        super.onCreate()
        engine = CyberSoundEngine(applicationContext)
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) { stopSelf(); return START_NOT_STICKY }
        val id = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)
        if (id == null) { stopSelf(); return START_NOT_STICKY }
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty().ifBlank { "CYBER ALARM" }
        val sound = CyberSound.entries.firstOrNull { it.name == intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_SOUND) } ?: CyberSound.QUANTUM_CHIME
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "CLK ringing alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
            })
        }
        val open = PendingIntent.getActivity(this, id.hashCode(), Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher).setContentTitle("CLK // $label")
            .setContentText("Open to dismiss or snooze").setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open).setFullScreenIntent(open, true).setOngoing(true).setOnlyAlertOnce(true).build()
        startForeground(4701, notification)
        if (activeId.value != id) {
            activeId.value = id
            engine.startLoop(sound, intent.getBooleanExtra("alarm_vibrate", true))
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        engine.stop()
        activeId.value = null
        super.onDestroy()
    }
    companion object {
        const val CHANNEL = "clk_ringing_alarm_v3"
        val activeId = MutableStateFlow<String?>(null)
    }
}
