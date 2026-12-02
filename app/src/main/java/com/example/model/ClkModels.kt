package com.example.model

import java.util.Calendar

enum class AppThemeStyle(
    val displayName: String,
    val shortLabel: String,
    val tagline: String,
) {
    CYBER("CYBER", "CYBER", "Electric Cyan & Obsidian HUD"),
    RETRO("RETRO CRT", "RETRO", "Phosphor Green Terminal Scanlines"),
    CLASSIC("CLASSIC FLIP", "CLASSIC", "Mechanical Split-Flap Desk Clock"),
    AERO("AERO", "AERO", "Translucent Glass & Luminous Orbs"),
    Y2K("Y2K CHROME", "Y2K", "Liquid Chrome & Millennium Tech"),
}

enum class CyberSound(
    val displayName: String,
    val description: String,
    val badge: String,
) {
    CYBER_PULSE(
        displayName = "CYBER PULSE",
        description = "Sub-bass synth wave with rising cyan arpeggio",
        badge = "SYNTH",
    ),
    QUANTUM_CHIME(
        displayName = "QUANTUM CHIME",
        description = "Crystalline FM harmonics with metallic shimmer",
        badge = "FM BELL",
    ),
    NEURAL_SIREN(
        displayName = "NEURAL SIREN",
        description = "Modulated sci-fi frequency sweep alert",
        badge = "SWEEP",
    ),
    GRID_OVERDRIVE(
        displayName = "GRID OVERDRIVE",
        description = "High-energy 132 BPM digital staccato sequence",
        badge = "PULSE",
    ),
    ORBITAL_RADAR(
        displayName = "ORBITAL RADAR",
        description = "Deep space sonar ping with resonant echo tail",
        badge = "SONAR",
    ),
    RETRO_CRT_8BIT(
        displayName = "RETRO 8-BIT",
        description = "Phosphor arcade square-wave chiptune arpeggio",
        badge = "RETRO",
    ),
    CLASSIC_BELL_CHIME(
        displayName = "CLASSIC BELL",
        description = "Warm mechanical twin-bell desk clock chime",
        badge = "CLASSIC",
    ),
    AERO_CRYSTAL(
        displayName = "AERO CRYSTAL",
        description = "Luminous glass marimba & liquid harmonic chord",
        badge = "AERO",
    ),
    Y2K_CHROME_SYNTH(
        displayName = "Y2K TRANCE",
        description = "Millennium supersaw pluck with glossy digital ping",
        badge = "Y2K",
    ),
    SL8_HYPERDRIVE(
        displayName = "SL8 HYPERDRIVE",
        description = "Signature SL8 OS precision telemetry cascade",
        badge = "SL8 OS",
    ),
}

enum class AlertEffect(
    val displayName: String,
    val description: String,
) {
    SONIC_RADAR(
        displayName = "SONIC RADAR",
        description = "Expanding shockwave rings & radar sweep",
    ),
    MATRIX_GLITCH(
        displayName = "MATRIX GLITCH",
        description = "Scanline distortion waves & kinetic pulse bars",
    ),
    PLASMA_VORTEX(
        displayName = "PLASMA VORTEX",
        description = "Dual rotating orbital arcs & energy nodes",
    ),
    CRT_PHOSPHOR_WAVE(
        displayName = "CRT OSCILLOSCOPE",
        description = "Retro phosphor waveform beams & scan flicker",
    ),
    AERO_AURORA_BUBBLES(
        displayName = "AERO AURORA",
        description = "Floating luminous glass orbs & aurora ribbons",
    ),
    Y2K_CHROME_STARBURST(
        displayName = "Y2K STARBURST",
        description = "Chrome perspective warp tunnel & star flares",
    ),
}

enum class LandscapeStyle(
    val displayName: String,
    val shortLabel: String,
) {
    CYBER_HUD("CYBER HUD", "HUD"),
    CLASSIC_FLIP("FLIP CLOCK", "FLIP"),
    NEON_MATRIX("NEON MATRIX", "MATRIX"),
    ORBITAL_CHRONO("ORBITAL CHRONO", "ORBITAL"),
    STEALTH_MINIMAL("STEALTH MINIMAL", "STEALTH"),
}

enum class LandscapeColorMode(
    val displayName: String,
    val shortLabel: String,
) {
    THEME_SYNC("THEME SYNC", "THEME"),
    ELECTRIC_CYAN("ELECTRIC CYAN", "CYAN"),
    PURE_WHITE("PURE WHITE", "WHITE"),
    RETRO_GREEN("CRT GREEN", "GREEN"),
}

data class LandscapeConfig(
    val style: LandscapeStyle = LandscapeStyle.CYBER_HUD,
    val colorMode: LandscapeColorMode = LandscapeColorMode.THEME_SYNC,
    val showSeconds: Boolean = true,
    val showDateAndAlarm: Boolean = true,
    val showGridAndScanlines: Boolean = true,
    val brightness: Float = 1.0f,
    val oledDrift: Boolean = true,
)

data class AlarmItem(
    val id: String,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val label: String,
    val enabled: Boolean,
    val repeatDays: Set<Int> = emptySet(),
    val sound: CyberSound = CyberSound.CYBER_PULSE,
    val effect: AlertEffect = AlertEffect.SONIC_RADAR,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
) {
    val requestCode: Int
        get() = id.hashCode() and 0x7FFFFFFF
}

data class WorldCity(
    val id: String,
    val cityName: String,
    val country: String,
    val timeZoneId: String,
)

data class TimerPreset(
    val id: String,
    val label: String,
    val durationSeconds: Long,
)

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
}

sealed interface ActiveAlert {
    val title: String
    val subtitle: String
    val sound: CyberSound
    val effect: AlertEffect
    val vibrate: Boolean

    data class AlarmAlert(
        val alarm: AlarmItem,
        val formattedTime: String,
    ) : ActiveAlert {
        override val title: String = formattedTime
        override val subtitle: String = alarm.label.ifBlank { "SL8 ALARM" }
        override val sound: CyberSound = alarm.sound
        override val effect: AlertEffect = alarm.effect
        override val vibrate: Boolean = alarm.vibrate
    }

    data class TimerAlert(
        val timerLabel: String,
        override val sound: CyberSound,
        override val effect: AlertEffect,
        override val vibrate: Boolean = true,
    ) : ActiveAlert {
        override val title: String = "00:00"
        override val subtitle: String = timerLabel.ifBlank { "TIMER COMPLETE" }
    }
}

enum class ClkTab(val label: String) {
    CLOCK("CLOCK"),
    ALARMS("ALARMS"),
    TIMER("TIMER"),
}

object WorldCityCatalog {
    val defaultCities: List<WorldCity> = listOf(
        WorldCity("tokyo", "Tokyo", "Japan", "Asia/Tokyo"),
        WorldCity("london", "London", "United Kingdom", "Europe/London"),
        WorldCity("new_york", "New York", "United States", "America/New_York"),
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney"),
    )

    val allCities: List<WorldCity> = listOf(
        WorldCity("los_angeles", "Los Angeles", "United States", "America/Los_Angeles"),
        WorldCity("san_francisco", "San Francisco", "United States", "America/Los_Angeles"),
        WorldCity("vancouver", "Vancouver", "Canada", "America/Vancouver"),
        WorldCity("denver", "Denver", "United States", "America/Denver"),
        WorldCity("phoenix", "Phoenix", "United States", "America/Phoenix"),
        WorldCity("chicago", "Chicago", "United States", "America/Chicago"),
        WorldCity("mexico_city", "Mexico City", "Mexico", "America/Mexico_City"),
        WorldCity("new_york", "New York", "United States", "America/New_York"),
        WorldCity("toronto", "Toronto", "Canada", "America/Toronto"),
        WorldCity("miami", "Miami", "United States", "America/New_York"),
        WorldCity("bogota", "Bogota", "Colombia", "America/Bogota"),
        WorldCity("santiago", "Santiago", "Chile", "America/Santiago"),
        WorldCity("sao_paulo", "Sao Paulo", "Brazil", "America/Sao_Paulo"),
        WorldCity("buenos_aires", "Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires"),
        WorldCity("reykjavik", "Reykjavik", "Iceland", "Atlantic/Reykjavik"),
        WorldCity("london", "London", "United Kingdom", "Europe/London"),
        WorldCity("dublin", "Dublin", "Ireland", "Europe/Dublin"),
        WorldCity("lisbon", "Lisbon", "Portugal", "Europe/Lisbon"),
        WorldCity("paris", "Paris", "France", "Europe/Paris"),
        WorldCity("berlin", "Berlin", "Germany", "Europe/Berlin"),
        WorldCity("amsterdam", "Amsterdam", "Netherlands", "Europe/Amsterdam"),
        WorldCity("madrid", "Madrid", "Spain", "Europe/Madrid"),
        WorldCity("rome", "Rome", "Italy", "Europe/Rome"),
        WorldCity("zurich", "Zurich", "Switzerland", "Europe/Zurich"),
        WorldCity("stockholm", "Stockholm", "Sweden", "Europe/Stockholm"),
        WorldCity("warsaw", "Warsaw", "Poland", "Europe/Warsaw"),
        WorldCity("athens", "Athens", "Greece", "Europe/Athens"),
        WorldCity("cairo", "Cairo", "Egypt", "Africa/Cairo"),
        WorldCity("johannesburg", "Johannesburg", "South Africa", "Africa/Johannesburg"),
        WorldCity("istanbul", "Istanbul", "Turkey", "Europe/Istanbul"),
        WorldCity("nairobi", "Nairobi", "Kenya", "Africa/Nairobi"),
        WorldCity("riyadh", "Riyadh", "Saudi Arabia", "Asia/Riyadh"),
        WorldCity("dubai", "Dubai", "UAE", "Asia/Dubai"),
        WorldCity("mumbai", "Mumbai", "India", "Asia/Kolkata"),
        WorldCity("bengaluru", "Bengaluru", "India", "Asia/Kolkata"),
        WorldCity("bangkok", "Bangkok", "Thailand", "Asia/Bangkok"),
        WorldCity("jakarta", "Jakarta", "Indonesia", "Asia/Jakarta"),
        WorldCity("singapore", "Singapore", "Singapore", "Asia/Singapore"),
        WorldCity("hong_kong", "Hong Kong", "China", "Asia/Hong_Kong"),
        WorldCity("shanghai", "Shanghai", "China", "Asia/Shanghai"),
        WorldCity("taipei", "Taipei", "Taiwan", "Asia/Taipei"),
        WorldCity("seoul", "Seoul", "South Korea", "Asia/Seoul"),
        WorldCity("tokyo", "Tokyo", "Japan", "Asia/Tokyo"),
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney"),
        WorldCity("melbourne", "Melbourne", "Australia", "Australia/Melbourne"),
        WorldCity("auckland", "Auckland", "New Zealand", "Pacific/Auckland"),
        WorldCity("honolulu", "Honolulu", "United States", "Pacific/Honolulu"),
        WorldCity("anchorage", "Anchorage", "United States", "America/Anchorage"),
    )

    val dayOrder: List<Pair<Int, String>> = listOf(
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "S",
    )
}
