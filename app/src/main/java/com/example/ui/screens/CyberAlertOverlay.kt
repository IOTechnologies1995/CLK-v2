package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveAlert
import com.example.model.AlertEffect
import com.example.ui.components.CyberBadge
import com.example.ui.theme.AeroAqua
import com.example.ui.theme.AeroSky
import com.example.ui.theme.LocalClkTokens
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RetroPhosphor
import com.example.ui.theme.ShareTechMonoFamily
import com.example.ui.theme.Y2kChrome
import com.example.ui.theme.Y2kCobalt
import com.example.ui.theme.Y2kCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private fun Context.findAlertActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun CyberAlertOverlay(
    alert: ActiveAlert,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onRestartTimer: () -> Unit,
    onAddOneMinute: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    val context = LocalContext.current

    BackHandler(enabled = true) {
        onDismiss()
    }

    DisposableEffect(context) {
        val window = context.findAlertActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "alert_fx")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_wave",
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vortex_rot",
    )
    val beatPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beat_pulse",
    )

    // Pick signature accent per effect or active theme
    val fxAccent = when (alert.effect) {
        AlertEffect.CRT_PHOSPHOR_WAVE -> RetroPhosphor
        AlertEffect.AERO_AURORA_BUBBLES -> AeroSky
        AlertEffect.Y2K_CHROME_STARBURST -> Y2kCyan
        else -> tokens.accent
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .testTag("cyber_alert_overlay"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val maxR = size.minDimension * 0.56f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        fxAccent.copy(alpha = 0.22f + 0.14f * beatPulse),
                        fxAccent.copy(alpha = 0.06f),
                        tokens.background,
                    ),
                    center = center,
                    radius = size.maxDimension * 0.68f,
                ),
            )

            when (alert.effect) {
                AlertEffect.SONIC_RADAR -> {
                    for (ring in 0 until 4) {
                        val phase = (pulseProgress + ring * 0.25f) % 1f
                        val radius = maxR * 0.18f + maxR * 1.1f * phase
                        val alpha = (1f - phase).coerceIn(0f, 1f) * 0.78f
                        drawCircle(
                            color = if (ring % 2 == 0) fxAccent.copy(alpha = alpha) else tokens.primaryText.copy(alpha = alpha * 0.7f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = (3.5f * (1f - phase) + 1f).dp.toPx()),
                        )
                    }
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.96f to fxAccent.copy(alpha = 0.42f),
                            1.0f to tokens.primaryText.copy(alpha = 0.85f),
                            center = center,
                        ),
                        startAngle = rotationAngle,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = Offset(center.x - maxR, center.y - maxR),
                        size = Size(maxR * 2f, maxR * 2f),
                    )
                    for (i in 0 until 48) {
                        val deg = i * 7.5f + rotationAngle * 0.25f
                        val rad = deg * (PI / 180.0)
                        val spike = (10f + 22f * abs(sin(rad * 4.0 + pulseProgress * 2.0 * PI)).toFloat()).dp.toPx()
                        val r0 = maxR * 0.66f
                        val r1 = r0 + spike * (0.6f + 0.4f * beatPulse)
                        drawLine(
                            color = tokens.accentBright.copy(alpha = 0.68f),
                            start = Offset(
                                center.x + (r0 * cos(rad)).toFloat(),
                                center.y + (r0 * sin(rad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (r1 * cos(rad)).toFloat(),
                                center.y + (r1 * sin(rad)).toFloat(),
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                AlertEffect.MATRIX_GLITCH -> {
                    val bandCount = 16
                    for (b in 0 until bandCount) {
                        val yPos = ((b.toFloat() / bandCount + pulseProgress) % 1f) * size.height
                        val bandH = (2f + 10f * abs(sin(b * 1.7 + beatPulse * PI)).toFloat()).dp.toPx()
                        drawRect(
                            color = if (b % 3 == 0) tokens.primaryText.copy(alpha = 0.14f) else fxAccent.copy(alpha = 0.18f),
                            topLeft = Offset(0f, yPos),
                            size = Size(size.width, bandH),
                        )
                    }
                    val cols = 28
                    val colW = size.width / cols
                    for (c in 0 until cols) {
                        val energy = abs(sin(c * 0.45 + pulseProgress * 2.0 * PI * 2.0)).toFloat()
                        val h = size.height * 0.18f * (0.25f + 0.75f * energy)
                        drawRect(
                            color = fxAccent.copy(alpha = 0.34f),
                            topLeft = Offset(c * colW + 2.dp.toPx(), size.height - h),
                            size = Size(colW - 4.dp.toPx(), h),
                        )
                        drawRect(
                            color = tokens.primaryText.copy(alpha = 0.14f),
                            topLeft = Offset(c * colW + 2.dp.toPx(), 0f),
                            size = Size(colW - 4.dp.toPx(), h * 0.55f),
                        )
                    }
                }

                AlertEffect.PLASMA_VORTEX -> {
                    for (layer in 0 until 4) {
                        val r = maxR * (0.48f + layer * 0.17f)
                        val dir = if (layer % 2 == 0) 1f else -1f
                        val start = rotationAngle * dir * (1f + layer * 0.25f)
                        for (seg in 0 until 3) {
                            drawArc(
                                color = if (layer % 2 == 0) fxAccent.copy(alpha = 0.78f - layer * 0.14f)
                                else tokens.primaryText.copy(alpha = 0.62f - layer * 0.1f),
                                startAngle = start + seg * 120f,
                                sweepAngle = 62f,
                                useCenter = false,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = (5f - layer * 0.8f).dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    for (node in 0 until 12) {
                        val angleRad = ((rotationAngle * 1.4f + node * 30f) * PI / 180.0)
                        val orbitR = maxR * (0.55f + 0.25f * sin(pulseProgress * 2.0 * PI + node).toFloat())
                        val pos = Offset(
                            center.x + (orbitR * cos(angleRad)).toFloat(),
                            center.y + (orbitR * sin(angleRad)).toFloat(),
                        )
                        drawCircle(color = fxAccent.copy(alpha = 0.45f), radius = 7.dp.toPx(), center = pos)
                        drawCircle(color = tokens.primaryText, radius = 3.dp.toPx(), center = pos)
                    }
                }

                AlertEffect.CRT_PHOSPHOR_WAVE -> {
                    // Retro Green CRT Oscilloscope dual harmonic wave + scanlines
                    val scanStep = 5.dp.toPx()
                    var sy = 0f
                    while (sy < size.height) {
                        drawLine(
                            color = RetroPhosphor.copy(alpha = 0.08f),
                            start = Offset(0f, sy),
                            end = Offset(size.width, sy),
                            strokeWidth = 1.2f,
                        )
                        sy += scanStep
                    }
                    // Oscilloscope waveforms
                    for (waveIdx in 0..2) {
                        val path = Path()
                        val amp = (34f + 26f * beatPulse) * (1f - waveIdx * 0.22f)
                        val freq = 2.6 + waveIdx * 1.3
                        val steps = 64
                        for (i in 0..steps) {
                            val x = (i.toFloat() / steps) * size.width
                            val norm = i.toFloat() / steps
                            val y = center.y + (sin(norm * freq * 2.0 * PI + pulseProgress * 4.0 * PI + waveIdx) * amp.dp.toPx()).toFloat()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = if (waveIdx == 0) RetroPhosphor else RetroPhosphor.copy(alpha = 0.45f),
                            style = Stroke(width = (3.4f - waveIdx * 0.8f).dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    // Rolling CRT refresh sweep
                    val beamY = pulseProgress * size.height
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, RetroPhosphor.copy(alpha = 0.22f), Color.Transparent),
                            startY = beamY - 36.dp.toPx(),
                            endY = beamY + 36.dp.toPx(),
                        ),
                        topLeft = Offset(0f, beamY - 36.dp.toPx()),
                        size = Size(size.width, 72.dp.toPx()),
                    )
                }

                AlertEffect.AERO_AURORA_BUBBLES -> {
                    // Frutiger Aero luminous rising glass bubbles + aurora light sweep
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.45f to AeroSky.copy(alpha = 0.32f),
                            0.75f to AeroAqua.copy(alpha = 0.28f),
                            1.0f to Color.Transparent,
                            center = center,
                        ),
                        startAngle = rotationAngle,
                        sweepAngle = 220f,
                        useCenter = false,
                        topLeft = Offset(center.x - maxR * 0.9f, center.y - maxR * 0.9f),
                        size = Size(maxR * 1.8f, maxR * 1.8f),
                        style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round),
                    )
                    for (b in 0 until 14) {
                        val fracX = ((b * 0.17f + 0.08f) % 0.86f) + 0.07f
                        val rise = (pulseProgress + b * 0.13f) % 1f
                        val bx = size.width * fracX + sin(rise * 2.0 * PI + b).toFloat() * 18.dp.toPx()
                        val by = size.height * (1.1f - rise * 1.25f)
                        val br = (16f + (b % 4) * 12f + beatPulse * 5f).dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    AeroSky.copy(alpha = 0.28f),
                                    AeroAqua.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(bx - br * 0.28f, by - br * 0.28f),
                                radius = br,
                            ),
                            radius = br,
                            center = Offset(bx, by),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = br * 0.92f,
                            center = Offset(bx, by),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                }

                AlertEffect.Y2K_CHROME_STARBURST -> {
                    // Hyper-speed Y2K perspective warp rays + rotating chrome starburst
                    for (ray in 0 until 24) {
                        val deg = ray * 15f + rotationAngle * 0.5f
                        val rad = deg * (PI / 180.0)
                        val startR = maxR * (0.20f + 0.15f * pulseProgress)
                        val endR = size.maxDimension * 0.72f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Y2kChrome.copy(alpha = 0.8f),
                                    Y2kCyan.copy(alpha = 0.45f),
                                    Y2kCobalt.copy(alpha = 0.1f),
                                ),
                                start = Offset(
                                    center.x + (startR * cos(rad)).toFloat(),
                                    center.y + (startR * sin(rad)).toFloat(),
                                ),
                                end = Offset(
                                    center.x + (endR * cos(rad)).toFloat(),
                                    center.y + (endR * sin(rad)).toFloat(),
                                ),
                            ),
                            start = Offset(
                                center.x + (startR * cos(rad)).toFloat(),
                                center.y + (startR * sin(rad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (endR * cos(rad)).toFloat(),
                                center.y + (endR * sin(rad)).toFloat(),
                            ),
                            strokeWidth = if (ray % 3 == 0) 3.dp.toPx() else 1.2.dp.toPx(),
                        )
                    }
                    // Pulsing metallic concentric ovals/circles
                    for (ring in 0 until 3) {
                        val phase = (pulseProgress + ring * 0.33f) % 1f
                        val r = maxR * (0.25f + phase * 0.95f)
                        drawCircle(
                            color = if (ring % 2 == 0) Y2kChrome.copy(alpha = (1f - phase) * 0.85f)
                            else Y2kCyan.copy(alpha = (1f - phase) * 0.8f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Foreground Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = fxAccent,
                    modifier = Modifier.size(20.dp),
                )
                CyberBadge(
                    text = "${alert.sound.displayName} // ${alert.effect.displayName}",
                    highlighted = true,
                    accentColor = fxAccent,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Text(
                    text = if (alert is ActiveAlert.AlarmAlert) "ALARM TRIGGERED" else "TIMER COMPLETE",
                    fontFamily = ShareTechMonoFamily,
                    fontSize = 14.sp,
                    letterSpacing = 3.sp,
                    color = fxAccent,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(modifier = Modifier.height(10.dp))

                val glitchOffset = if (alert.effect == AlertEffect.MATRIX_GLITCH) {
                    ((beatPulse - 0.5f) * 6f).dp
                } else {
                    0.dp
                }

                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = alert.title,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        letterSpacing = 2.sp,
                        color = fxAccent.copy(alpha = 0.35f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.offset(x = glitchOffset + 2.dp, y = 2.dp),
                    )
                    Text(
                        text = alert.title,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        letterSpacing = 2.sp,
                        color = tokens.primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = alert.subtitle.uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.mutedText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("dismiss_alert_button"),
                    shape = tokens.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = fxAccent,
                        contentColor = tokens.onAccent,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOff,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (alert is ActiveAlert.AlarmAlert) "DISMISS ALARM" else "STOP ALERT",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = OrbitronFamily,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                when (alert) {
                    is ActiveAlert.AlarmAlert -> {
                        OutlinedButton(
                            onClick = onSnooze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("snooze_alert_button"),
                            shape = tokens.buttonShape,
                            border = BorderStroke(1.2.dp, fxAccent),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = tokens.accentContainer.copy(alpha = 0.85f),
                                contentColor = tokens.primaryText,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = null,
                                tint = fxAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SNOOZE (${alert.alarm.snoozeMinutes} MIN)",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    is ActiveAlert.TimerAlert -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onAddOneMinute,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("timer_alert_add_min_button"),
                                shape = tokens.buttonShape,
                                border = BorderStroke(1.dp, fxAccent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = tokens.surface.copy(alpha = 0.9f),
                                    contentColor = fxAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "+1 MIN",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            OutlinedButton(
                                onClick = onRestartTimer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("timer_alert_restart_button"),
                                shape = tokens.buttonShape,
                                border = BorderStroke(1.dp, tokens.primaryText.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = tokens.surface.copy(alpha = 0.9f),
                                    contentColor = tokens.primaryText,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "RESTART",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
