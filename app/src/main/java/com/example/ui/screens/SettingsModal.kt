package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import com.example.ui.components.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppearanceMode
import com.example.model.ClockStyle
import com.example.model.IconRingStyle
import com.example.model.LauncherScene
import com.example.model.LauncherUiState
import com.example.model.RemoteKeyHelper
import com.example.model.RemoteMicAction
import com.example.ui.components.CircularIconVisual
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidGlassBorder
import com.example.ui.theme.LiquidGlassBorderSubtle
import com.example.ui.theme.MidnightSky
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.util.RemoteAccessHelper
import kotlin.math.roundToInt

private enum class SettingsTab(
    val label: String,
    val icon: ImageVector,
) {
    QUICK("Nhanh", AppIcons.Tune),
    REMOTE("Remote & Mic", AppIcons.Mic),
    DISPLAY("Giao diện", AppIcons.Palette),
    APPS("Ứng dụng", AppIcons.Apps),
}

@Composable
fun SettingsModal(
    state: LauncherUiState,
    onSelectMode: (AppearanceMode) -> Unit,
    onSelectScene: (LauncherScene) -> Unit,
    onPickWallpaper: () -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onChangeIconScale: (Float) -> Unit,
    onChangeDockRows: (Int) -> Unit,
    onSelectRingStyle: (IconRingStyle) -> Unit,
    onToggleWidgets: (Boolean) -> Unit,
    onToggleLabels: (Boolean) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onToggleRemoteMic: (Boolean) -> Unit,
    onSelectRemoteMicKey: (Int) -> Unit,
    onSelectRemoteMicAction: (RemoteMicAction) -> Unit,
    onStartCaptureMicKey: () -> Unit,
    onCancelCaptureMicKey: () -> Unit,
    onTestRemoteMic: () -> Unit,
    onToggleFixHomeKey: (Boolean) -> Unit,
    onShowNotice: (String) -> Unit,
    onCleanMemory: () -> Unit,
    onOpenSystemSetting: (String) -> Unit,
    onOpenScreensaver: () -> Unit,
    onToggleAppInDock: (String, Boolean) -> Unit,
    onUnhideApp: (String) -> Unit,
    onResetAll: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(
        onBack = {
            if (state.isCapturingMicKey) onCancelCaptureMicKey() else onClose()
        },
    )
    var selectedTab by remember { mutableStateOf(SettingsTab.QUICK) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable {
                if (state.isCapturingMicKey) onCancelCaptureMicKey() else onClose()
            }
            .padding(horizontal = 28.dp, vertical = 20.dp),
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            containerColor = Color(0xE20A1324),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
                .fillMaxHeight(0.84f)
                .clickable(enabled = false) {}
                .testTag("settings_modal"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
            ) {
                // Minimal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.action_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                    )
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onClose,
                        size = 44.dp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = LiquidGlassBorderSubtle)
                Spacer(modifier = Modifier.height(14.dp))

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp

                    val tabContent: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            when (selectedTab) {
                                SettingsTab.QUICK -> QuickPanelTab(
                                    state = state,
                                    onCleanMemory = onCleanMemory,
                                    onOpenSystemSetting = onOpenSystemSetting,
                                    onOpenScreensaver = onOpenScreensaver,
                                    onTestRemoteMic = onTestRemoteMic,
                                )

                                SettingsTab.REMOTE -> RemoteMicSettingsSection(
                                    state = state,
                                    onToggleRemoteMic = onToggleRemoteMic,
                                    onSelectRemoteMicKey = onSelectRemoteMicKey,
                                    onSelectRemoteMicAction = onSelectRemoteMicAction,
                                    onStartCaptureMicKey = onStartCaptureMicKey,
                                    onCancelCaptureMicKey = onCancelCaptureMicKey,
                                    onTestRemoteMic = onTestRemoteMic,
                                    onToggleFixHomeKey = onToggleFixHomeKey,
                                    onShowNotice = onShowNotice,
                                    onOpenSystemSetting = onOpenSystemSetting,
                                )

                                SettingsTab.DISPLAY -> DisplaySettingsTab(
                                    state = state,
                                    onSelectMode = onSelectMode,
                                    onSelectScene = onSelectScene,
                                    onPickWallpaper = onPickWallpaper,
                                    onSelectClockStyle = onSelectClockStyle,
                                    onChangeIconScale = onChangeIconScale,
                                    onChangeDockRows = onChangeDockRows,
                                    onSelectRingStyle = onSelectRingStyle,
                                    onToggleWidgets = onToggleWidgets,
                                    onToggleLabels = onToggleLabels,
                                    onToggleSearch = onToggleSearch,
                                )

                                SettingsTab.APPS -> AppsAndAboutTab(
                                    state = state,
                                    onToggleAppInDock = onToggleAppInDock,
                                    onUnhideApp = onUnhideApp,
                                    onResetAll = onResetAll,
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            // Clean Left Navigation Rail
                            Column(
                                modifier = Modifier
                                    .width(196.dp)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SettingsTab.entries.forEach { tab ->
                                    SettingsNavItem(
                                        tab = tab,
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                    )
                                }
                            }
                            // Right Content Pane
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                tabContent()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SettingsTab.entries) { tab ->
                                    PillChoiceChip(
                                        text = tab.label,
                                        icon = tab.icon,
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                tabContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavItem(
    tab: SettingsTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        selected -> GlacierCyan.copy(alpha = 0.22f)
        focused -> Color.White.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val border = when {
        focused -> PureWhite
        selected -> GlacierCyan.copy(alpha = 0.65f)
        else -> Color.Transparent
    }
    val contentColor = if (selected || focused) PureWhite else SoftWhite.copy(alpha = 0.80f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = if (selected) GlacierCyan else contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickPanelTab(
    state: LauncherUiState,
    onCleanMemory: () -> Unit,
    onOpenSystemSetting: (String) -> Unit,
    onOpenScreensaver: () -> Unit,
    onTestRemoteMic: () -> Unit,
) {
    val telemetry = state.telemetry
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuickTile(
            icon = AppIcons.Wifi,
            title = "Wi-Fi",
            subtitle = telemetry.networkLabel,
            accent = if (telemetry.isNetworkConnected) EmeraldSoft else AmberGlow,
            onClick = { onOpenSystemSetting(Settings.ACTION_WIFI_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
        QuickTile(
            icon = AppIcons.Bluetooth,
            title = "Bluetooth",
            subtitle = "Thiết bị ghép nối",
            accent = GlacierCyan,
            onClick = { onOpenSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuickTile(
            icon = AppIcons.Brightness6,
            title = "Hiển thị",
            subtitle = "Độ sáng & màn hình",
            accent = AmberGlow,
            onClick = { onOpenSystemSetting(Settings.ACTION_DISPLAY_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
        QuickTile(
            icon = AppIcons.VolumeUp,
            title = "Âm thanh",
            subtitle = "Âm lượng & đầu ra",
            accent = PureWhite,
            onClick = { onOpenSystemSetting(Settings.ACTION_SOUND_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuickTile(
            icon = AppIcons.CleaningServices,
            title = "Dọn RAM",
            subtitle = "Đang dùng ${telemetry.ramPercent}%",
            accent = EmeraldSoft,
            onClick = onCleanMemory,
            modifier = Modifier.weight(1f),
        )
        QuickTile(
            icon = AppIcons.Bedtime,
            title = "Màn hình chờ",
            subtitle = "Đồng hồ & âm lịch",
            accent = GlacierCyan,
            onClick = onOpenScreensaver,
            modifier = Modifier.weight(1f),
        )
    }
    QuickTile(
        icon = AppIcons.Mic,
        title = state.settings.remoteMicAction.label,
        subtitle = "Phím ${RemoteKeyHelper.shortName(state.settings.remoteMicKeyCode)}",
        accent = GlacierCyan,
        onClick = onTestRemoteMic,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .heightIn(min = 78.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .clip(RoundedCornerShape(22.dp))
            .background(if (focused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) PureWhite else LiquidGlassBorder,
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SoftWhite.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RemoteMicSettingsSection(
    state: LauncherUiState,
    onToggleRemoteMic: (Boolean) -> Unit,
    onSelectRemoteMicKey: (Int) -> Unit,
    onSelectRemoteMicAction: (RemoteMicAction) -> Unit,
    onStartCaptureMicKey: () -> Unit,
    onCancelCaptureMicKey: () -> Unit,
    onTestRemoteMic: () -> Unit,
    onToggleFixHomeKey: (Boolean) -> Unit,
    onShowNotice: (String) -> Unit,
    onOpenSystemSetting: (String) -> Unit,
) {
    val context = LocalContext.current
    var statusTick by remember { mutableIntStateOf(0) }
    var showAdbCmd by remember { mutableStateOf(false) }

    val accessibilityEnabled = remember(context, statusTick) {
        RemoteAccessHelper.isAccessibilityEnabled(context)
    }
    val adbGranted = remember(context, statusTick) {
        RemoteAccessHelper.hasWriteSecureSettings(context)
    }
    val isDefaultHome = remember(context, statusTick) {
        RemoteAccessHelper.isDefaultHomeLauncher(context)
    }
    LaunchedEffect(Unit) { statusTick++ }

    val settings = state.settings
    val isCapturing = state.isCapturingMicKey
    val adbCmd = remember(context) { RemoteAccessHelper.combinedAdbSetupCommand(context) }

    // 1. Minimal Mic Key Card
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isCapturing) GlacierCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
            )
            .border(
                width = if (isCapturing) 2.dp else 1.dp,
                color = if (isCapturing) GlacierCyan else LiquidGlassBorderSubtle,
                shape = RoundedCornerShape(20.dp),
            )
            .padding(14.dp),
    ) {
        SettingsToggleRow(
            title = "Gán phím Mic từ remote",
            checked = settings.remoteMicEnabled,
            onCheckedChange = onToggleRemoteMic,
        )
        Text(
            text = if (isCapturing) {
                "Hãy bấm phím Mic trên remote… (Back để hủy)"
            } else {
                "Đang gán: ${RemoteKeyHelper.displayName(settings.remoteMicKeyCode)}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isCapturing) GlacierCyan else SoftWhite.copy(alpha = 0.85f),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = if (isCapturing) onCancelCaptureMicKey else onStartCaptureMicKey,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCapturing) CoralSoft else GlacierCyan,
                    contentColor = MidnightSky,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_capture_mic_key_button"),
            ) {
                Icon(
                    imageVector = if (isCapturing) Icons.Rounded.Close else AppIcons.Keyboard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isCapturing) "Hủy chờ" else "Gán phím", maxLines = 1)
            }
            OutlinedButton(
                onClick = onTestRemoteMic,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_test_mic_button"),
            ) {
                Icon(AppIcons.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Thử ngay", maxLines = 1)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RemoteMicAction.entries) { action ->
                PillChoiceChip(
                    text = action.label,
                    selected = settings.remoteMicAction == action,
                    onClick = { onSelectRemoteMicAction(action) },
                )
            }
        }
        if (settings.remoteMicAction == RemoteMicAction.SMART_ALL) {
            Text(
                text = "Ví dụ: \"Mở YouTube\", \"Mở Netflix\", \"Tìm mèo trên YouTube\", \"Dọn RAM\", \"Mở Wi-Fi\"",
                style = MaterialTheme.typography.labelSmall,
                color = GlacierCyan.copy(alpha = 0.90f),
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RemoteKeyHelper.presets) { preset ->
                PillChoiceChip(
                    text = preset.label,
                    selected = settings.remoteMicKeyCode == preset.keyCode,
                    onClick = { onSelectRemoteMicKey(preset.keyCode) },
                )
            }
        }
    }

    // 2. Compact Accessibility & ADB Card
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, LiquidGlassBorderSubtle, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusBadge(
                label = if (accessibilityEnabled) "Hỗ trợ: Bật" else "Hỗ trợ: Tắt",
                active = accessibilityEnabled,
                modifier = Modifier.weight(1f),
            )
            StatusBadge(
                label = if (adbGranted) "ADB: Có" else "ADB: Chưa",
                active = adbGranted,
                modifier = Modifier.weight(1f),
            )
            StatusBadge(
                label = if (isDefaultHome) "Home: tvOS" else "Home: Chưa",
                active = isDefaultHome,
                modifier = Modifier.weight(1f),
            )
        }

        SettingsToggleRow(
            title = "Giữ phím Home về tvOS Launcher",
            checked = settings.fixHomeKeyEnabled,
            onCheckedChange = onToggleFixHomeKey,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val ok = RemoteAccessHelper.tryEnableAccessibilityViaAdb(context)
                    statusTick++
                    onShowNotice(
                        if (ok) "Đã bật Hỗ trợ tiếp cận qua ADB"
                        else "Chưa có quyền ADB — hãy chạy lệnh bên dưới",
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (adbGranted) EmeraldSoft else GlacierCyan,
                    contentColor = MidnightSky,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_auto_enable_accessibility_button"),
            ) {
                Icon(AppIcons.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bật qua ADB", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { onOpenSystemSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_accessibility_button"),
            ) {
                Icon(AppIcons.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Hỗ trợ", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onOpenSystemSetting(Settings.ACTION_HOME_SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_set_default_home_button"),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Đặt Home", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenSystemSetting(Settings.ACTION_VOICE_INPUT_SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_voice_input_button"),
            ) {
                Icon(AppIcons.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Giọng nói", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { showAdbCmd = !showAdbCmd },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (showAdbCmd) "Ẩn lệnh ADB" else "Xem lệnh ADB")
            }
            TextButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("tvOS Launcher ADB", adbCmd))
                        onShowNotice("Đã sao chép lệnh ADB")
                    } else {
                        onShowNotice("Không thể truy cập bộ nhớ tạm")
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_copy_adb_button"),
            ) {
                Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sao chép")
            }
        }

        AnimatedVisibility(visible = showAdbCmd) {
            Text(
                text = adbCmd,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = SoftWhite.copy(alpha = 0.80f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(10.dp),
            )
        }
    }
}

@Composable
private fun DisplaySettingsTab(
    state: LauncherUiState,
    onSelectMode: (AppearanceMode) -> Unit,
    onSelectScene: (LauncherScene) -> Unit,
    onPickWallpaper: () -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onChangeIconScale: (Float) -> Unit,
    onChangeDockRows: (Int) -> Unit,
    onSelectRingStyle: (IconRingStyle) -> Unit,
    onToggleWidgets: (Boolean) -> Unit,
    onToggleLabels: (Boolean) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
) {
    val settings = state.settings
    val sampleApp = state.visibleApps.firstOrNull()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppearanceMode.entries.forEach { mode ->
            PillChoiceChip(
                text = stringResource(mode.labelRes),
                selected = settings.appearanceMode == mode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.weight(1f),
            )
        }
        ClockStyle.entries.forEach { style ->
            PillChoiceChip(
                text = if (style == ClockStyle.LARGE) "Số lớn" else "Số nhỏ",
                selected = settings.clockStyle == style,
                onClick = { onSelectClockStyle(style) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LauncherScene.entries.filter { it != LauncherScene.CUSTOM }) { scene ->
            PillChoiceChip(
                text = stringResource(scene.labelRes),
                selected = settings.scene == scene,
                onClick = { onSelectScene(scene) },
            )
        }
    }

    OutlinedButton(
        onClick = onPickWallpaper,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("settings_pick_wallpaper_button"),
    ) {
        Icon(AppIcons.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_pick_wallpaper))
    }

    HorizontalDivider(color = LiquidGlassBorderSubtle)

    if (sampleApp != null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            CircularIconVisual(
                app = sampleApp,
                customConfig = sampleApp.customIcon,
                diameter = (54f * settings.iconSizeScale).dp.coerceIn(48.dp, 74.dp),
                ringStyle = settings.ringStyle,
                isFocused = false,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Icon ${(settings.iconSizeScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                )
                Slider(
                    value = settings.iconSizeScale,
                    onValueChange = onChangeIconScale,
                    valueRange = 0.75f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = PureWhite,
                        activeTrackColor = GlacierCyan,
                        inactiveTrackColor = PureWhite.copy(alpha = 0.22f),
                    ),
                )
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconRingStyle.entries.forEach { style ->
            PillChoiceChip(
                text = stringResource(style.labelRes),
                selected = settings.ringStyle == style,
                onClick = { onSelectRingStyle(style) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..3).forEach { rows ->
            PillChoiceChip(
                text = "Dock $rows hàng",
                selected = settings.dockRows == rows,
                onClick = { onChangeDockRows(rows) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    SettingsToggleRow(
        title = "Hiện tên ứng dụng",
        checked = settings.showAppLabels,
        onCheckedChange = onToggleLabels,
    )
    SettingsToggleRow(
        title = "Hiện thẻ tiện ích (RAM, mạng, ghi chú)",
        checked = settings.showDashboardWidgets,
        onCheckedChange = onToggleWidgets,
    )
    SettingsToggleRow(
        title = "Hiện nút tìm kiếm góc trên",
        checked = settings.showSearchButton,
        onCheckedChange = onToggleSearch,
    )
}

@Composable
private fun AppsAndAboutTab(
    state: LauncherUiState,
    onToggleAppInDock: (String, Boolean) -> Unit,
    onUnhideApp: (String) -> Unit,
    onResetAll: () -> Unit,
) {
    Text(
        text = "Hiện / Ẩn icon trên thanh Dock",
        style = MaterialTheme.typography.titleMedium,
        color = GlacierCyan,
    )
    if (state.visibleApps.isEmpty()) {
        Text(
            text = stringResource(R.string.empty_apps_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = SoftWhite.copy(alpha = 0.72f),
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.visibleApps.forEach { app ->
                androidx.compose.runtime.key(app.packageName) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, LiquidGlassBorderSubtle, RoundedCornerShape(16.dp))
                        .clickable { onToggleAppInDock(app.packageName, !app.inDock) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        CircularIconVisual(
                            app = app,
                            customConfig = app.customIcon,
                            diameter = 36.dp,
                            ringStyle = state.settings.ringStyle,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = app.inDock,
                        onCheckedChange = { checked -> onToggleAppInDock(app.packageName, checked) },
                    )
                }
                }
            }
        }
    }

    HorizontalDivider(color = LiquidGlassBorderSubtle)

    Text(
        text = stringResource(R.string.settings_hidden),
        style = MaterialTheme.typography.titleMedium,
        color = GlacierCyan,
    )
    if (state.hiddenApps.isEmpty()) {
        Text(
            text = stringResource(R.string.empty_hidden_apps),
            style = MaterialTheme.typography.bodyMedium,
            color = SoftWhite.copy(alpha = 0.72f),
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.hiddenApps.forEach { app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, LiquidGlassBorderSubtle, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        CircularIconVisual(
                            app = app,
                            customConfig = app.customIcon,
                            diameter = 38.dp,
                            ringStyle = state.settings.ringStyle,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = { onUnhideApp(app.packageName) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(AppIcons.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_unhide))
                    }
                }
            }
        }
    }

    HorizontalDivider(color = LiquidGlassBorderSubtle)

    Text(
        text = stringResource(R.string.settings_about),
        style = MaterialTheme.typography.titleMedium,
        color = GlacierCyan,
    )
    Text(
        text = "tvOS Launcher — Màn hình ngang Android TV với âm lịch Việt Nam, gán phím Mic tìm kiếm Google và giữ phím Home qua Hỗ trợ tiếp cận / ADB.",
        style = MaterialTheme.typography.bodyMedium,
        color = SoftWhite.copy(alpha = 0.80f),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            onClick = onResetAll,
            colors = ButtonDefaults.textButtonColors(contentColor = CoralSoft),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_reset))
        }
    }
}

@Composable
private fun StatusBadge(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) EmeraldSoft.copy(alpha = 0.16f) else AmberGlow.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                color = if (active) EmeraldSoft.copy(alpha = 0.45f) else AmberGlow.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (active) EmeraldSoft else AmberGlow,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = PureWhite,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
