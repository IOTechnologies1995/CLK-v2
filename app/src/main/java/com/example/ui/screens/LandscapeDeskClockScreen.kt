package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.alarm.AlarmScheduler
import com.example.model.AlarmItem
import com.example.model.AppThemeStyle
import com.example.model.LandscapeColorMode
import com.example.model.LandscapeConfig
import com.example.model.LandscapeStyle
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberGridBackground
import com.example.ui.components.SplitFlapTile
import com.example.ui.components.TimeFormatUtils
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberWhite
import com.example.ui.theme.LocalClkTokens
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RetroPhosphor
import com.example.ui.theme.ShareTechMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun LandscapeDeskClockScreen(
    nowMillis: Long,
    use24Hour: Boolean,
    appTheme: AppThemeStyle,
    alarms: List<AlarmItem>,
    config: LandscapeConfig,
    canExitManually: Boolean,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onUpdateConfig: ((LandscapeConfig) -> LandscapeConfig) -> Unit,
    onToggle24Hour: () -> Unit,
    onExitManualDeskMode: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    val context = LocalContext.current
    var showCustomizer by remember { mutableStateOf(false) }
    var lastInteractionMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    if (canExitManually) {
        BackHandler {
            if (showCustomizer) {
                showCustomizer = false
            } else {
                onExitManualDeskMode()
            }
        }
    }

    // Prevent device from locking or dimming + enter immersive full-screen while in Landscape Desk Clock
    DisposableEffect(context) {
        val activity = context.findActivity()
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(showCustomizer, lastInteractionMillis) {
        if (showCustomizer) {
            delay(8_000L)
            showCustomizer = false
        }
    }

    val clock = remember(nowMillis / 100L, use24Hour) {
        TimeFormatUtils.formatLocalClock(nowMillis, use24Hour)
    }

    val nextAlarmLabel = remember(alarms, nowMillis / 15_000L, use24Hour) {
        val nextAlarm = alarms
            .filter { it.enabled }
            .minByOrNull { AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
        if (nextAlarm != null) {
            val trigger = AlarmScheduler.computeNextTriggerMillis(nextAlarm, nowMillis)
            val timeStr = com.example.viewmodel.ClkViewModel.formatAlarmTime(
                nextAlarm.hour,
                nextAlarm.minute,
                use24Hour,
            )
            "$timeStr (${AlarmScheduler.formatTimeUntil(trigger, nowMillis)})"
        } else {
            null
        }
    }

    val accentColor = when (config.colorMode) {
        LandscapeColorMode.THEME_SYNC -> tokens.accent
        LandscapeColorMode.ELECTRIC_CYAN -> CyberCyan
        LandscapeColorMode.PURE_WHITE -> CyberWhite
        LandscapeColorMode.RETRO_GREEN -> RetroPhosphor
    }

    val primaryDigitColor = when (config.colorMode) {
        LandscapeColorMode.THEME_SYNC -> tokens.primaryText
        LandscapeColorMode.ELECTRIC_CYAN -> CyberWhite
        LandscapeColorMode.PURE_WHITE -> CyberWhite
        LandscapeColorMode.RETRO_GREEN -> RetroPhosphor
    }

    val infiniteTransition = rememberInfiniteTransition(label = "desk_clock_anim")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 45_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "oled_drift",
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val driftX = if (config.oledDrift) (cos(driftPhase.toDouble()) * 4.0).roundToInt() else 0
    val driftY = if (config.oledDrift) (sin(driftPhase.toDouble()) * 3.0).roundToInt() else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                lastInteractionMillis = System.currentTimeMillis()
                showCustomizer = !showCustomizer
            }
            .testTag("landscape_desk_clock_root"),
    ) {
        CyberGridBackground(
            showGrid = config.showGridAndScanlines && config.style != LandscapeStyle.STEALTH_MINIMAL,
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxSize()
                .alpha(config.brightness.coerceIn(0.25f, 1.0f)),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .offset { IntOffset(driftX, driftY) },
            ) {
                val isWide = maxWidth > 540.dp
                // Compute safe responsive font size constrained by BOTH width and height
                val widthBasedSp = (maxWidth.value * 0.145f)
                val heightBasedSp = (maxHeight.value * 0.34f)
                val digitSp = min(widthBasedSp, heightBasedSp).coerceIn(48f, 118f).sp

                when (config.style) {
                    LandscapeStyle.CYBER_HUD -> CyberHudClockLayout(
                        clock = clock,
                        config = config,
                        accentColor = accentColor,
                        digitColor = primaryDigitColor,
                        digitSp = digitSp,
                        nextAlarmLabel = nextAlarmLabel,
                    )

                    LandscapeStyle.CLASSIC_FLIP -> ClassicFlipLandscapeLayout(
                        clock = clock,
                        config = config,
                        accentColor = accentColor,
                        digitSp = (digitSp.value * 0.78f).coerceIn(38f, 92f).sp,
                        maxTileHeight = (maxHeight * 0.56f).coerceIn(112.dp, 220.dp),
                        nextAlarmLabel = nextAlarmLabel,
                    )

                    LandscapeStyle.NEON_MATRIX -> NeonMatrixClockLayout(
                        clock = clock,
                        config = config,
                        accentColor = accentColor,
                        digitColor = primaryDigitColor,
                        digitSp = digitSp,
                        wavePhase = wavePhase,
                        nextAlarmLabel = nextAlarmLabel,
                    )

                    LandscapeStyle.ORBITAL_CHRONO -> OrbitalChronoClockLayout(
                        clock = clock,
                        config = config,
                        accentColor = accentColor,
                        digitColor = primaryDigitColor,
                        isWide = isWide,
                        digitSp = (digitSp.value * 0.80f).coerceIn(42f, 84.sp.value).sp,
                        nextAlarmLabel = nextAlarmLabel,
                    )

                    LandscapeStyle.STEALTH_MINIMAL -> StealthMinimalClockLayout(
                        clock = clock,
                        config = config,
                        accentColor = accentColor,
                        digitColor = primaryDigitColor,
                        digitSp = digitSp,
                        nextAlarmLabel = nextAlarmLabel,
                    )
                }
            }
        }

        // Top subtle status pill + Customize button
        AnimatedVisibility(
            visible = !showCustomizer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .background(tokens.surface.copy(alpha = 0.78f), tokens.badgeShape)
                        .border(1.dp, accentColor.copy(alpha = 0.45f), tokens.badgeShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = "Screen Awake Lock Active",
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "AWAKE LOCK ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                IconButton(
                    onClick = {
                        lastInteractionMillis = System.currentTimeMillis()
                        showCustomizer = true
                    },
                    modifier = Modifier.testTag("open_landscape_customizer"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Customize Futuristic Clock",
                        tint = accentColor.copy(alpha = 0.9f),
                    )
                }

                if (canExitManually) {
                    IconButton(
                        onClick = onExitManualDeskMode,
                        modifier = Modifier.testTag("exit_desk_mode_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Exit Desk Mode",
                            tint = tokens.mutedText,
                        )
                    }
                }
            }
        }

        // Floating Translucent Customization HUD Dock
        AnimatedVisibility(
            visible = showCustomizer,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            LandscapeCustomizationDock(
                appTheme = appTheme,
                config = config,
                use24Hour = use24Hour,
                accentColor = accentColor,
                canExitManually = canExitManually,
                onInteract = { lastInteractionMillis = System.currentTimeMillis() },
                onSelectTheme = onSelectTheme,
                onUpdateConfig = onUpdateConfig,
                onToggle24Hour = onToggle24Hour,
                onClose = { showCustomizer = false },
                onExitDeskMode = onExitManualDeskMode,
            )
        }
    }
}

@Composable
private fun ClassicFlipLandscapeLayout(
    clock: TimeFormatUtils.FormattedClock,
    config: LandscapeConfig,
    accentColor: Color,
    digitSp: TextUnit,
    maxTileHeight: androidx.compose.ui.unit.Dp,
    nextAlarmLabel: String?,
) {
    val tokens = LocalClkTokens.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (config.showDateAndAlarm) {
            Text(
                text = "SL8 OS // ${clock.dateText}",
                fontFamily = ShareTechMonoFamily,
                fontSize = 13.sp,
                letterSpacing = 2.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth(0.9f),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SplitFlapTile(
                text = clock.hours,
                fontSize = digitSp,
                accentColor = accentColor,
                subLabel = clock.period,
                modifier = Modifier
                    .weight(1f)
                    .height(maxTileHeight)
                    .testTag("landscape_clock_digits"),
            )
            SplitFlapTile(
                text = clock.minutes,
                fontSize = digitSp,
                accentColor = accentColor,
                modifier = Modifier
                    .weight(1f)
                    .height(maxTileHeight),
            )
            if (config.showSeconds) {
                SplitFlapTile(
                    text = clock.seconds,
                    fontSize = (digitSp.value * 0.62f).sp,
                    accentColor = accentColor,
                    subLabel = "SEC",
                    modifier = Modifier
                        .weight(0.68f)
                        .height(maxTileHeight * 0.80f),
                )
            }
        }

        if (config.showDateAndAlarm && nextAlarmLabel != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "NEXT ALARM  $nextAlarmLabel",
                fontFamily = ShareTechMonoFamily,
                fontSize = 13.sp,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CyberHudClockLayout(
    clock: TimeFormatUtils.FormattedClock,
    config: LandscapeConfig,
    accentColor: Color,
    digitColor: Color,
    digitSp: TextUnit,
    nextAlarmLabel: String?,
) {
    val tokens = LocalClkTokens.current
    val secFraction = (clock.second + clock.millis / 1000f) / 60f

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val corner = 24.dp.toPx()
            val stroke = 2.dp.toPx()
            val col = accentColor.copy(alpha = 0.65f)
            drawLine(col, Offset(0f, 0f), Offset(corner, 0f), stroke)
            drawLine(col, Offset(0f, 0f), Offset(0f, corner), stroke)
            drawLine(col, Offset(size.width - corner, 0f), Offset(size.width, 0f), stroke)
            drawLine(col, Offset(size.width, 0f), Offset(size.width, corner), stroke)
            drawLine(col, Offset(0f, size.height - corner), Offset(0f, size.height), stroke)
            drawLine(col, Offset(0f, size.height), Offset(corner, size.height), stroke)
            drawLine(col, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke)
            drawLine(col, Offset(size.width, size.height - corner), Offset(size.width, size.height), stroke)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (config.showDateAndAlarm) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "SL8 OS // ${clock.dateText}",
                        fontFamily = ShareTechMonoFamily,
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = clock.zoneTag,
                        fontFamily = ShareTechMonoFamily,
                        fontSize = 12.sp,
                        color = tokens.mutedText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = clock.hoursMinutes,
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = digitSp,
                    letterSpacing = 3.sp,
                    color = digitColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("landscape_clock_digits"),
                )
                if (config.showSeconds) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Text(
                            text = clock.period,
                            fontFamily = ShareTechMonoFamily,
                            fontSize = 16.sp,
                            color = tokens.mutedText,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = ":${clock.seconds}",
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (digitSp.value * 0.36f).coerceIn(18f, 38f).sp,
                            color = accentColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = clock.period,
                        fontFamily = ShareTechMonoFamily,
                        fontSize = 18.sp,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
            }

            if (config.showSeconds) {
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(8.dp),
                ) {
                    val segments = 30
                    val gap = 4.dp.toPx()
                    val segW = (size.width - gap * (segments - 1)) / segments
                    for (i in 0 until segments) {
                        val active = (i.toFloat() / segments) <= secFraction
                        drawRect(
                            color = if (active) accentColor else tokens.border.copy(alpha = 0.55f),
                            topLeft = Offset(i * (segW + gap), 0f),
                            size = Size(segW, size.height),
                        )
                    }
                }
            }

            if (config.showDateAndAlarm && nextAlarmLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEXT ALARM  $nextAlarmLabel",
                        fontFamily = ShareTechMonoFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = tokens.primaryText.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonMatrixClockLayout(
    clock: TimeFormatUtils.FormattedClock,
    config: LandscapeConfig,
    accentColor: Color,
    digitColor: Color,
    digitSp: TextUnit,
    wavePhase: Float,
    nextAlarmLabel: String?,
) {
    val tokens = LocalClkTokens.current
    val resolvedSp = if (config.showSeconds) {
        (digitSp.value * 0.72f).coerceIn(34f, 84f).sp
    } else {
        digitSp
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (config.showDateAndAlarm) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SL8_MATRIX // ${clock.dateText}",
                    fontFamily = ShareTechMonoFamily,
                    fontSize = 12.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (nextAlarmLabel != null) {
                    Text(
                        text = "ALM $nextAlarmLabel",
                        fontFamily = ShareTechMonoFamily,
                        fontSize = 12.sp,
                        color = tokens.mutedText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        Box(contentAlignment = Alignment.Center) {
            val text = if (config.showSeconds) "${clock.hoursMinutes}:${clock.seconds}" else clock.hoursMinutes
            Text(
                text = text,
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Bold,
                fontSize = resolvedSp,
                letterSpacing = 2.sp,
                color = accentColor.copy(alpha = 0.28f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.offset(x = 3.dp, y = 3.dp),
            )
            Text(
                text = text,
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Bold,
                fontSize = resolvedSp,
                letterSpacing = 2.sp,
                color = digitColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("landscape_clock_digits"),
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(30.dp),
        ) {
            val barCount = 42
            val gap = 4.dp.toPx()
            val barW = (size.width - gap * (barCount - 1)) / barCount
            for (i in 0 until barCount) {
                val norm = i.toFloat() / barCount
                val wave = 0.22f + 0.78f * abs(
                    sin(wavePhase + norm * 6.5f + clock.second * 0.2f),
                ).toFloat()
                val h = size.height * wave
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(tokens.primaryText, accentColor, accentColor.copy(alpha = 0.25f)),
                        startY = size.height - h,
                        endY = size.height,
                    ),
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                )
            }
        }
    }
}

@Composable
private fun OrbitalChronoClockLayout(
    clock: TimeFormatUtils.FormattedClock,
    config: LandscapeConfig,
    accentColor: Color,
    digitColor: Color,
    isWide: Boolean,
    digitSp: TextUnit,
    nextAlarmLabel: String?,
) {
    val tokens = LocalClkTokens.current
    val exactSec = clock.second + clock.millis / 1000f
    val sweep = (exactSec / 60f) * 360f

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Box(
            modifier = Modifier.size(if (isWide) 196.dp else 148.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.44f
                drawCircle(
                    color = tokens.border,
                    radius = r,
                    center = c,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )

                val minAngle = ((clock.minute + clock.second / 60f) * 6f - 90f) * (PI / 180.0)
                val hrAngle = (((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f) * (PI / 180.0)

                drawLine(
                    color = tokens.primaryText,
                    start = c,
                    end = Offset(
                        c.x + (r * 0.52f * cos(hrAngle)).toFloat(),
                        c.y + (r * 0.52f * sin(hrAngle)).toFloat(),
                    ),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accentColor,
                    start = c,
                    end = Offset(
                        c.x + (r * 0.74f * cos(minAngle)).toFloat(),
                        c.y + (r * 0.74f * sin(minAngle)).toFloat(),
                    ),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(color = tokens.primaryText, radius = 4.dp.toPx(), center = c)
            }
        }

        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            if (config.showDateAndAlarm) {
                Text(
                    text = clock.dateText,
                    fontFamily = ShareTechMonoFamily,
                    fontSize = 13.sp,
                    letterSpacing = 1.6.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = clock.hoursMinutes,
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Bold,
                fontSize = digitSp,
                color = digitColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("landscape_clock_digits"),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (config.showSeconds) {
                    Text(
                        text = "SEC :${clock.seconds}",
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                CyberBadge(text = clock.period, highlighted = true, accentColor = accentColor)
            }
            if (config.showDateAndAlarm && nextAlarmLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ALARM // $nextAlarmLabel",
                    fontFamily = ShareTechMonoFamily,
                    fontSize = 12.sp,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StealthMinimalClockLayout(
    clock: TimeFormatUtils.FormattedClock,
    config: LandscapeConfig,
    accentColor: Color,
    digitColor: Color,
    digitSp: TextUnit,
    nextAlarmLabel: String?,
) {
    val tokens = LocalClkTokens.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = clock.hoursMinutes,
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Medium,
                fontSize = digitSp,
                letterSpacing = 5.sp,
                color = digitColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("landscape_clock_digits"),
            )
            if (config.showSeconds) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = clock.seconds,
                    fontFamily = ShareTechMonoFamily,
                    fontSize = (digitSp.value * 0.34f).coerceIn(18f, 36f).sp,
                    color = accentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(1.dp)
                .background(accentColor.copy(alpha = 0.45f)),
        )

        if (config.showDateAndAlarm) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = buildString {
                    append(clock.dateText)
                    append("  •  ")
                    append(clock.period)
                    if (nextAlarmLabel != null) {
                        append("  •  ALM ")
                        append(nextAlarmLabel)
                    }
                },
                fontFamily = ShareTechMonoFamily,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LandscapeCustomizationDock(
    appTheme: AppThemeStyle,
    config: LandscapeConfig,
    use24Hour: Boolean,
    accentColor: Color,
    canExitManually: Boolean,
    onInteract: () -> Unit,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onUpdateConfig: ((LandscapeConfig) -> LandscapeConfig) -> Unit,
    onToggle24Hour: () -> Unit,
    onClose: () -> Unit,
    onExitDeskMode: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.voidBg.copy(alpha = 0.95f), tokens.cardShape)
            .border(1.dp, accentColor.copy(alpha = 0.7f), tokens.cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onInteract() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SL8 HUD CUSTOMIZER",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.primaryText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canExitManually) {
                    OutlinedButton(
                        onClick = onExitDeskMode,
                        modifier = Modifier.height(40.dp),
                        shape = tokens.badgeShape,
                        border = BorderStroke(1.dp, tokens.border),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Text(
                            text = "EXIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primaryText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier.height(40.dp),
                    shape = tokens.badgeShape,
                    border = BorderStroke(1.dp, accentColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.accentContainer,
                        contentColor = accentColor,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        text = "DONE",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Theme Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "THEME:",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                maxLines = 1,
                softWrap = false,
            )
            AppThemeStyle.entries.forEach { style ->
                val selected = style == appTheme
                HudToggleChip(
                    label = style.shortLabel,
                    active = selected,
                    accentColor = accentColor,
                ) {
                    onInteract()
                    onSelectTheme(style)
                }
            }
        }

        // Style & Color Row (horizontally scrollable so chips NEVER clip or wrap on compact landscape screens!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "STYLE:",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                maxLines = 1,
                softWrap = false,
            )
            LandscapeStyle.entries.forEach { style ->
                val selected = style == config.style
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .background(
                            if (selected) accentColor else tokens.surface,
                            tokens.badgeShape,
                        )
                        .border(
                            1.dp,
                            if (selected) accentColor else tokens.border,
                            tokens.badgeShape,
                        )
                        .clickable {
                            onInteract()
                            onUpdateConfig { it.copy(style = style) }
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("landscape_style_${style.name}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = style.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.onAccent else tokens.primaryText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "COLOR:",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                maxLines = 1,
                softWrap = false,
            )
            LandscapeColorMode.entries.forEach { mode ->
                val selected = mode == config.colorMode
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .background(
                            if (selected) accentColor else tokens.surface,
                            tokens.badgeShape,
                        )
                        .border(
                            1.dp,
                            if (selected) accentColor else tokens.border,
                            tokens.badgeShape,
                        )
                        .clickable {
                            onInteract()
                            onUpdateConfig { it.copy(colorMode = mode) }
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.onAccent else tokens.primaryText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Quick Feature Toggles + Brightness Dimmer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HudToggleChip("SEC", config.showSeconds, accentColor) {
                onInteract()
                onUpdateConfig { it.copy(showSeconds = !it.showSeconds) }
            }
            HudToggleChip("DATE", config.showDateAndAlarm, accentColor) {
                onInteract()
                onUpdateConfig { it.copy(showDateAndAlarm = !it.showDateAndAlarm) }
            }
            HudToggleChip("FX", config.showGridAndScanlines, accentColor) {
                onInteract()
                onUpdateConfig { it.copy(showGridAndScanlines = !it.showGridAndScanlines) }
            }
            HudToggleChip(if (use24Hour) "24H" else "12H", use24Hour, accentColor) {
                onInteract()
                onToggle24Hour()
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Rounded.Brightness6,
                contentDescription = "HUD Brightness",
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Slider(
                value = config.brightness,
                onValueChange = { v ->
                    onInteract()
                    onUpdateConfig { it.copy(brightness = v) }
                },
                valueRange = 0.25f..1.0f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = tokens.surfaceElevated,
                ),
            )
        }
    }
}

@Composable
private fun HudToggleChip(
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    Box(
        modifier = Modifier
            .height(38.dp)
            .background(
                if (active) tokens.accentContainer else tokens.surface,
                tokens.badgeShape,
            )
            .border(
                1.dp,
                if (active) accentColor else tokens.border,
                tokens.badgeShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accentColor else tokens.mutedText,
            maxLines = 1,
            softWrap = false,
        )
    }
}
