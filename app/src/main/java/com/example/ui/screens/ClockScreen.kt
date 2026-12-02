package com.example.ui.screens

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.AppThemeStyle
import com.example.model.WorldCity
import com.example.model.WorldCityCatalog
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.SplitFlapTile
import com.example.ui.components.TimeFormatUtils
import com.example.ui.theme.LocalClkTokens
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.tokensForTheme
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockScreen(
    nowMillis: Long,
    use24Hour: Boolean,
    appTheme: AppThemeStyle,
    worldCities: List<WorldCity>,
    onToggle24Hour: () -> Unit,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onAddWorldCity: (WorldCity) -> Unit,
    onRemoveWorldCity: (String) -> Unit,
    onEnterDeskMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalClkTokens.current
    var showAddCitySheet by rememberSaveable { mutableStateOf(false) }
    val localClock = remember(nowMillis / 100L, use24Hour) {
        TimeFormatUtils.formatLocalClock(nowMillis, use24Hour)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top Brand Bar & Quick Actions
        item(key = "clock_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "CLK",
                        style = MaterialTheme.typography.headlineLarge,
                        color = tokens.accent,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CyberBadge(text = "SL8 OS", highlighted = true)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onToggle24Hour,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_time_format_button"),
                        shape = tokens.buttonShape,
                        border = BorderStroke(1.dp, tokens.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tokens.surface,
                            contentColor = tokens.primaryText,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Text(
                            text = if (use24Hour) "24H" else "12H",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    OutlinedButton(
                        onClick = onEnterDeskMode,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("enter_desk_mode_button"),
                        shape = tokens.buttonShape,
                        border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tokens.accentContainer,
                            contentColor = tokens.accent,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Launch Futuristic Desk Clock",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "HUD",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // One-Tap Live Theme Strip (Cyber, Retro CRT, Classic Flip, Aero, Y2K)
        item(key = "theme_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppThemeStyle.entries.forEach { style ->
                    val selected = style == appTheme
                    val previewTokens = tokensForTheme(style)
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(tokens.badgeShape)
                            .background(if (selected) tokens.accentContainer else tokens.surface)
                            .border(
                                width = if (selected) 1.3.dp else 1.dp,
                                color = if (selected) tokens.accent else tokens.border,
                                shape = tokens.badgeShape,
                            )
                            .clickable { onSelectTheme(style) }
                            .padding(horizontal = 10.dp)
                            .testTag("theme_chip_${style.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(previewTokens.accent),
                        )
                        Text(
                            text = style.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) tokens.accent else tokens.primaryText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // Hero Clock (Mechanical Split-Flap for Classic theme; Animated Dial for Cyber/Retro/Aero/Y2K)
        item(key = "hero_dial") {
            if (tokens.isFlipClock) {
                ClassicFlipHeroClock(
                    clock = localClock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                )
            } else {
                ThemedChronometerDial(
                    clock = localClock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                )
            }
        }

        // World Clock Header
        item(key = "world_clock_header") {
            CyberSectionHeader(
                title = "WORLD CLOCK",
                trailing = {
                    OutlinedButton(
                        onClick = { showAddCitySheet = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_world_city_button"),
                        shape = tokens.buttonShape,
                        border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tokens.accentContainer,
                            contentColor = tokens.accent,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add World City",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ADD CITY",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                },
            )
        }

        if (worldCities.isEmpty()) {
            item(key = "empty_world_clocks") {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = tokens.accent.copy(alpha = 0.65f),
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "NO CITIES TRACKED",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.primaryText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap ADD CITY to synchronize global time zones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.mutedText,
                        )
                    }
                }
            }
        } else {
            items(worldCities, key = { it.id }) { city ->
                WorldCityCard(
                    city = city,
                    nowMillis = nowMillis,
                    use24Hour = use24Hour,
                    onRemove = { onRemoveWorldCity(city.id) },
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAddCitySheet) {
        AddWorldCityBottomSheet(
            nowMillis = nowMillis,
            use24Hour = use24Hour,
            existingCityIds = worldCities.map { it.id }.toSet(),
            onDismiss = { showAddCitySheet = false },
            onSelectCity = { city ->
                onAddWorldCity(city)
                showAddCitySheet = false
            },
        )
    }
}

@Composable
private fun ClassicFlipHeroClock(
    clock: TimeFormatUtils.FormattedClock,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalClkTokens.current
    CyberCard(
        modifier = modifier,
        highlighted = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SplitFlapTile(
                    text = clock.hours,
                    fontSize = 46.sp,
                    subLabel = clock.period,
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .testTag("local_clock_time"),
                )
                SplitFlapTile(
                    text = clock.minutes,
                    fontSize = 46.sp,
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp),
                )
                SplitFlapTile(
                    text = clock.seconds,
                    fontSize = 26.sp,
                    subLabel = "SEC",
                    modifier = Modifier
                        .width(74.dp)
                        .height(92.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = clock.dateText,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${clock.zoneTag}  //  ROTATE FOR FLIP HUD",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThemedChronometerDial(
    clock: TimeFormatUtils.FormattedClock,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalClkTokens.current
    val infiniteTransition = rememberInfiniteTransition(label = "chrono_dial")
    val outerOrbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_rotation",
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_glow",
    )

    val exactSeconds = clock.second + (clock.millis / 1000f)
    val sweepAngle = (exactSeconds / 60f) * 360f

    CyberCard(
        modifier = modifier,
        highlighted = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(242.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension * 0.47f
                    val ringRadius = size.minDimension * 0.40f
                    val innerRadius = size.minDimension * 0.34f

                    // Ambient themed halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accent.copy(alpha = 0.14f * pulseGlow),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = outerRadius * 1.1f,
                        ),
                        radius = outerRadius * 1.1f,
                        center = center,
                    )

                    // Outer rotating segmented telemetry arcs
                    for (seg in 0 until 4) {
                        val startAngle = outerOrbitAngle + seg * 90f
                        drawArc(
                            color = tokens.accent.copy(alpha = if (tokens.isY2k) 0.5f else 0.34f),
                            startAngle = startAngle,
                            sweepAngle = if (tokens.isGlossy) 58f else 42f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                            size = Size(outerRadius * 2f, outerRadius * 2f),
                            style = Stroke(
                                width = if (tokens.isY2k) 2.4.dp.toPx() else 1.6.dp.toPx(),
                                cap = if (tokens.isGlossy) StrokeCap.Round else StrokeCap.Butt,
                            ),
                        )
                    }

                    // 60 precision dial ticks
                    for (tick in 0 until 60) {
                        val angleRad = ((tick * 6f) - 90f) * (PI / 180.0)
                        val isMajor = tick % 5 == 0
                        val startR = if (isMajor) ringRadius - 10.dp.toPx() else ringRadius - 5.dp.toPx()
                        val endR = ringRadius + 1.dp.toPx()
                        val activeTick = tick <= clock.second
                        val tickColor = when {
                            tick == clock.second -> tokens.accentBright
                            isMajor && activeTick -> tokens.primaryText
                            activeTick -> tokens.accent.copy(alpha = 0.68f)
                            isMajor -> tokens.mutedText.copy(alpha = 0.55f)
                            else -> tokens.border.copy(alpha = 0.65f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(
                                center.x + (startR * cos(angleRad)).toFloat(),
                                center.y + (startR * sin(angleRad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (endR * cos(angleRad)).toFloat(),
                                center.y + (endR * sin(angleRad)).toFloat(),
                            ),
                            strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    // Base track ring
                    drawCircle(
                        color = tokens.border.copy(alpha = 0.65f),
                        radius = innerRadius,
                        center = center,
                        style = Stroke(width = 2.6.dp.toPx()),
                    )

                    // Active seconds progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to tokens.accentSecondary.copy(alpha = 0.4f),
                            0.75f to tokens.accent,
                            1.0f to tokens.primaryText,
                        ),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                        size = Size(innerRadius * 2f, innerRadius * 2f),
                        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Leading glowing orb on seconds arc
                    val headRad = (sweepAngle - 90f) * (PI / 180.0)
                    val headCenter = Offset(
                        center.x + (innerRadius * cos(headRad)).toFloat(),
                        center.y + (innerRadius * sin(headRad)).toFloat(),
                    )
                    drawCircle(
                        color = tokens.accent.copy(alpha = 0.38f),
                        radius = 7.dp.toPx(),
                        center = headCenter,
                    )
                    drawCircle(
                        color = tokens.primaryText,
                        radius = 3.2.dp.toPx(),
                        center = headCenter,
                    )
                }

                // Digital readout centered inside dial
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = clock.hoursMinutes,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        letterSpacing = 1.5.sp,
                        color = tokens.primaryText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("local_clock_time"),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ":${clock.seconds}",
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = tokens.accent,
                            maxLines = 1,
                            softWrap = false,
                        )
                        CyberBadge(text = clock.period, highlighted = true)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = clock.dateText,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${clock.zoneTag}  //  ROTATE FOR ALWAYS-ON HUD",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WorldCityCard(
    city: WorldCity,
    nowMillis: Long,
    use24Hour: Boolean,
    onRemove: () -> Unit,
) {
    val tokens = LocalClkTokens.current
    val tz = remember(city.timeZoneId) { TimeZone.getTimeZone(city.timeZoneId) }
    val cityClock = remember(nowMillis / 1000L, city.timeZoneId, use24Hour) {
        TimeFormatUtils.formatZoneClock(nowMillis, tz, use24Hour)
    }
    val deltaLabel = remember(nowMillis / 60_000L, city.timeZoneId) {
        TimeFormatUtils.formatRelativeZoneDelta(nowMillis, city.timeZoneId)
    }
    val isDaytime = cityClock.hour24 in 6..18

    CyberCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_city_card_${city.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            color = if (isDaytime) tokens.accentContainer else tokens.surfaceElevated,
                            shape = tokens.badgeShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDaytime) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDaytime) "Daytime" else "Nighttime",
                        tint = if (isDaytime) tokens.accent else tokens.mutedText,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = city.cityName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = deltaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${city.country} • ${cityClock.zoneTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = cityClock.hoursMinutes,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = tokens.primaryText,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = if (use24Hour) ":${cityClock.seconds}" else "${cityClock.period} :${cityClock.seconds}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_city_${city.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${city.cityName}",
                        tint = tokens.mutedText,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorldCityBottomSheet(
    nowMillis: Long,
    use24Hour: Boolean,
    existingCityIds: Set<String>,
    onDismiss: () -> Unit,
    onSelectCity: (WorldCity) -> Unit,
) {
    val tokens = LocalClkTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }

    val filteredCities = remember(query, existingCityIds) {
        val q = query.trim().lowercase()
        WorldCityCatalog.allCities.filter { city ->
            city.id !in existingCityIds && (
                q.isEmpty() ||
                    city.cityName.lowercase().contains(q) ||
                    city.country.lowercase().contains(q) ||
                    city.timeZoneId.lowercase().contains(q)
                )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.voidBg,
        contentColor = tokens.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            CyberSectionHeader(title = "SYNCHRONIZE WORLD NODE")
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_city_input"),
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search city, country, or timezone...",
                        color = tokens.mutedText,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = tokens.accent,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.border,
                    focusedTextColor = tokens.primaryText,
                    unfocusedTextColor = tokens.primaryText,
                    cursorColor = tokens.accent,
                    focusedContainerColor = tokens.surface,
                    unfocusedContainerColor = tokens.surface,
                ),
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredCities, key = { it.id }) { city ->
                    val tz = remember(city.timeZoneId) { TimeZone.getTimeZone(city.timeZoneId) }
                    val preview = remember(nowMillis / 1000L, city.timeZoneId, use24Hour) {
                        TimeFormatUtils.formatZoneClock(nowMillis, tz, use24Hour)
                    }
                    CyberCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCity(city) }
                            .testTag("pick_city_${city.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            ) {
                                Text(
                                    text = city.cityName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${city.country} • ${preview.zoneTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${preview.hoursMinutes} ${if (use24Hour) "" else preview.period}".trim(),
                                fontFamily = OrbitronFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = tokens.accent,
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
