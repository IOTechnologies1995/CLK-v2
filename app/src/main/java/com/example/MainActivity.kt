package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmScheduler
import com.example.model.ClkTab
import com.example.ui.components.CyberGridBackground
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.CyberAlertOverlay
import com.example.ui.screens.LandscapeDeskClockScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.ClkTheme
import com.example.ui.theme.LocalClkTokens
import com.example.viewmodel.ClkViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ClkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleAlarmIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ClkTheme(appTheme = uiState.appTheme) {
                LaunchedEffect(uiState.activeAlert) {
                    if (uiState.activeAlert is com.example.model.ActiveAlert.AlarmAlert) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            setShowWhenLocked(true)
                            setTurnScreenOn(true)
                        } else {
                            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
                        }
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            setShowWhenLocked(false)
                            setTurnScreenOn(false)
                        } else {
                            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
                        }
                    }
                }
                ClkAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlarmIntent(intent)
    }

    private fun handleAlarmIntent(intent: Intent?) {
        val alarmId = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)
        if (!alarmId.isNullOrBlank()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            } else {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
            }
            viewModel.onExternalAlarmTriggered(alarmId)
            intent.removeExtra(AlarmScheduler.EXTRA_ALARM_ID)
        }
    }
}

@Composable
private fun ClkAppRoot(viewModel: ClkViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalClkTokens.current
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background),
    ) {
        if (isLandscape || uiState.forceDeskMode) {
            LandscapeDeskClockScreen(
                nowMillis = uiState.nowMillis,
                use24Hour = uiState.use24Hour,
                appTheme = uiState.appTheme,
                alarms = uiState.alarms,
                config = uiState.landscapeConfig,
                canExitManually = !isLandscape && uiState.forceDeskMode,
                onSelectTheme = viewModel::setAppTheme,
                onUpdateConfig = viewModel::updateLandscapeConfig,
                onToggle24Hour = viewModel::toggle24HourFormat,
                onExitManualDeskMode = { viewModel.setForceDeskMode(false) },
            )
        } else {
            if (uiState.selectedTab != ClkTab.CLOCK) {
                BackHandler {
                    viewModel.selectTab(ClkTab.CLOCK)
                }
            }

            CyberGridBackground(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        ClkBottomNavigationBar(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = viewModel::selectTab,
                        )
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 620.dp),
                        ) {
                            Crossfade(
                                targetState = uiState.selectedTab,
                                animationSpec = tween(durationMillis = 220),
                                label = "tab_crossfade",
                            ) { tab ->
                                when (tab) {
                                    ClkTab.CLOCK -> ClockScreen(
                                        nowMillis = uiState.nowMillis,
                                        use24Hour = uiState.use24Hour,
                                        appTheme = uiState.appTheme,
                                        worldCities = uiState.worldCities,
                                        onToggle24Hour = viewModel::toggle24HourFormat,
                                        onSelectTheme = viewModel::setAppTheme,
                                        onAddWorldCity = viewModel::addWorldCity,
                                        onRemoveWorldCity = viewModel::removeWorldCity,
                                        onEnterDeskMode = { viewModel.setForceDeskMode(true) },
                                    )

                                    ClkTab.ALARMS -> AlarmsScreen(
                                        nowMillis = uiState.nowMillis,
                                        use24Hour = uiState.use24Hour,
                                        alarms = uiState.alarms,
                                        previewingSound = uiState.previewingSound,
                                        onToggleAlarm = viewModel::toggleAlarm,
                                        onUpsertAlarm = viewModel::upsertAlarm,
                                        onDeleteAlarm = viewModel::deleteAlarm,
                                        onTestAlarm = viewModel::testAlarmAlert,
                                        onPreviewSound = viewModel::previewSound,
                                        onStopPreview = viewModel::stopSoundPreview,
                                    )

                                    ClkTab.TIMER -> TimerScreen(
                                        timer = uiState.timer,
                                        presets = uiState.timerPresets,
                                        previewingSound = uiState.previewingSound,
                                        onSetDuration = viewModel::setTimerDuration,
                                        onStartOrResume = viewModel::startOrResumeTimer,
                                        onPause = viewModel::pauseTimer,
                                        onReset = viewModel::resetTimer,
                                        onAddOneMinute = viewModel::addOneMinuteToTimer,
                                        onSelectSound = viewModel::setTimerSound,
                                        onSelectEffect = viewModel::setTimerEffect,
                                        onPreviewSound = viewModel::previewSound,
                                        onTestAlert = viewModel::testTimerAlert,
                                        onSaveCustomPreset = viewModel::addCustomTimerPreset,
                                        onDeletePreset = viewModel::deleteTimerPreset,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val activeAlert = uiState.activeAlert
        if (activeAlert != null) {
            CyberAlertOverlay(
                alert = activeAlert,
                onDismiss = viewModel::dismissActiveAlert,
                onSnooze = viewModel::snoozeActiveAlarm,
                onRestartTimer = viewModel::restartTimerFromAlert,
                onAddOneMinute = viewModel::addOneMinuteFromTimerAlert,
            )
        }
    }
}

@Composable
private fun ClkBottomNavigationBar(
    selectedTab: ClkTab,
    onSelectTab: (ClkTab) -> Unit,
) {
    val tokens = LocalClkTokens.current
    NavigationBar(
        containerColor = tokens.voidBg.copy(alpha = 0.96f),
        contentColor = tokens.accent,
        tonalElevation = 0.dp,
    ) {
        ClkTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                ClkTab.CLOCK -> if (selected) Icons.Rounded.Schedule else Icons.Outlined.Schedule
                ClkTab.ALARMS -> if (selected) Icons.Rounded.Alarm else Icons.Outlined.Alarm
                ClkTab.TIMER -> if (selected) Icons.Rounded.Timer else Icons.Outlined.Timer
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = tokens.accent,
                    selectedTextColor = tokens.accent,
                    indicatorColor = tokens.accentContainer,
                    unselectedIconColor = tokens.mutedText,
                    unselectedTextColor = tokens.mutedText,
                ),
            )
        }
    }
}
