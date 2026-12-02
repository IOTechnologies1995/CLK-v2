package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlarmItem
import com.example.model.AlertEffect
import com.example.model.AppThemeStyle
import com.example.model.CyberSound
import com.example.model.LandscapeColorMode
import com.example.model.LandscapeConfig
import com.example.model.LandscapeStyle
import com.example.model.TimerPreset
import com.example.model.WorldCity
import com.example.model.WorldCityCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

private val Context.clkDataStore: DataStore<Preferences> by preferencesDataStore(name = "clk_preferences")

class ClkRepository(private val context: Context) {

    private object Keys {
        val ALARMS_JSON = stringPreferencesKey("alarms_json")
        val WORLD_CITIES_JSON = stringPreferencesKey("world_cities_json")
        val TIMER_PRESETS_JSON = stringPreferencesKey("timer_presets_json")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val APP_THEME = stringPreferencesKey("app_theme")
        val TIMER_SOUND = stringPreferencesKey("timer_sound")
        val TIMER_EFFECT = stringPreferencesKey("timer_effect")
        val LANDSCAPE_STYLE = stringPreferencesKey("landscape_style")
        val LANDSCAPE_COLOR_MODE = stringPreferencesKey("landscape_color_mode")
        val LANDSCAPE_SHOW_SECONDS = booleanPreferencesKey("landscape_show_seconds")
        val LANDSCAPE_SHOW_DATE_ALARM = booleanPreferencesKey("landscape_show_date_alarm")
        val LANDSCAPE_SHOW_GRID = booleanPreferencesKey("landscape_show_grid")
        val LANDSCAPE_BRIGHTNESS = floatPreferencesKey("landscape_brightness")
        val LANDSCAPE_OLED_DRIFT = booleanPreferencesKey("landscape_oled_drift")
    }

    val alarmsFlow: Flow<List<AlarmItem>> = context.clkDataStore.data.map { prefs ->
        val raw = prefs[Keys.ALARMS_JSON]
        if (raw == null) {
            defaultAlarms()
        } else {
            parseAlarms(raw)
        }
    }

    val worldCitiesFlow: Flow<List<WorldCity>> = context.clkDataStore.data.map { prefs ->
        val raw = prefs[Keys.WORLD_CITIES_JSON]
        if (raw == null) {
            WorldCityCatalog.defaultCities
        } else {
            parseWorldCities(raw)
        }
    }

    val timerPresetsFlow: Flow<List<TimerPreset>> = context.clkDataStore.data.map { prefs ->
        val raw = prefs[Keys.TIMER_PRESETS_JSON]
        if (raw == null) {
            defaultTimerPresets()
        } else {
            parseTimerPresets(raw)
        }
    }

    val use24HourFlow: Flow<Boolean> = context.clkDataStore.data.map { prefs ->
        prefs[Keys.USE_24_HOUR] ?: false
    }

    val appThemeFlow: Flow<AppThemeStyle> = context.clkDataStore.data.map { prefs ->
        prefs[Keys.APP_THEME]?.let { name ->
            AppThemeStyle.entries.firstOrNull { it.name == name }
        } ?: AppThemeStyle.CYBER
    }

    val timerSoundFlow: Flow<CyberSound> = context.clkDataStore.data.map { prefs ->
        prefs[Keys.TIMER_SOUND]?.let { name ->
            CyberSound.entries.firstOrNull { it.name == name }
        } ?: CyberSound.QUANTUM_CHIME
    }

    val timerEffectFlow: Flow<AlertEffect> = context.clkDataStore.data.map { prefs ->
        prefs[Keys.TIMER_EFFECT]?.let { name ->
            AlertEffect.entries.firstOrNull { it.name == name }
        } ?: AlertEffect.PLASMA_VORTEX
    }

    val landscapeConfigFlow: Flow<LandscapeConfig> = context.clkDataStore.data.map { prefs ->
        LandscapeConfig(
            style = prefs[Keys.LANDSCAPE_STYLE]?.let { n ->
                LandscapeStyle.entries.firstOrNull { it.name == n }
            } ?: LandscapeStyle.CYBER_HUD,
            colorMode = prefs[Keys.LANDSCAPE_COLOR_MODE]?.let { n ->
                LandscapeColorMode.entries.firstOrNull { it.name == n }
            } ?: LandscapeColorMode.THEME_SYNC,
            showSeconds = prefs[Keys.LANDSCAPE_SHOW_SECONDS] ?: true,
            showDateAndAlarm = prefs[Keys.LANDSCAPE_SHOW_DATE_ALARM] ?: true,
            showGridAndScanlines = prefs[Keys.LANDSCAPE_SHOW_GRID] ?: true,
            brightness = (prefs[Keys.LANDSCAPE_BRIGHTNESS] ?: 1.0f).coerceIn(0.25f, 1.0f),
            oledDrift = prefs[Keys.LANDSCAPE_OLED_DRIFT] ?: true,
        )
    }

    suspend fun saveAlarms(alarms: List<AlarmItem>) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.ALARMS_JSON] = serializeAlarms(alarms)
        }
    }

    suspend fun saveWorldCities(cities: List<WorldCity>) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.WORLD_CITIES_JSON] = serializeWorldCities(cities)
        }
    }

    suspend fun saveTimerPresets(presets: List<TimerPreset>) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.TIMER_PRESETS_JSON] = serializeTimerPresets(presets)
        }
    }

    suspend fun setUse24Hour(use24Hour: Boolean) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.USE_24_HOUR] = use24Hour
        }
    }

    suspend fun setAppTheme(theme: AppThemeStyle) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = theme.name
        }
    }

    suspend fun setTimerSound(sound: CyberSound) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.TIMER_SOUND] = sound.name
        }
    }

    suspend fun setTimerEffect(effect: AlertEffect) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.TIMER_EFFECT] = effect.name
        }
    }

    suspend fun saveLandscapeConfig(config: LandscapeConfig) {
        context.clkDataStore.edit { prefs ->
            prefs[Keys.LANDSCAPE_STYLE] = config.style.name
            prefs[Keys.LANDSCAPE_COLOR_MODE] = config.colorMode.name
            prefs[Keys.LANDSCAPE_SHOW_SECONDS] = config.showSeconds
            prefs[Keys.LANDSCAPE_SHOW_DATE_ALARM] = config.showDateAndAlarm
            prefs[Keys.LANDSCAPE_SHOW_GRID] = config.showGridAndScanlines
            prefs[Keys.LANDSCAPE_BRIGHTNESS] = config.brightness.coerceIn(0.25f, 1.0f)
            prefs[Keys.LANDSCAPE_OLED_DRIFT] = config.oledDrift
        }
    }

    private fun defaultAlarms(): List<AlarmItem> = listOf(
        AlarmItem(
            id = "alarm_morning_sync",
            hour = 7,
            minute = 0,
            label = "MORNING SYNC",
            enabled = false,
            repeatDays = setOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
            ),
            sound = CyberSound.CYBER_PULSE,
            effect = AlertEffect.SONIC_RADAR,
            vibrate = true,
            snoozeMinutes = 5,
        ),
        AlarmItem(
            id = "alarm_night_protocol",
            hour = 22,
            minute = 30,
            label = "NIGHT PROTOCOL",
            enabled = false,
            repeatDays = emptySet(),
            sound = CyberSound.ORBITAL_RADAR,
            effect = AlertEffect.MATRIX_GLITCH,
            vibrate = true,
            snoozeMinutes = 10,
        ),
    )

    private fun defaultTimerPresets(): List<TimerPreset> = listOf(
        TimerPreset("p_15s", "15 SEC", 15L),
        TimerPreset("p_1m", "1 MIN", 60L),
        TimerPreset("p_5m", "5 MIN", 300L),
        TimerPreset("p_10m", "10 MIN", 600L),
        TimerPreset("p_25m", "FOCUS 25M", 1500L),
        TimerPreset("p_45m", "DEEP 45M", 2700L),
    )

    private fun serializeAlarms(alarms: List<AlarmItem>): String {
        val arr = JSONArray()
        alarms.forEach { alarm ->
            val obj = JSONObject().apply {
                put("id", alarm.id)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("label", alarm.label)
                put("enabled", alarm.enabled)
                put("sound", alarm.sound.name)
                put("effect", alarm.effect.name)
                put("vibrate", alarm.vibrate)
                put("snoozeMinutes", alarm.snoozeMinutes)
                val daysArr = JSONArray()
                alarm.repeatDays.forEach { daysArr.put(it) }
                put("repeatDays", daysArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseAlarms(raw: String): List<AlarmItem> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val daysArr = obj.optJSONArray("repeatDays") ?: JSONArray()
                val days = buildSet {
                    for (d in 0 until daysArr.length()) {
                        add(daysArr.getInt(d))
                    }
                }
                add(
                    AlarmItem(
                        id = obj.getString("id"),
                        hour = obj.getInt("hour").coerceIn(0, 23),
                        minute = obj.getInt("minute").coerceIn(0, 59),
                        label = obj.optString("label", ""),
                        enabled = obj.optBoolean("enabled", false),
                        repeatDays = days,
                        sound = CyberSound.entries.firstOrNull { it.name == obj.optString("sound") }
                            ?: CyberSound.CYBER_PULSE,
                        effect = AlertEffect.entries.firstOrNull { it.name == obj.optString("effect") }
                            ?: AlertEffect.SONIC_RADAR,
                        vibrate = obj.optBoolean("vibrate", true),
                        snoozeMinutes = obj.optInt("snoozeMinutes", 5),
                    ),
                )
            }
        }
    }.getOrElse { defaultAlarms() }

    private fun serializeWorldCities(cities: List<WorldCity>): String {
        val arr = JSONArray()
        cities.forEach { city ->
            arr.put(
                JSONObject().apply {
                    put("id", city.id)
                    put("cityName", city.cityName)
                    put("country", city.country)
                    put("timeZoneId", city.timeZoneId)
                },
            )
        }
        return arr.toString()
    }

    private fun parseWorldCities(raw: String): List<WorldCity> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    WorldCity(
                        id = obj.getString("id"),
                        cityName = obj.getString("cityName"),
                        country = obj.getString("country"),
                        timeZoneId = obj.getString("timeZoneId"),
                    ),
                )
            }
        }
    }.getOrElse { WorldCityCatalog.defaultCities }

    private fun serializeTimerPresets(presets: List<TimerPreset>): String {
        val arr = JSONArray()
        presets.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("label", preset.label)
                    put("durationSeconds", preset.durationSeconds)
                },
            )
        }
        return arr.toString()
    }

    private fun parseTimerPresets(raw: String): List<TimerPreset> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    TimerPreset(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        durationSeconds = obj.getLong("durationSeconds").coerceAtLeast(1L),
                    ),
                )
            }
        }
    }.getOrElse { defaultTimerPresets() }
}
