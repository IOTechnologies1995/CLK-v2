package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmScheduler
import com.example.audio.CyberSoundEngine
import com.example.data.ClkRepository
import com.example.model.ActiveAlert
import com.example.model.AlarmItem
import com.example.model.AlertEffect
import com.example.model.AppThemeStyle
import com.example.model.ClkTab
import com.example.model.CyberSound
import com.example.model.LandscapeConfig
import com.example.model.LandscapeStyle
import com.example.model.TimerPreset
import com.example.model.TimerStatus
import com.example.model.WorldCity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class TimerUiState(
    val configuredSeconds: Long = 300L, // Default 5 min
    val totalMillis: Long = 300_000L,
    val remainingMillis: Long = 300_000L,
    val status: TimerStatus = TimerStatus.IDLE,
    val label: String = "CYBER COUNTDOWN",
    val sound: CyberSound = CyberSound.QUANTUM_CHIME,
    val effect: AlertEffect = AlertEffect.PLASMA_VORTEX,
)

data class ClkUiState(
    val selectedTab: ClkTab = ClkTab.CLOCK,
    val nowMillis: Long = System.currentTimeMillis(),
    val use24Hour: Boolean = false,
    val appTheme: AppThemeStyle = AppThemeStyle.CYBER,
    val alarms: List<AlarmItem> = emptyList(),
    val worldCities: List<WorldCity> = emptyList(),
    val timerPresets: List<TimerPreset> = emptyList(),
    val timer: TimerUiState = TimerUiState(),
    val landscapeConfig: LandscapeConfig = LandscapeConfig(),
    val activeAlert: ActiveAlert? = null,
    val previewingSound: CyberSound? = null,
    val forceDeskMode: Boolean = false,
    val snoozedTriggerMap: Map<String, Long> = emptyMap(),
)

class ClkViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClkRepository(application.applicationContext)
    private val soundEngine = CyberSoundEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(ClkUiState())
    val uiState: StateFlow<ClkUiState> = _uiState.asStateFlow()

    private var timerEndElapsedRealtime: Long = 0L
    private var timerJob: Job? = null
    private val firedMinuteKeys = mutableSetOf<String>()

    init {
        observeRepository()
        startClockTicker()
    }

    private fun observeRepository() {
        viewModelScope.launch {
            repository.alarmsFlow.collect { alarms ->
                _uiState.update { it.copy(alarms = alarms) }
            }
        }
        viewModelScope.launch {
            repository.worldCitiesFlow.collect { cities ->
                _uiState.update { it.copy(worldCities = cities) }
            }
        }
        viewModelScope.launch {
            repository.timerPresetsFlow.collect { presets ->
                _uiState.update { it.copy(timerPresets = presets) }
            }
        }
        viewModelScope.launch {
            repository.use24HourFlow.collect { use24 ->
                _uiState.update { it.copy(use24Hour = use24) }
            }
        }
        viewModelScope.launch {
            repository.appThemeFlow.collect { theme ->
                _uiState.update { it.copy(appTheme = theme) }
            }
        }
        viewModelScope.launch {
            repository.timerSoundFlow.collect { sound ->
                _uiState.update { it.copy(timer = it.timer.copy(sound = sound)) }
            }
        }
        viewModelScope.launch {
            repository.timerEffectFlow.collect { effect ->
                _uiState.update { it.copy(timer = it.timer.copy(effect = effect)) }
            }
        }
        viewModelScope.launch {
            repository.landscapeConfigFlow.collect { config ->
                _uiState.update { it.copy(landscapeConfig = config) }
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _uiState.update { it.copy(nowMillis = now) }
                checkScheduledAlarmsAndSnoozes(now)
                delay(100L)
            }
        }
    }

    private fun checkScheduledAlarmsAndSnoozes(nowMillis: Long) {
        val state = _uiState.value
        if (state.activeAlert != null) return

        // Check snoozed alarms first
        val dueSnoozeEntry = state.snoozedTriggerMap.entries.firstOrNull { (_, triggerAt) ->
            nowMillis >= triggerAt
        }
        if (dueSnoozeEntry != null) {
            val alarm = state.alarms.firstOrNull { it.id == dueSnoozeEntry.key }
            _uiState.update {
                it.copy(snoozedTriggerMap = it.snoozedTriggerMap - dueSnoozeEntry.key)
            }
            if (alarm != null) {
                triggerAlarmAlert(alarm)
                return
            }
        }

        // Check regular enabled alarms matching exact minute (seconds 0..2)
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val currentMinute = cal.get(Calendar.MINUTE)
        val currentSecond = cal.get(Calendar.SECOND)
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"

        if (currentSecond <= 2) {
            val matching = state.alarms.firstOrNull { alarm ->
                alarm.enabled &&
                    alarm.hour == currentHour &&
                    alarm.minute == currentMinute &&
                    (alarm.repeatDays.isEmpty() || currentDow in alarm.repeatDays)
            }
            if (matching != null) {
                val fireKey = "${matching.id}_${dayKey}_${currentHour}_${currentMinute}"
                if (firedMinuteKeys.add(fireKey)) {
                    if (matching.repeatDays.isEmpty()) {
                        toggleAlarm(matching.id, false)
                    } else {
                        AlarmScheduler.scheduleAlarm(getApplication(), matching)
                    }
                    triggerAlarmAlert(matching)
                }
            }
        }
    }

    fun selectTab(tab: ClkTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggle24HourFormat() {
        val next = !_uiState.value.use24Hour
        viewModelScope.launch {
            repository.setUse24Hour(next)
        }
    }

    fun setAppTheme(theme: AppThemeStyle) {
        _uiState.update { it.copy(appTheme = theme) }
        viewModelScope.launch {
            repository.setAppTheme(theme)
            // When switching to Classic Flip theme, also align landscape clock to Flip Clock if using default HUD
            if (theme == AppThemeStyle.CLASSIC && _uiState.value.landscapeConfig.style == LandscapeStyle.CYBER_HUD) {
                val updated = _uiState.value.landscapeConfig.copy(style = LandscapeStyle.CLASSIC_FLIP)
                _uiState.update { it.copy(landscapeConfig = updated) }
                repository.saveLandscapeConfig(updated)
            }
        }
    }

    fun setForceDeskMode(enabled: Boolean) {
        _uiState.update { it.copy(forceDeskMode = enabled) }
    }

    // --- World Clock ---

    fun addWorldCity(city: WorldCity) {
        val current = _uiState.value.worldCities
        if (current.any { it.id == city.id }) return
        viewModelScope.launch {
            repository.saveWorldCities(current + city)
        }
    }

    fun removeWorldCity(cityId: String) {
        val updated = _uiState.value.worldCities.filterNot { it.id == cityId }
        viewModelScope.launch {
            repository.saveWorldCities(updated)
        }
    }

    // --- Alarms ---

    fun upsertAlarm(alarm: AlarmItem) {
        val current = _uiState.value.alarms
        val exists = current.any { it.id == alarm.id }
        val updated = if (exists) {
            current.map { if (it.id == alarm.id) alarm else it }
        } else {
            current + alarm
        }.sortedWith(compareBy<AlarmItem> { it.hour }.thenBy { it.minute })

        viewModelScope.launch {
            repository.saveAlarms(updated)
            AlarmScheduler.scheduleAlarm(getApplication(), alarm)
        }
    }

    fun toggleAlarm(alarmId: String, enabled: Boolean) {
        val updated = _uiState.value.alarms.map { alarm ->
            if (alarm.id == alarmId) alarm.copy(enabled = enabled) else alarm
        }
        val target = updated.firstOrNull { it.id == alarmId }
        viewModelScope.launch {
            repository.saveAlarms(updated)
            if (target != null) {
                AlarmScheduler.scheduleAlarm(getApplication(), target)
            }
        }
    }

    fun deleteAlarm(alarmId: String) {
        val target = _uiState.value.alarms.firstOrNull { it.id == alarmId }
        val updated = _uiState.value.alarms.filterNot { it.id == alarmId }
        viewModelScope.launch {
            repository.saveAlarms(updated)
            if (target != null) {
                AlarmScheduler.cancelAlarm(getApplication(), target)
            }
        }
    }

    fun onExternalAlarmTriggered(alarmId: String) {
        val alarm = _uiState.value.alarms.firstOrNull { it.id == alarmId } ?: AlarmItem(
            id = alarmId,
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            minute = Calendar.getInstance().get(Calendar.MINUTE),
            label = "CYBER ALARM",
            enabled = false,
        )
        triggerAlarmAlert(alarm)
    }

    fun testAlarmAlert(alarm: AlarmItem) {
        triggerAlarmAlert(alarm)
    }

    private fun triggerAlarmAlert(alarm: AlarmItem) {
        val formatted = formatAlarmTime(alarm.hour, alarm.minute, _uiState.value.use24Hour)
        _uiState.update {
            it.copy(
                previewingSound = null,
                activeAlert = ActiveAlert.AlarmAlert(alarm = alarm, formattedTime = formatted),
            )
        }
        soundEngine.startLoop(alarm.sound, alarm.vibrate)
    }

    // --- Timer ---

    fun setTimerDuration(seconds: Long, label: String? = null) {
        val clamped = seconds.coerceIn(1L, 359_999L) // up to 99h 59m 59s
        timerJob?.cancel()
        _uiState.update { state ->
            state.copy(
                timer = state.timer.copy(
                    configuredSeconds = clamped,
                    totalMillis = clamped * 1000L,
                    remainingMillis = clamped * 1000L,
                    status = TimerStatus.IDLE,
                    label = label ?: state.timer.label,
                ),
            )
        }
    }

    fun setTimerLabel(label: String) {
        _uiState.update { it.copy(timer = it.timer.copy(label = label)) }
    }

    fun setTimerSound(sound: CyberSound) {
        viewModelScope.launch { repository.setTimerSound(sound) }
    }

    fun setTimerEffect(effect: AlertEffect) {
        viewModelScope.launch { repository.setTimerEffect(effect) }
    }

    fun addCustomTimerPreset(label: String, durationSeconds: Long) {
        if (durationSeconds <= 0L) return
        val newPreset = TimerPreset(
            id = "preset_${UUID.randomUUID().toString().take(8)}",
            label = label.ifBlank { formatCompactDuration(durationSeconds) }.uppercase(Locale.US),
            durationSeconds = durationSeconds,
        )
        val updated = _uiState.value.timerPresets + newPreset
        viewModelScope.launch {
            repository.saveTimerPresets(updated)
        }
    }

    fun deleteTimerPreset(presetId: String) {
        val updated = _uiState.value.timerPresets.filterNot { it.id == presetId }
        viewModelScope.launch {
            repository.saveTimerPresets(updated)
        }
    }

    fun startOrResumeTimer() {
        val currentTimer = _uiState.value.timer
        if (currentTimer.status == TimerStatus.RUNNING) return
        val startRemaining = if (currentTimer.remainingMillis <= 0L) {
            currentTimer.configuredSeconds * 1000L
        } else {
            currentTimer.remainingMillis
        }
        if (startRemaining <= 0L) return

        val total = if (currentTimer.status == TimerStatus.IDLE) {
            startRemaining
        } else {
            currentTimer.totalMillis.coerceAtLeast(startRemaining)
        }

        timerEndElapsedRealtime = SystemClock.elapsedRealtime() + startRemaining
        _uiState.update {
            it.copy(
                timer = it.timer.copy(
                    totalMillis = total,
                    remainingMillis = startRemaining,
                    status = TimerStatus.RUNNING,
                ),
            )
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = (timerEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _uiState.update { state ->
                    state.copy(timer = state.timer.copy(remainingMillis = left))
                }
                if (left <= 0L) {
                    onTimerFinished()
                    break
                }
                delay(50L)
            }
        }
    }

    fun pauseTimer() {
        if (_uiState.value.timer.status != TimerStatus.RUNNING) return
        timerJob?.cancel()
        val left = (timerEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                timer = it.timer.copy(
                    remainingMillis = left,
                    status = TimerStatus.PAUSED,
                ),
            )
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val configuredMillis = _uiState.value.timer.configuredSeconds * 1000L
        _uiState.update {
            it.copy(
                timer = it.timer.copy(
                    totalMillis = configuredMillis,
                    remainingMillis = configuredMillis,
                    status = TimerStatus.IDLE,
                ),
            )
        }
    }

    fun addOneMinuteToTimer() {
        val current = _uiState.value.timer
        if (current.status == TimerStatus.RUNNING) {
            timerEndElapsedRealtime += 60_000L
            _uiState.update {
                it.copy(
                    timer = it.timer.copy(
                        totalMillis = it.timer.totalMillis + 60_000L,
                        remainingMillis = it.timer.remainingMillis + 60_000L,
                    ),
                )
            }
        } else {
            val newSec = (current.configuredSeconds + 60L).coerceAtMost(359_999L)
            setTimerDuration(newSec)
        }
    }

    fun testTimerAlert() {
        val t = _uiState.value.timer
        _uiState.update {
            it.copy(
                previewingSound = null,
                activeAlert = ActiveAlert.TimerAlert(
                    timerLabel = t.label.ifBlank { "TIMER COMPLETE" },
                    sound = t.sound,
                    effect = t.effect,
                    vibrate = true,
                ),
            )
        }
        soundEngine.startLoop(t.sound, vibrate = true)
    }

    private fun onTimerFinished() {
        val t = _uiState.value.timer
        _uiState.update {
            it.copy(
                timer = it.timer.copy(
                    remainingMillis = 0L,
                    status = TimerStatus.IDLE,
                ),
                previewingSound = null,
                activeAlert = ActiveAlert.TimerAlert(
                    timerLabel = t.label.ifBlank { "TIMER COMPLETE" },
                    sound = t.sound,
                    effect = t.effect,
                    vibrate = true,
                ),
            )
        }
        soundEngine.startLoop(t.sound, vibrate = true)
    }

    // --- Active Alert Controls ---

    fun dismissActiveAlert() {
        soundEngine.stop()
        val wasTimer = _uiState.value.activeAlert is ActiveAlert.TimerAlert
        _uiState.update { state ->
            state.copy(
                activeAlert = null,
                timer = if (wasTimer) {
                    state.timer.copy(
                        remainingMillis = state.timer.configuredSeconds * 1000L,
                        totalMillis = state.timer.configuredSeconds * 1000L,
                        status = TimerStatus.IDLE,
                    )
                } else {
                    state.timer
                },
            )
        }
    }

    fun snoozeActiveAlarm() {
        val alert = _uiState.value.activeAlert as? ActiveAlert.AlarmAlert ?: return
        soundEngine.stop()
        val snoozeMins = alert.alarm.snoozeMinutes.coerceIn(1, 30)
        val nextAt = System.currentTimeMillis() + snoozeMins * 60_000L
        AlarmScheduler.scheduleSnooze(getApplication(), alert.alarm, snoozeMins)
        _uiState.update {
            it.copy(
                activeAlert = null,
                snoozedTriggerMap = it.snoozedTriggerMap + (alert.alarm.id to nextAt),
            )
        }
    }

    fun restartTimerFromAlert() {
        soundEngine.stop()
        _uiState.update { it.copy(activeAlert = null) }
        resetTimer()
        startOrResumeTimer()
    }

    fun addOneMinuteFromTimerAlert() {
        soundEngine.stop()
        _uiState.update { it.copy(activeAlert = null) }
        setTimerDuration(60L)
        startOrResumeTimer()
    }

    // --- Audio Preview ---

    fun previewSound(sound: CyberSound) {
        if (_uiState.value.previewingSound == sound) {
            stopSoundPreview()
            return
        }
        _uiState.update { it.copy(previewingSound = sound) }
        soundEngine.preview(sound) {
            _uiState.update { state ->
                if (state.previewingSound == sound) state.copy(previewingSound = null) else state
            }
        }
    }

    fun stopSoundPreview() {
        if (_uiState.value.activeAlert == null) {
            soundEngine.stop()
        }
        _uiState.update { it.copy(previewingSound = null) }
    }

    // --- Landscape HUD Config ---

    fun updateLandscapeConfig(transform: (LandscapeConfig) -> LandscapeConfig) {
        val updated = transform(_uiState.value.landscapeConfig)
        _uiState.update { it.copy(landscapeConfig = updated) }
        viewModelScope.launch {
            repository.saveLandscapeConfig(updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundEngine.stop()
    }

    companion object {
        fun formatAlarmTime(hour24: Int, minute: Int, use24Hour: Boolean): String {
            return if (use24Hour) {
                String.format(Locale.US, "%02d:%02d", hour24, minute)
            } else {
                val hour12 = when {
                    hour24 == 0 -> 12
                    hour24 > 12 -> hour24 - 12
                    else -> hour24
                }
                val amPm = if (hour24 < 12) "AM" else "PM"
                String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
            }
        }

        fun formatCompactDuration(totalSeconds: Long): String {
            val h = totalSeconds / 3600
            val m = (totalSeconds % 3600) / 60
            val s = totalSeconds % 60
            return buildString {
                if (h > 0) append("${h}H ")
                if (m > 0) append("${m}M ")
                if (s > 0 || (h == 0L && m == 0L)) append("${s}S")
            }.trim()
        }
    }
}
