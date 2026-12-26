package com.example.model

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.example.R

enum class LauncherScene(
    val id: String,
    val labelRes: Int,
    @DrawableRes val drawableRes: Int?,
) {
    NIGHT("night", R.string.scene_night, R.drawable.img_scene_night_1798197528045),
    GOLDEN("golden", R.string.scene_golden, R.drawable.img_scene_golden_1798197530102),
    WATERLINE("waterline", R.string.scene_waterline, R.drawable.img_scene_waterline_1798197530585),
    FOREST("forest", R.string.scene_forest, R.drawable.img_scene_forest_1798197530249),
    CUSTOM("custom", R.string.scene_custom, null);

    companion object {
        fun fromId(id: String?): LauncherScene =
            entries.firstOrNull { it.id == id } ?: NIGHT
    }
}

enum class AppearanceMode(val id: String, val labelRes: Int) {
    NIGHT_SCENES("scenes", R.string.mode_scenes),
    CLASSIC("classic", R.string.mode_classic);

    companion object {
        fun fromId(id: String?): AppearanceMode =
            entries.firstOrNull { it.id == id } ?: NIGHT_SCENES
    }
}

enum class IconRingStyle(val id: String, val labelRes: Int) {
    GLASS("glass", R.string.ring_glass),
    BRIGHT("bright", R.string.ring_bright),
    MINIMAL("minimal", R.string.ring_minimal);

    companion object {
        fun fromId(id: String?): IconRingStyle =
            entries.firstOrNull { it.id == id } ?: GLASS
    }
}

enum class ClockStyle(val id: String, val label: String) {
    LARGE("large", "Đồng hồ lớn"),
    SMALL("small", "Đồng hồ nhỏ");

    companion object {
        fun fromId(id: String?): ClockStyle =
            entries.firstOrNull { it.id == id } ?: LARGE
    }
}

enum class RemoteMicAction(val id: String, val label: String) {
    SMART_ALL("smart_all", "Thông minh (Mở app & Tìm tất cả)"),
    GOOGLE_VOICE("google_voice", "Giọng nói → Google"),
    YOUTUBE_VOICE("youtube_voice", "Giọng nói → YouTube"),
    GOOGLE_DIRECT("google_direct", "Trợ lý Google (Hệ thống)"),
    LAUNCHER_SEARCH("launcher_search", "Tìm trong Launcher");

    companion object {
        fun fromId(id: String?): RemoteMicAction =
            entries.firstOrNull { it.id == id } ?: SMART_ALL
    }
}

object RemoteKeyHelper {
    const val KEY_AUTO = 0

    val defaultMicKeys = setOf(
        KeyEvent.KEYCODE_VOICE_ASSIST,
        KeyEvent.KEYCODE_ASSIST,
        KeyEvent.KEYCODE_SEARCH,
    )

    val ignoredCaptureKeys = setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_HOME,
        KeyEvent.KEYCODE_POWER,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_ESCAPE,
    )

    data class KeyPreset(val keyCode: Int, val label: String)

    val presets = listOf(
        KeyPreset(KEY_AUTO, "Tự động"),
        KeyPreset(KeyEvent.KEYCODE_VOICE_ASSIST, "Voice Assist"),
        KeyPreset(KeyEvent.KEYCODE_ASSIST, "Assist"),
        KeyPreset(KeyEvent.KEYCODE_SEARCH, "Search"),
        KeyPreset(KeyEvent.KEYCODE_PROG_RED, "Phím Đỏ"),
        KeyPreset(KeyEvent.KEYCODE_PROG_YELLOW, "Phím Vàng"),
        KeyPreset(KeyEvent.KEYCODE_PROG_GREEN, "Phím Xanh lá"),
        KeyPreset(KeyEvent.KEYCODE_MENU, "Menu"),
        KeyPreset(KeyEvent.KEYCODE_INFO, "Info"),
    )

    fun displayName(keyCode: Int): String {
        if (keyCode == KEY_AUTO) return "Tự động (Mic / Assist / Search)"
        presets.firstOrNull { it.keyCode == keyCode }?.let {
            return "${it.label} (#$keyCode)"
        }
        val raw = KeyEvent.keyCodeToString(keyCode)
            .removePrefix("KEYCODE_")
            .replace('_', ' ')
            .lowercase()
            .replaceFirstChar { it.uppercase() }
        return "$raw (#$keyCode)"
    }

    fun shortName(keyCode: Int): String {
        if (keyCode == KEY_AUTO) return "Mic / Search"
        return presets.firstOrNull { it.keyCode == keyCode }?.label
            ?: KeyEvent.keyCodeToString(keyCode)
                .removePrefix("KEYCODE_")
                .replace('_', ' ')
    }
}

@Immutable
data class CustomIconConfig(
    val backgroundColorArgb: Long? = null,
    val zoomScale: Float = 1.0f,
    val customImagePath: String? = null,
)

@Stable
data class AppItem(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val displayLabel: String,
    val isSystemApp: Boolean,
    val isTvLeanback: Boolean,
    val iconBitmap: Bitmap?,
    val dominantColorArgb: Long,
    val customIcon: CustomIconConfig = CustomIconConfig(),
    val isHidden: Boolean = false,
    val inDock: Boolean = true,
)

@Immutable
data class DeviceTelemetry(
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 1,
    val ramPercent: Int = 0,
    val storageFreeGb: Double = 0.0,
    val storageTotalGb: Double = 1.0,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val networkLabel: String = "Ngoại tuyến",
    val isNetworkConnected: Boolean = false,
    val deviceModel: String = "",
    val androidVersion: String = "",
)

@Immutable
data class LauncherSettings(
    val appearanceMode: AppearanceMode = AppearanceMode.NIGHT_SCENES,
    val scene: LauncherScene = LauncherScene.NIGHT,
    val customWallpaperPath: String? = null,
    val clockStyle: ClockStyle = ClockStyle.LARGE,
    val iconSizeScale: Float = 1.0f,
    val dockRows: Int = 1,
    val ringStyle: IconRingStyle = IconRingStyle.GLASS,
    val showDashboardWidgets: Boolean = true,
    val showAppLabels: Boolean = true,
    val showSearchButton: Boolean = true,
    val quickNotes: String = "",
    val remoteMicEnabled: Boolean = true,
    val remoteMicKeyCode: Int = RemoteKeyHelper.KEY_AUTO,
    val remoteMicAction: RemoteMicAction = RemoteMicAction.SMART_ALL,
    val fixHomeKeyEnabled: Boolean = true,
)

@Immutable
sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object AllApps : ActiveOverlay
    data object Search : ActiveOverlay
    data object ControlCenter : ActiveOverlay
    data object Settings : ActiveOverlay
    data class IconEditor(val packageName: String) : ActiveOverlay
    data object NotesEditor : ActiveOverlay
    data object Screensaver : ActiveOverlay
}

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppItem> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val recentSearches: List<String> = emptyList(),
    val searchQuery: String = "",
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val isCapturingMicKey: Boolean = false,
    val statusToast: String? = null,
    val currentTimeText: String = "08:00",
    val currentDateText: String = "",
    val currentLunarDateText: String = "",
    val greetingRes: Int = R.string.greeting_morning,
) {
    val visibleApps: List<AppItem> = allApps.filter { !it.isHidden }
    val dockApps: List<AppItem> = visibleApps.filter { it.inDock }
    val otherApps: List<AppItem> = visibleApps.filter { !it.inDock }
    val hiddenApps: List<AppItem> = allApps.filter { it.isHidden }
}
