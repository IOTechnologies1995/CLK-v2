package com.example.ui.components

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalClkTokens
import com.example.ui.theme.OrbitronFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun CyberGridBackground(
    modifier: Modifier = Modifier,
    showGrid: Boolean = true,
    accentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalClkTokens.current
    val resolvedAccent = accentColor ?: tokens.accent

    val infiniteTransition = rememberInfiniteTransition(label = "theme_bg_anim")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scanline_y",
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aero_float",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background),
    ) {
        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (tokens.style) {
                    AppThemeStyle.CYBER -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = 0.10f),
                                    resolvedAccent.copy(alpha = 0.02f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.14f),
                                radius = size.maxDimension * 0.65f,
                            ),
                        )
                        val step = 34.dp.toPx()
                        val gridColor = resolvedAccent.copy(alpha = 0.045f)
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                            x += step
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                            y += step
                        }
                        val scanY = size.height * scanProgress
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, resolvedAccent.copy(alpha = 0.07f), Color.Transparent),
                                startY = scanY - 48.dp.toPx(),
                                endY = scanY + 48.dp.toPx(),
                            ),
                            topLeft = Offset(0f, scanY - 48.dp.toPx()),
                            size = Size(size.width, 96.dp.toPx()),
                        )
                    }

                    AppThemeStyle.RETRO -> {
                        // Phosphor CRT central glow + crisp horizontal CRT scanlines
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = 0.14f),
                                    resolvedAccent.copy(alpha = 0.03f),
                                    Color.Black.copy(alpha = 0.4f),
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.35f),
                                radius = size.maxDimension * 0.72f,
                            ),
                        )
                        val lineGap = 4.dp.toPx()
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(
                                color = Color.Black.copy(alpha = 0.32f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.5f,
                            )
                            y += lineGap
                        }
                        // Rolling CRT refresh bar
                        val beamY = size.height * scanProgress
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, resolvedAccent.copy(alpha = 0.10f), Color.Transparent),
                                startY = beamY - 26.dp.toPx(),
                                endY = beamY + 26.dp.toPx(),
                            ),
                            topLeft = Offset(0f, beamY - 26.dp.toPx()),
                            size = Size(size.width, 52.dp.toPx()),
                        )
                    }

                    AppThemeStyle.CLASSIC -> {
                        // Subtle warm brushed-metal studio vignette
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = 0.07f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f),
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.25f),
                                radius = size.maxDimension * 0.8f,
                            ),
                        )
                    }

                    AppThemeStyle.AERO -> {
                        // Frutiger Aero luminous ocean-sky gradient + floating glossy light orbs
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = 0.20f),
                                    tokens.accentSecondary.copy(alpha = 0.06f),
                                    tokens.background,
                                ),
                            ),
                        )
                        val orbCenters = listOf(
                            Offset(size.width * 0.18f, size.height * 0.22f + sin(floatPhase) * 18.dp.toPx()),
                            Offset(size.width * 0.84f, size.height * 0.16f + sin(floatPhase + 1.8f) * 22.dp.toPx()),
                            Offset(size.width * 0.72f, size.height * 0.74f + sin(floatPhase + 3.4f) * 16.dp.toPx()),
                        )
                        val radii = listOf(96.dp.toPx(), 74.dp.toPx(), 110.dp.toPx())
                        orbCenters.forEachIndexed { idx, c ->
                            val r = radii[idx]
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        resolvedAccent.copy(alpha = 0.12f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                                    radius = r,
                                ),
                                radius = r,
                                center = c,
                            )
                        }
                    }

                    AppThemeStyle.Y2K -> {
                        // Liquid chrome diagonal metallic sheen + electric Y2K tech grid
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    tokens.accentSecondary.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    resolvedAccent.copy(alpha = 0.12f),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height),
                            ),
                        )
                        val step = 42.dp.toPx()
                        val gridCol = tokens.primaryText.copy(alpha = 0.055f)
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(gridCol, Offset(x, 0f), Offset(x, size.height), 1f)
                            x += step
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(gridCol, Offset(0f, y), Offset(size.width, y), 1f)
                            y += step
                        }
                        // Metallic reflection sweep
                        val sweepY = size.height * scanProgress
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), resolvedAccent.copy(alpha = 0.22f), Color.Transparent),
                            ),
                            start = Offset(0f, sweepY),
                            end = Offset(size.width, sweepY - 36.dp.toPx()),
                            strokeWidth = 3.dp.toPx(),
                        )
                    }
                }
            }
        }
        content()
    }
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color? = null,
    shape: Shape? = null,
    containerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalClkTokens.current
    val resolvedAccent = accentColor ?: tokens.accent
    val resolvedShape = shape ?: tokens.cardShape
    val resolvedContainer = containerColor ?: if (highlighted) tokens.surfaceElevated else tokens.surface
    val borderColor = if (highlighted) resolvedAccent.copy(alpha = 0.78f) else tokens.border

    Surface(
        modifier = modifier.drawWithContent {
            drawContent()
            if (tokens.isGlossy) {
                // Glossy top glass highlight for Aero & Y2K
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isY2k) 0.14f else 0.18f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f,
                    ),
                    size = Size(size.width, size.height * 0.42f),
                )
            } else if (tokens.style == AppThemeStyle.CYBER || tokens.isCrt) {
                // Corner HUD targeting brackets
                val tick = 9.dp.toPx()
                val stroke = 1.6.dp.toPx()
                val bracketColor = if (highlighted) resolvedAccent else resolvedAccent.copy(alpha = 0.38f)
                drawLine(bracketColor, Offset(size.width - tick, 1.dp.toPx()), Offset(size.width - 1.dp.toPx(), 1.dp.toPx()), stroke)
                drawLine(bracketColor, Offset(size.width - 1.dp.toPx(), 1.dp.toPx()), Offset(size.width - 1.dp.toPx(), tick), stroke)
                drawLine(bracketColor, Offset(1.dp.toPx(), size.height - tick), Offset(1.dp.toPx(), size.height - 1.dp.toPx()), stroke)
                drawLine(bracketColor, Offset(1.dp.toPx(), size.height - 1.dp.toPx()), Offset(tick, size.height - 1.dp.toPx()), stroke)
            }
        },
        shape = resolvedShape,
        color = resolvedContainer,
        border = BorderStroke(if (highlighted) 1.3.dp else 1.dp, borderColor),
        tonalElevation = if (highlighted) 4.dp else 1.dp,
    ) {
        Box(content = content)
    }
}

@Composable
fun SplitFlapTile(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    subLabel: String? = null,
) {
    val tokens = LocalClkTokens.current
    val resolvedAccent = accentColor ?: tokens.accent
    val tileShape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .clip(tileShape)
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.surfaceElevated,
                    0.48f to tokens.surface,
                    0.50f to Color.Black.copy(alpha = 0.72f),
                    0.52f to tokens.surfaceElevated.copy(alpha = 0.94f),
                    1.0f to tokens.voidBg,
                ),
            )
            .border(1.2.dp, tokens.border, tileShape)
            .drawWithContent {
                drawContent()
                val midY = size.height * 0.5f
                // Mechanical split-flap crease & side hinge pins
                drawLine(
                    color = Color.Black.copy(alpha = 0.75f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2.4.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, midY + 2.dp.toPx()),
                    end = Offset(size.width, midY + 2.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
                val pinW = 4.dp.toPx()
                val pinH = 12.dp.toPx()
                drawRect(
                    color = resolvedAccent.copy(alpha = 0.65f),
                    topLeft = Offset(2.dp.toPx(), midY - pinH / 2f),
                    size = Size(pinW, pinH),
                )
                drawRect(
                    color = resolvedAccent.copy(alpha = 0.65f),
                    topLeft = Offset(size.width - pinW - 2.dp.toPx(), midY - pinH / 2f),
                    size = Size(pinW, pinH),
                )
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = OrbitronFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = tokens.primaryText,
            maxLines = 1,
            softWrap = false,
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = resolvedAccent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 2.dp, start = 2.dp),
            )
        }
    }
}

@Composable
fun CyberSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalClkTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .background(tokens.accent),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "// $title",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun CyberBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color? = null,
) {
    val tokens = LocalClkTokens.current
    val resolvedAccent = accentColor ?: tokens.accent
    val bg = if (highlighted) tokens.accentContainer else tokens.surfaceElevated
    val border = if (highlighted) resolvedAccent.copy(alpha = 0.7f) else tokens.border
    val textColor = if (highlighted) resolvedAccent else tokens.primaryText.copy(alpha = 0.88f)
    Box(
        modifier = modifier
            .background(bg, tokens.badgeShape)
            .border(1.dp, border, tokens.badgeShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

object TimeFormatUtils {

    data class FormattedClock(
        val hours: String,
        val minutes: String,
        val hoursMinutes: String,
        val seconds: String,
        val period: String,
        val dateText: String,
        val zoneTag: String,
        val hour24: Int,
        val minute: Int,
        val second: Int,
        val millis: Int,
    )

    fun formatLocalClock(nowMillis: Long, use24Hour: Boolean): FormattedClock {
        val tz = TimeZone.getDefault()
        return formatZoneClock(nowMillis, tz, use24Hour)
    }

    fun formatZoneClock(nowMillis: Long, tz: TimeZone, use24Hour: Boolean): FormattedClock {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val millis = cal.get(Calendar.MILLISECOND)

        val displayHour = if (use24Hour) {
            hour24
        } else {
            when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
        }
        val period = if (use24Hour) "24H" else if (hour24 < 12) "AM" else "PM"
        val hrStr = String.format(Locale.US, "%02d", displayHour)
        val minStr = String.format(Locale.US, "%02d", minute)
        val hm = "$hrStr:$minStr"
        val sec = String.format(Locale.US, "%02d", second)

        val dateFmt = SimpleDateFormat("EEE • MMM dd, yyyy", Locale.US).apply { timeZone = tz }
        val offsetMillis = tz.getOffset(nowMillis)
        val offsetHours = offsetMillis / 3_600_000
        val offsetRemMins = abs((offsetMillis % 3_600_000) / 60_000)
        val sign = if (offsetMillis >= 0) "+" else "-"
        val utcStr = if (offsetRemMins == 0) {
            "UTC$sign${abs(offsetHours)}"
        } else {
            String.format(Locale.US, "UTC%s%d:%02d", sign, abs(offsetHours), offsetRemMins)
        }
        val shortName = tz.getDisplayName(tz.inDaylightTime(Date(nowMillis)), TimeZone.SHORT, Locale.US)

        return FormattedClock(
            hours = hrStr,
            minutes = minStr,
            hoursMinutes = hm,
            seconds = sec,
            period = period,
            dateText = dateFmt.format(Date(nowMillis)).uppercase(Locale.US),
            zoneTag = "$shortName • $utcStr",
            hour24 = hour24,
            minute = minute,
            second = second,
            millis = millis,
        )
    }

    fun formatRelativeZoneDelta(nowMillis: Long, targetZoneId: String): String {
        val localTz = TimeZone.getDefault()
        val targetTz = TimeZone.getTimeZone(targetZoneId)
        val diffMillis = targetTz.getOffset(nowMillis) - localTz.getOffset(nowMillis)
        val diffHours = diffMillis / 3_600_000.0

        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance(targetTz).apply { timeInMillis = nowMillis }
        val dayDelta = targetCal.get(Calendar.DAY_OF_YEAR) - localCal.get(Calendar.DAY_OF_YEAR) +
            (targetCal.get(Calendar.YEAR) - localCal.get(Calendar.YEAR)) * 365

        val dayLabel = when {
            dayDelta > 0 -> "TOMORROW"
            dayDelta < 0 -> "YESTERDAY"
            else -> "TODAY"
        }

        val hoursText = when {
            abs(diffHours) < 0.01 -> "LOCAL SYNC"
            diffHours % 1.0 == 0.0 -> {
                val h = diffHours.toInt()
                if (h > 0) "+${h}H" else "${h}H"
            }
            else -> {
                val sign = if (diffHours > 0) "+" else ""
                String.format(Locale.US, "%s%.1fH", sign, diffHours)
            }
        }
        return "$dayLabel • $hoursText"
    }

    fun formatTimerDisplay(millis: Long): Pair<String, String> {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val tenths = ((clamped % 1000L) / 100L).toInt()
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        val main = if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return main to ".${tenths}"
    }
}

fun Dp.coerceMinTouchTarget(): Dp = if (this < 48.dp) 48.dp else this
