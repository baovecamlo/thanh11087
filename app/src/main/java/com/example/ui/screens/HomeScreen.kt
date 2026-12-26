package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.AppIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveOverlay
import com.example.model.AppItem
import com.example.model.AppearanceMode
import com.example.model.ClockStyle
import com.example.model.DeviceTelemetry
import com.example.model.IconRingStyle
import com.example.model.LauncherUiState
import com.example.model.RemoteKeyHelper
import com.example.ui.components.CircularAppTile
import com.example.ui.components.CircularGaugeRing
import com.example.ui.components.CircularUtilityTile
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidGlassBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import java.util.Locale

@Composable
fun HomeScreen(
    state: LauncherUiState,
    onLaunchApp: (AppItem) -> Unit,
    onEditAppIcon: (AppItem) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onVoiceSearch: () -> Unit,
    onCleanMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(
                horizontal = 36.dp,
                vertical = 18.dp,
            ),
    ) {
        val isTvLandscape = maxWidth >= 600.dp || maxWidth > maxHeight
        val isLargeTv = maxWidth >= 900.dp
        val baseIcon = when {
            isLargeTv -> 68.dp
            isTvLandscape -> 60.dp
            else -> 58.dp
        }
        val iconDiameter = (baseIcon.value * state.settings.iconSizeScale).dp.coerceIn(48.dp, 92.dp)

        if (state.settings.appearanceMode == AppearanceMode.CLASSIC) {
            ClassicHomeContent(
                state = state,
                iconDiameter = iconDiameter,
                isWide = isTvLandscape,
                onLaunchApp = onLaunchApp,
                onEditAppIcon = onEditAppIcon,
                onOpenOverlay = onOpenOverlay,
                onVoiceSearch = onVoiceSearch,
                onCleanMemory = onCleanMemory,
            )
        } else {
            NightScenesHomeContent(
                state = state,
                iconDiameter = iconDiameter,
                isWide = isTvLandscape,
                isLargeTv = isLargeTv,
                onLaunchApp = onLaunchApp,
                onEditAppIcon = onEditAppIcon,
                onOpenOverlay = onOpenOverlay,
                onVoiceSearch = onVoiceSearch,
                onCleanMemory = onCleanMemory,
            )
        }
    }
}

@Composable
private fun NightScenesHomeContent(
    state: LauncherUiState,
    iconDiameter: Dp,
    isWide: Boolean,
    isLargeTv: Boolean,
    onLaunchApp: (AppItem) -> Unit,
    onEditAppIcon: (AppItem) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onVoiceSearch: () -> Unit,
    onCleanMemory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isWide) Modifier else Modifier.verticalScroll(rememberScrollState())),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top status & quick action bar
        TopStatusRow(
            state = state,
            showSmallClock = state.settings.clockStyle == ClockStyle.SMALL,
            onOpenOverlay = onOpenOverlay,
            onVoiceSearch = onVoiceSearch,
            onCleanMemory = onCleanMemory,
        )

        // Center Android TV 16:9 Hero: Clock & Remote Mic on left, 2x2 Dashboard Widgets on right
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start,
                ) {
                    if (state.settings.clockStyle == ClockStyle.LARGE) {
                        Text(
                            text = state.currentTimeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = if (isLargeTv) 98.sp else 78.sp,
                                lineHeight = if (isLargeTv) 100.sp else 80.sp,
                                letterSpacing = (-3.0).sp,
                            ),
                            color = PureWhite.copy(alpha = 0.94f),
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = "${stringResource(state.greetingRes)}  •  ${state.currentDateText}",
                        style = if (isLargeTv) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = SoftWhite.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.currentLunarDateText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.currentLunarDateText,
                            style = if (isLargeTv) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            color = AmberGlow.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (state.settings.remoteMicEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        RemoteMicHintPill(
                            keyLabel = RemoteKeyHelper.shortName(state.settings.remoteMicKeyCode),
                            actionLabel = state.settings.remoteMicAction.label,
                            onClick = onVoiceSearch,
                        )
                    }
                }

                if (state.settings.showDashboardWidgets) {
                    DashboardTvGrid(
                        telemetry = state.telemetry,
                        currentDateText = state.currentDateText,
                        quickNotes = state.settings.quickNotes,
                        onCleanMemory = onCleanMemory,
                        onOpenControlCenter = { onOpenOverlay(ActiveOverlay.Settings) },
                        onOpenNotes = { onOpenOverlay(ActiveOverlay.NotesEditor) },
                        modifier = Modifier.weight(1.0f),
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (state.settings.clockStyle == ClockStyle.LARGE) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = state.currentTimeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 64.sp,
                                lineHeight = 68.sp,
                                letterSpacing = (-2.0).sp,
                            ),
                            color = PureWhite.copy(alpha = 0.92f),
                        )
                        Text(
                            text = "${stringResource(state.greetingRes)}  •  ${state.currentDateText}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftWhite.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.currentLunarDateText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.currentLunarDateText,
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGlow.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (state.settings.showDashboardWidgets) {
                    Spacer(modifier = Modifier.height(20.dp))
                    DashboardWidgetsRow(
                        telemetry = state.telemetry,
                        currentDateText = state.currentDateText,
                        quickNotes = state.settings.quickNotes,
                        onCleanMemory = onCleanMemory,
                        onOpenControlCenter = { onOpenOverlay(ActiveOverlay.Settings) },
                        onOpenNotes = { onOpenOverlay(ActiveOverlay.NotesEditor) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Bottom Floating Liquid Glass Circular Dock
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Nhấn giữ OK trên biểu tượng để đổi màu, ảnh hoặc sắp xếp Dock",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.62f),
                modifier = Modifier.padding(bottom = 8.dp),
            )
            CircularLiquidGlassDock(
                apps = state.dockApps,
                isLoading = state.isLoading,
                iconDiameter = iconDiameter,
                rows = state.settings.dockRows,
                ringStyle = state.settings.ringStyle,
                showLabels = state.settings.showAppLabels,
                onLaunchApp = onLaunchApp,
                onEditAppIcon = onEditAppIcon,
                onOpenAllApps = { onOpenOverlay(ActiveOverlay.AllApps) },
                isWide = isWide,
            )
        }
    }
}

@Composable
private fun RemoteMicHintPill(
    keyLabel: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    LiquidGlassSurface(
        shape = CircleShape,
        borderColor = if (focused) PureWhite else GlacierCyan.copy(alpha = 0.55f),
        borderWidth = if (focused) 2.dp else 1.dp,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .clickable(onClick = onClick)
            .testTag("home_remote_mic_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Icon(
                imageVector = AppIcons.Mic,
                contentDescription = stringResource(R.string.action_voice_search),
                tint = GlacierCyan,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Phím $keyLabel • $actionLabel",
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ClassicHomeContent(
    state: LauncherUiState,
    iconDiameter: Dp,
    isWide: Boolean,
    onLaunchApp: (AppItem) -> Unit,
    onEditAppIcon: (AppItem) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onVoiceSearch: () -> Unit,
    onCleanMemory: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopStatusRow(
            state = state,
            showSmallClock = true,
            onOpenOverlay = onOpenOverlay,
            onVoiceSearch = onVoiceSearch,
            onCleanMemory = onCleanMemory,
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (state.isLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GlacierCyan)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = iconDiameter + 28.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(state.visibleApps, key = { it.packageName }) { app ->
                    CircularAppTile(
                        app = app,
                        iconDiameter = iconDiameter,
                        ringStyle = state.settings.ringStyle,
                        showLabel = state.settings.showAppLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onEditAppIcon(app) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        CircularLiquidGlassDock(
            apps = state.dockApps.take(if (isWide) 10 else 5),
            isLoading = state.isLoading,
            iconDiameter = (iconDiameter.value * 0.92f).dp.coerceAtLeast(48.dp),
            rows = 1,
            ringStyle = state.settings.ringStyle,
            showLabels = false,
            onLaunchApp = onLaunchApp,
            onEditAppIcon = onEditAppIcon,
            onOpenAllApps = { onOpenOverlay(ActiveOverlay.AllApps) },
            isWide = isWide,
        )
    }
}

@Composable
private fun TopStatusRow(
    state: LauncherUiState,
    showSmallClock: Boolean,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onVoiceSearch: () -> Unit,
    onCleanMemory: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (showSmallClock) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.currentTimeText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                )
                Text(
                    text = state.currentDateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftWhite.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.currentLunarDateText.isNotBlank()) {
                    Text(
                        text = state.currentLunarDateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Right frosted glass action pill bar
        LiquidGlassSurface(
            shape = CircleShape,
            borderWidth = 1.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                GlassCircleButton(
                    icon = AppIcons.Mic,
                    contentDescription = stringResource(R.string.action_voice_search),
                    tint = GlacierCyan,
                    highlighted = state.settings.remoteMicEnabled,
                    onClick = onVoiceSearch,
                    modifier = Modifier.testTag("home_voice_search_button"),
                )
                if (state.settings.showSearchButton) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        onClick = { onOpenOverlay(ActiveOverlay.Search) },
                        modifier = Modifier.testTag("home_search_button"),
                    )
                }
                GlassCircleButton(
                    icon = AppIcons.CleaningServices,
                    contentDescription = stringResource(R.string.action_clean_ram),
                    tint = EmeraldSoft,
                    onClick = onCleanMemory,
                    modifier = Modifier.testTag("home_clean_ram_button"),
                )
                GlassCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    onClick = { onOpenOverlay(ActiveOverlay.Settings) },
                    modifier = Modifier.testTag("home_settings_button"),
                )
            }
        }
    }
}

@Composable
private fun DashboardTvGrid(
    telemetry: DeviceTelemetry,
    currentDateText: String,
    quickNotes: String,
    onCleanMemory: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val storageText = remember(telemetry.storageFreeGb, telemetry.storageTotalGb) {
        String.format(
            Locale.getDefault(),
            "Trống %.1f / %.0f GB",
            telemetry.storageFreeGb,
            telemetry.storageTotalGb,
        )
    }
    val batteryPart = if (telemetry.batteryPercent >= 0) " • ${telemetry.batteryPercent}%" else ""

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DashboardWidgetCard(
                onClick = onCleanMemory,
                modifier = Modifier.weight(1f).testTag("widget_ram_card"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        CircularGaugeRing(
                            percent = telemetry.ramPercent,
                            strokeWidth = 5.dp,
                            activeColor = if (telemetry.ramPercent > 80) AmberGlow else GlacierCyan,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            text = "${telemetry.ramPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.widget_ram_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            maxLines = 1,
                        )
                        Text(
                            text = "${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }
            }
            DashboardWidgetCard(
                onClick = onOpenControlCenter,
                modifier = Modifier.weight(1f),
            ) {
                WidgetIconHeader(
                    icon = if (telemetry.isNetworkConnected) AppIcons.Wifi else AppIcons.WifiOff,
                    tint = if (telemetry.isNetworkConnected) EmeraldSoft else AmberGlow,
                    title = stringResource(R.string.widget_network_title),
                    subtitle = telemetry.networkLabel,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DashboardWidgetCard(
                onClick = onOpenControlCenter,
                modifier = Modifier.weight(1f),
            ) {
                WidgetIconHeader(
                    icon = if (telemetry.isCharging) AppIcons.BatteryChargingFull else AppIcons.Memory,
                    tint = GlacierCyan,
                    title = stringResource(R.string.widget_device_title) + batteryPart,
                    subtitle = storageText,
                )
            }
            DashboardWidgetCard(
                onClick = onOpenNotes,
                modifier = Modifier.weight(1f).testTag("widget_notes_card"),
            ) {
                WidgetIconHeader(
                    icon = AppIcons.EditNote,
                    tint = AmberGlow,
                    title = stringResource(R.string.widget_notes_title),
                    subtitle = quickNotes.ifBlank { currentDateText },
                )
            }
        }
    }
}

@Composable
private fun DashboardWidgetsRow(
    telemetry: DeviceTelemetry,
    currentDateText: String,
    quickNotes: String,
    onCleanMemory: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // 1. Live RAM Gauge Widget
        item {
            DashboardWidgetCard(
                onClick = onCleanMemory,
                modifier = Modifier.testTag("widget_ram_card"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                        CircularGaugeRing(
                            percent = telemetry.ramPercent,
                            strokeWidth = 5.dp,
                            activeColor = if (telemetry.ramPercent > 80) AmberGlow else GlacierCyan,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            text = "${telemetry.ramPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.widget_ram_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                        )
                        Text(
                            text = "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftWhite.copy(alpha = 0.78f),
                        )
                        Text(
                            text = "Chạm để dọn RAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSoft,
                        )
                    }
                }
            }
        }

        // 2. Network Widget
        item {
            DashboardWidgetCard(onClick = onOpenControlCenter) {
                WidgetIconHeader(
                    icon = if (telemetry.isNetworkConnected) AppIcons.Wifi else AppIcons.WifiOff,
                    tint = if (telemetry.isNetworkConnected) EmeraldSoft else AmberGlow,
                    title = stringResource(R.string.widget_network_title),
                    subtitle = telemetry.networkLabel,
                )
            }
        }

        // 3. Device & Battery / Storage Widget
        item {
            val storageText = String.format(
                Locale.getDefault(),
                "Trống %.1f / %.0f GB",
                telemetry.storageFreeGb,
                telemetry.storageTotalGb,
            )
            val batteryPart = if (telemetry.batteryPercent >= 0) " • ${telemetry.batteryPercent}%" else ""
            DashboardWidgetCard(onClick = onOpenControlCenter) {
                WidgetIconHeader(
                    icon = if (telemetry.isCharging) AppIcons.BatteryChargingFull else AppIcons.Memory,
                    tint = GlacierCyan,
                    title = stringResource(R.string.widget_device_title) + batteryPart,
                    subtitle = storageText,
                )
            }
        }

        // 4. Quick Notes Widget
        item {
            DashboardWidgetCard(
                onClick = onOpenNotes,
                modifier = Modifier.testTag("widget_notes_card"),
            ) {
                WidgetIconHeader(
                    icon = AppIcons.EditNote,
                    tint = AmberGlow,
                    title = stringResource(R.string.widget_notes_title),
                    subtitle = quickNotes.ifBlank { stringResource(R.string.notes_hint) },
                )
            }
        }

        // 5. Today Calendar Widget
        item {
            DashboardWidgetCard(onClick = onOpenControlCenter) {
                WidgetIconHeader(
                    icon = AppIcons.CalendarMonth,
                    tint = PureWhite,
                    title = stringResource(R.string.widget_calendar_title),
                    subtitle = currentDateText,
                )
            }
        }
    }
}

@Composable
private fun DashboardWidgetCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        borderColor = if (focused) PureWhite else LiquidGlassBorder,
        borderWidth = if (focused) 2.dp else 1.dp,
        modifier = modifier
            .widthIn(min = 176.dp, max = 230.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            content()
        }
    }
}

@Composable
private fun WidgetIconHeader(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.20f))
                .border(1.dp, tint.copy(alpha = 0.45f), CircleShape),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SoftWhite.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CircularLiquidGlassDock(
    apps: List<AppItem>,
    isLoading: Boolean,
    iconDiameter: Dp,
    rows: Int,
    ringStyle: IconRingStyle,
    showLabels: Boolean,
    onLaunchApp: (AppItem) -> Unit,
    onEditAppIcon: (AppItem) -> Unit,
    onOpenAllApps: () -> Unit,
    isWide: Boolean,
) {
    val firstItemFocus = remember { FocusRequester() }
    LaunchedEffect(isLoading, apps.size) {
        if (!isLoading) {
            kotlinx.coroutines.delay(120L)
            runCatching { firstItemFocus.requestFocus() }
        }
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(if (rows == 1) 46.dp else 34.dp),
        borderWidth = 1.2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1120.dp)
            .testTag("liquid_glass_dock"),
    ) {
        if (isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(iconDiameter + 36.dp),
            ) {
                CircularProgressIndicator(color = GlacierCyan, modifier = Modifier.size(28.dp))
            }
        } else if (rows <= 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(apps.size, key = { apps[it].packageName }) { index ->
                    val app = apps[index]
                    CircularAppTile(
                        app = app,
                        iconDiameter = iconDiameter,
                        ringStyle = ringStyle,
                        showLabel = showLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onEditAppIcon(app) },
                        modifier = if (index == 0) Modifier.focusRequester(firstItemFocus) else Modifier,
                    )
                }
                item(key = "utility_all_apps") {
                    CircularUtilityTile(
                        label = stringResource(R.string.action_all_apps),
                        iconDiameter = iconDiameter,
                        ringStyle = ringStyle,
                        showLabel = showLabels,
                        onClick = onOpenAllApps,
                        modifier = if (apps.isEmpty()) Modifier.focusRequester(firstItemFocus) else Modifier,
                    )
                }
            }
        } else {
            val perRow = if (isWide) 8 else 4
            val maxItems = rows * perRow
            val chunked = remember(apps, perRow, maxItems) {
                val displayed = apps.take((maxItems - 1).coerceAtLeast(1))
                val combined = displayed.map<AppItem, AppItem?> { it } + null
                combined.chunked(perRow)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                chunked.forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowItems.forEach { app ->
                            if (app != null) {
                                CircularAppTile(
                                    app = app,
                                    iconDiameter = (iconDiameter.value * 0.90f).dp.coerceAtLeast(48.dp),
                                    ringStyle = ringStyle,
                                    showLabel = showLabels,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onEditAppIcon(app) },
                                )
                            } else {
                                CircularUtilityTile(
                                    label = stringResource(R.string.action_all_apps),
                                    iconDiameter = (iconDiameter.value * 0.90f).dp.coerceAtLeast(48.dp),
                                    ringStyle = ringStyle,
                                    showLabel = showLabels,
                                    onClick = onOpenAllApps,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
