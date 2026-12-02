package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertEffect
import com.example.model.CyberSound
import com.example.model.TimerPreset
import com.example.model.TimerStatus
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.TimeFormatUtils
import com.example.ui.theme.LocalClkTokens
import com.example.ui.theme.OrbitronFamily
import com.example.viewmodel.ClkViewModel
import com.example.viewmodel.TimerUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    timer: TimerUiState,
    presets: List<TimerPreset>,
    previewingSound: CyberSound?,
    onSetDuration: (Long, String?) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onSelectSound: (CyberSound) -> Unit,
    onSelectEffect: (AlertEffect) -> Unit,
    onPreviewSound: (CyberSound) -> Unit,
    onTestAlert: () -> Unit,
    onSaveCustomPreset: (String, Long) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalClkTokens.current
    var showCustomPicker by rememberSaveable { mutableStateOf(false) }
    var showFxPanel by rememberSaveable { mutableStateOf(false) }

    val progress = remember(timer.remainingMillis, timer.totalMillis) {
        if (timer.totalMillis <= 0L) 0f
        else (timer.remainingMillis.toFloat() / timer.totalMillis.toFloat()).coerceIn(0f, 1f)
    }

    val (mainDigits, tenths) = remember(timer.remainingMillis) {
        TimeFormatUtils.formatTimerDisplay(timer.remainingMillis)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "timer_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SL8 TIMER",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                OutlinedButton(
                    onClick = onTestAlert,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("test_timer_alert_button"),
                    shape = tokens.buttonShape,
                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.accentContainer,
                        contentColor = tokens.accent,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Test Timer Alert",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "TEST FX",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Radial Countdown Ring
        item(key = "timer_dial") {
            CyberTimerRing(
                mainDigits = mainDigits,
                tenths = tenths,
                progress = progress,
                status = timer.status,
                label = timer.label,
                onTapDial = {
                    if (timer.status == TimerStatus.IDLE) {
                        showCustomPicker = !showCustomPicker
                    }
                },
            )
        }

        // Inline Custom H:M:S Editor (when IDLE and expanded)
        item(key = "custom_duration_editor") {
            AnimatedVisibility(visible = showCustomPicker && timer.status == TimerStatus.IDLE) {
                val hours = (timer.configuredSeconds / 3600L).toInt()
                val minutes = ((timer.configuredSeconds % 3600L) / 60L).toInt()
                val seconds = (timer.configuredSeconds % 60L).toInt()

                CyberCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = true,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CyberSectionHeader(
                            title = "CUSTOM DURATION",
                            trailing = {
                                OutlinedButton(
                                    onClick = {
                                        onSaveCustomPreset(
                                            ClkViewModel.formatCompactDuration(timer.configuredSeconds),
                                            timer.configuredSeconds,
                                        )
                                    },
                                    modifier = Modifier.height(40.dp),
                                    shape = tokens.badgeShape,
                                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Save Preset",
                                        tint = tokens.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "SAVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.accent,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DurationStepper(
                                value = hours,
                                label = "HRS",
                                onDelta = { d ->
                                    val nextH = (hours + d).coerceIn(0, 23)
                                    val total = nextH * 3600L + minutes * 60L + seconds
                                    onSetDuration(total.coerceAtLeast(1L), "CUSTOM TIMER")
                                },
                            )
                            DurationStepper(
                                value = minutes,
                                label = "MIN",
                                onDelta = { d ->
                                    val nextM = (minutes + d + 60) % 60
                                    val total = hours * 3600L + nextM * 60L + seconds
                                    onSetDuration(total.coerceAtLeast(1L), "CUSTOM TIMER")
                                },
                            )
                            DurationStepper(
                                value = seconds,
                                label = "SEC",
                                onDelta = { d ->
                                    val nextS = (seconds + d + 60) % 60
                                    val total = hours * 3600L + minutes * 60L + nextS
                                    onSetDuration(total.coerceAtLeast(1L), "CUSTOM TIMER")
                                },
                            )
                        }
                    }
                }
            }
        }

        // Primary Timer Controls — Compact contentPadding + single-line labels prevent RESET wrapping on any device!
        item(key = "timer_controls") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1.0f)
                        .height(56.dp)
                        .testTag("timer_reset_button"),
                    shape = tokens.buttonShape,
                    border = BorderStroke(1.dp, tokens.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.surface,
                        contentColor = tokens.primaryText,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset Timer",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RESET",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        if (timer.status == TimerStatus.RUNNING) onPause() else onStartOrResume()
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .height(56.dp)
                        .testTag("timer_start_pause_button"),
                    shape = tokens.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timer.status == TimerStatus.RUNNING) tokens.primaryText else tokens.accent,
                        contentColor = tokens.onAccent,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = if (timer.status == TimerStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timer.status == TimerStatus.RUNNING) "Pause" else "Start",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (timer.status) {
                            TimerStatus.RUNNING -> "PAUSE"
                            TimerStatus.PAUSED -> "RESUME"
                            TimerStatus.IDLE -> "START"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onAddOneMinute,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(56.dp)
                        .testTag("timer_plus_one_button"),
                    shape = tokens.buttonShape,
                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.accentContainer,
                        contentColor = tokens.accent,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add one minute",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "1M",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Quick Presets Section
        item(key = "presets_section") {
            CyberSectionHeader(
                title = "QUICK PRESETS",
                trailing = {
                    if (timer.status == TimerStatus.IDLE) {
                        OutlinedButton(
                            onClick = { showCustomPicker = !showCustomPicker },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("toggle_custom_timer_button"),
                            shape = tokens.buttonShape,
                            border = BorderStroke(1.dp, tokens.border),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Custom Time",
                                tint = tokens.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showCustomPicker) "HIDE DIAL" else "SET TIME",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.primaryText,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val isSelected = timer.configuredSeconds == preset.durationSeconds && timer.status == TimerStatus.IDLE
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .background(
                                color = if (isSelected) tokens.accentContainer else tokens.surface,
                                shape = tokens.badgeShape,
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) tokens.accent else tokens.border,
                                shape = tokens.badgeShape,
                            )
                            .clickable {
                                onSetDuration(preset.durationSeconds, preset.label)
                            }
                            .padding(start = 12.dp, end = if (preset.id.startsWith("preset_")) 4.dp else 12.dp)
                            .testTag("timer_preset_${preset.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) tokens.accent else tokens.primaryText,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (preset.id.startsWith("preset_")) {
                            IconButton(
                                onClick = { onDeletePreset(preset.id) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Delete preset ${preset.label}",
                                    tint = tokens.mutedText,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Timer Completion Sound & Animation FX Config (10 Tones + 6 Animations)
        item(key = "timer_fx_card") {
            CyberCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFxPanel = !showFxPanel },
                highlighted = showFxPanel,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "COMPLETION AUDIO & FX",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${timer.sound.displayName} • ${timer.effect.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        CyberBadge(
                            text = if (showFxPanel) "CLOSE" else "EDIT",
                            highlighted = true,
                        )
                    }

                    AnimatedVisibility(visible = showFxPanel) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "SYNTH AUDIO TONES (${CyberSound.entries.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                            )
                            CyberSound.entries.forEach { sound ->
                                val selected = sound == timer.sound
                                val playing = sound == previewingSound
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = if (selected) tokens.accentContainer else tokens.surfaceElevated,
                                            shape = tokens.badgeShape,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accent else tokens.border,
                                            tokens.badgeShape,
                                        )
                                        .clickable { onSelectSound(sound) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = sound.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) tokens.accent else tokens.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            CyberBadge(text = sound.badge, highlighted = selected)
                                        }
                                        Text(
                                            text = sound.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = {
                                        onSelectSound(sound)
                                        onPreviewSound(sound)
                                    }) {
                                        Icon(
                                            imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = "Preview ${sound.displayName}",
                                            tint = tokens.accent,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "ANIMATION EFFECT (${AlertEffect.entries.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                            )
                            AlertEffect.entries.chunked(2).forEach { rowFx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowFx.forEach { fx ->
                                        val selected = fx == timer.effect
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .background(
                                                    color = if (selected) tokens.accent else tokens.surfaceElevated,
                                                    shape = tokens.badgeShape,
                                                )
                                                .clickable { onSelectEffect(fx) }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = fx.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) tokens.onAccent else tokens.primaryText,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "timer_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CyberTimerRing(
    mainDigits: String,
    tenths: String,
    progress: Float,
    status: TimerStatus,
    label: String,
    onTapDial: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    val infiniteTransition = rememberInfiniteTransition(label = "timer_ring_anim")
    val radarRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "timer_radar",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "timer_pulse",
    )

    CyberCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapDial),
        highlighted = status == TimerStatus.RUNNING,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(242.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension * 0.47f
                    val trackRadius = size.minDimension * 0.40f

                    if (status == TimerStatus.RUNNING) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.accent.copy(alpha = 0.14f * pulse),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = outerRadius * 1.05f,
                            ),
                            radius = outerRadius * 1.05f,
                            center = center,
                        )
                        for (i in 0 until 3) {
                            drawArc(
                                color = tokens.accent.copy(alpha = 0.48f),
                                startAngle = radarRotation + i * 120f,
                                sweepAngle = 48f,
                                useCenter = false,
                                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                                size = Size(outerRadius * 2f, outerRadius * 2f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Butt),
                            )
                        }
                    }

                    for (i in 0 until 36) {
                        val deg = i * 10f - 90f
                        val rad = deg * (PI / 180.0)
                        val inner = trackRadius - 10.dp.toPx()
                        val outer = trackRadius - 5.dp.toPx()
                        val isFilled = (i / 36f) <= progress
                        drawLine(
                            color = if (isFilled) tokens.accent.copy(alpha = 0.6f) else tokens.border.copy(alpha = 0.5f),
                            start = Offset(
                                center.x + (inner * cos(rad)).toFloat(),
                                center.y + (inner * sin(rad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (outer * cos(rad)).toFloat(),
                                center.y + (outer * sin(rad)).toFloat(),
                            ),
                            strokeWidth = 1.6.dp.toPx(),
                        )
                    }

                    drawCircle(
                        color = tokens.border,
                        radius = trackRadius,
                        center = center,
                        style = Stroke(width = 5.dp.toPx()),
                    )

                    val sweep = progress * 360f
                    if (sweep > 0.5f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to tokens.accentSecondary,
                                0.7f to tokens.accent,
                                1.0f to tokens.primaryText,
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                            size = Size(trackRadius * 2f, trackRadius * 2f),
                            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
                        )

                        val headRad = (sweep - 90f) * (PI / 180.0)
                        val headPos = Offset(
                            center.x + (trackRadius * cos(headRad)).toFloat(),
                            center.y + (trackRadius * sin(headRad)).toFloat(),
                        )
                        drawCircle(
                            color = tokens.accent.copy(alpha = 0.4f),
                            radius = 8.dp.toPx(),
                            center = headPos,
                        )
                        drawCircle(
                            color = tokens.primaryText,
                            radius = 3.5.dp.toPx(),
                            center = headPos,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = mainDigits,
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (mainDigits.length > 5) 26.sp else 36.sp,
                            color = tokens.primaryText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("timer_display_digits"),
                        )
                        if (status == TimerStatus.RUNNING || status == TimerStatus.PAUSED) {
                            Text(
                                text = tenths,
                                fontFamily = OrbitronFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 17.sp,
                                color = tokens.accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    CyberBadge(
                        text = when (status) {
                            TimerStatus.RUNNING -> "COUNTDOWN ACTIVE"
                            TimerStatus.PAUSED -> "PAUSED"
                            TimerStatus.IDLE -> "TAP TO EDIT"
                        },
                        highlighted = status == TimerStatus.RUNNING,
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationStepper(
    value: Int,
    label: String,
    onDelta: (Int) -> Unit,
) {
    val tokens = LocalClkTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = { onDelta(1) }) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Increase $label",
                tint = tokens.accent,
            )
        }
        Text(
            text = String.format(Locale.US, "%02d", value),
            fontFamily = OrbitronFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = tokens.primaryText,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText,
            maxLines = 1,
            softWrap = false,
        )
        IconButton(onClick = { onDelta(-1) }) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Decrease $label",
                tint = tokens.accent,
            )
        }
    }
}
