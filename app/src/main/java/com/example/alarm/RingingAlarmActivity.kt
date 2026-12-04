package com.example.alarm

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class RingingAlarmActivity : Activity() {
    private val scope = MainScope()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val id = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: run { finish(); return }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(8, 16, 22))
        }
        layout.addView(TextView(this).apply {
            text = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty().ifBlank { "CLK // ALARM" }
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(Color.CYAN)
        })
        for ((label, action) in listOf("Dismiss" to AlarmPlaybackService.DISMISS, "Snooze 5 minutes" to AlarmPlaybackService.SNOOZE)) {
            layout.addView(Button(this).apply {
                text = label
                setOnClickListener {
                    startService(Intent(this@RingingAlarmActivity, AlarmPlaybackService::class.java).apply {
                        this.action = action
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
                    })
                    finish()
                }
            })
        }
        setContentView(layout)
        scope.launch {
            AlarmPlaybackService.activeId.collect { if (it != id) finish() }
        }
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
