package com.example

import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ActiveOverlay
import com.example.model.AppItem
import com.example.model.RemoteKeyHelper
import com.example.model.RemoteMicAction
import com.example.util.VoiceCommand
import com.example.util.VoiceCommandRouter
import com.example.ui.LauncherViewModel
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SceneBackdrop
import com.example.ui.screens.AllAppsModal
import com.example.ui.screens.ControlCenterModal
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IconEditorModal
import com.example.ui.screens.NotesModal
import com.example.ui.screens.ScreensaverOverlay
import com.example.ui.screens.SearchModal
import com.example.ui.screens.SettingsModal
import com.example.service.RemoteAccessibilityService
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TvOSLauncherTheme
import com.example.util.RemoteAccessHelper
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var onRemoteVoiceSearch: (() -> Unit)? = null
    private var onRemoteKeyEvent: ((KeyEvent) -> Boolean)? = null
    private var pendingMicTrigger = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        pendingMicTrigger = shouldTriggerMic(intent)
        autoEnableAccessibilityIfPermitted()
        setContent {
            TvOSLauncherTheme {
                TvOSLauncherRoot(
                    onRegisterVoiceKeyHandler = { handler ->
                        onRemoteVoiceSearch = handler
                        if (handler != null && pendingMicTrigger) {
                            pendingMicTrigger = false
                            handler()
                        }
                    },
                    onRegisterRemoteKeyHandler = { handler -> onRemoteKeyEvent = handler },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldTriggerMic(intent)) {
            val handler = onRemoteVoiceSearch
            if (handler != null) {
                handler()
            } else {
                pendingMicTrigger = true
            }
        }
    }

    override fun onResume() {
        super.onResume()
        autoEnableAccessibilityIfPermitted()
    }

    private fun shouldTriggerMic(intent: Intent?): Boolean {
        if (intent == null) return false
        return intent.action == RemoteAccessibilityService.ACTION_TRIGGER_REMOTE_MIC ||
            intent.getBooleanExtra(RemoteAccessibilityService.EXTRA_TRIGGER_REMOTE_MIC, false)
    }

    private fun autoEnableAccessibilityIfPermitted() {
        if (RemoteAccessHelper.hasWriteSecureSettings(this) &&
            !RemoteAccessHelper.isAccessibilityEnabled(this)
        ) {
            RemoteAccessHelper.tryEnableAccessibilityViaAdb(this)
        }
    }

    override fun onSearchRequested(): Boolean {
        val handler = onRemoteVoiceSearch
        if (handler != null) {
            handler()
            return true
        }
        return super.onSearchRequested()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val handler = onRemoteKeyEvent
        if (handler != null && handler(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
fun TvOSLauncherRoot(
    onRegisterVoiceKeyHandler: ((() -> Unit)?) -> Unit = {},
    onRegisterRemoteKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit = {},
    viewModel: LauncherViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setForegroundActive(true)
                Lifecycle.Event.ON_STOP -> viewModel.setForegroundActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.setForegroundActive(true)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setForegroundActive(false)
        }
    }

    val context = LocalContext.current
    var voiceSearchTarget by remember { mutableStateOf(VoiceSearchTarget.LAUNCHER) }

    val startGoogleWebSearch: (String) -> Unit = { query ->
        val clean = query.trim()
        if (clean.isNotBlank()) {
            viewModel.recordRecentSearch(clean)
            val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val browserFallback = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(clean)}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(webSearchIntent) }.isFailure &&
                runCatching { context.startActivity(browserFallback) }.isFailure
            ) {
                viewModel.applyVoiceSearchResult(clean)
            }
        }
    }

    val startYouTubeSearch: (String) -> Unit = { query ->
        val clean = query.trim()
        if (clean.isNotBlank()) {
            viewModel.recordRecentSearch(clean)
            val youtubePackages = listOf(
                "com.google.android.youtube.tv",
                "com.google.android.youtube",
                "org.smarttube.stable",
                "com.teamsmart.videomanager.tv",
                "com.liskovsoft.smarttubetv.beta",
            )
            var launched = false
            for (pkg in youtubePackages) {
                val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
                    `package` = pkg
                    putExtra(SearchManager.QUERY, clean)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (runCatching { context.startActivity(searchIntent) }.isSuccess) {
                    launched = true
                    break
                }
            }
            if (!launched) {
                val ytUri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(clean)}")
                for (pkg in youtubePackages) {
                    val viewIntent = Intent(Intent.ACTION_VIEW, ytUri).apply {
                        `package` = pkg
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (runCatching { context.startActivity(viewIntent) }.isSuccess) {
                        launched = true
                        break
                    }
                }
                if (!launched) {
                    val fallbackView = Intent(Intent.ACTION_VIEW, ytUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (runCatching { context.startActivity(fallbackView) }.isFailure) {
                        viewModel.applyVoiceSearchResult(clean)
                    }
                }
            }
        }
    }

    val startGlobalTvSearch: (String) -> Unit = { query ->
        val clean = query.trim()
        if (clean.isNotBlank()) {
            viewModel.recordRecentSearch(clean)
            val globalSearchIntent = Intent(Intent.ACTION_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(globalSearchIntent) }.isFailure) {
                startGoogleWebSearch(clean)
            }
        }
    }

    val searchInApp: (AppItem, String) -> Unit = { app, query ->
        val clean = query.trim()
        val isYouTubeFamily = app.packageName in setOf(
            "com.google.android.youtube.tv",
            "com.google.android.youtube",
            "org.smarttube.stable",
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
        )
        if (clean.isBlank()) {
            viewModel.showNotice("Đang mở ${app.displayLabel}")
            viewModel.launchApp(app.packageName, app.activityName)
        } else if (isYouTubeFamily) {
            viewModel.showNotice("Đang tìm trên ${app.displayLabel}: \"$clean\"")
            startYouTubeSearch(clean)
        } else {
            viewModel.recordRecentSearch(clean)
            val appSearchIntent = Intent(Intent.ACTION_SEARCH).apply {
                `package` = app.packageName
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(appSearchIntent) }.isSuccess) {
                viewModel.showNotice("Đang tìm trong ${app.displayLabel}: \"$clean\"")
            } else {
                viewModel.showNotice("Đã mở ${app.displayLabel} (ứng dụng chưa hỗ trợ tìm trực tiếp)")
                viewModel.launchApp(app.packageName, app.activityName)
            }
        }
    }

    val handleSmartVoiceResult: (String) -> Unit = { spoken ->
        when (val cmd = VoiceCommandRouter.resolve(spoken, state.visibleApps, state.allApps)) {
            is VoiceCommand.OpenApp -> {
                viewModel.closeOverlay()
                viewModel.showNotice("Đang mở ${cmd.app.displayLabel}")
                viewModel.launchApp(cmd.app.packageName, cmd.app.activityName)
            }
            is VoiceCommand.SearchInApp -> {
                viewModel.closeOverlay()
                searchInApp(cmd.app, cmd.query)
            }
            is VoiceCommand.SearchYouTube -> {
                viewModel.closeOverlay()
                viewModel.showNotice("Đang tìm trên YouTube: \"${cmd.query}\"")
                startYouTubeSearch(cmd.query)
            }
            is VoiceCommand.SearchGoogle -> {
                viewModel.closeOverlay()
                viewModel.showNotice("Đang tìm trên Google: \"${cmd.query}\"")
                startGoogleWebSearch(cmd.query)
            }
            is VoiceCommand.OpenSystemSetting -> {
                viewModel.closeOverlay()
                viewModel.showNotice("Đang mở ${cmd.label}")
                viewModel.openSystemSetting(cmd.action)
            }
            VoiceCommand.OpenLauncherSettings -> {
                viewModel.openOverlay(ActiveOverlay.Settings)
            }
            VoiceCommand.OpenScreensaver -> {
                viewModel.openOverlay(ActiveOverlay.Screensaver)
            }
            VoiceCommand.CleanMemory -> {
                viewModel.cleanMemory()
            }
            is VoiceCommand.UniversalSearch -> {
                viewModel.applyVoiceSearchResult(cmd.query)
            }
        }
    }

    // Zero-permission Google Voice Search launcher (Vietnamese default)
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val target = voiceSearchTarget
        voiceSearchTarget = VoiceSearchTarget.SMART_ALL
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                when (target) {
                    VoiceSearchTarget.SMART_ALL -> handleSmartVoiceResult(spoken)
                    VoiceSearchTarget.YOUTUBE -> {
                        viewModel.showNotice("Đang tìm trên YouTube: \"$spoken\"")
                        startYouTubeSearch(spoken)
                    }
                    VoiceSearchTarget.GOOGLE_WEB -> {
                        viewModel.showNotice("Đang tìm trên Google: \"$spoken\"")
                        startGoogleWebSearch(spoken)
                    }
                    VoiceSearchTarget.LAUNCHER -> {
                        viewModel.applyVoiceSearchResult(spoken)
                    }
                }
            }
        }
    }

    val startVoiceSearchFor: (VoiceSearchTarget) -> Unit = { target ->
        voiceSearchTarget = target
        val promptRes = when (target) {
            VoiceSearchTarget.SMART_ALL -> R.string.voice_search_smart_prompt
            VoiceSearchTarget.YOUTUBE -> R.string.voice_search_youtube_prompt
            else -> R.string.voice_search_prompt
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(promptRes))
        }
        if (runCatching { voiceSearchLauncher.launch(intent) }.isFailure) {
            voiceSearchTarget = VoiceSearchTarget.SMART_ALL
            viewModel.showNotice(context.getString(R.string.voice_search_unavailable))
        }
    }

    val startGoogleDirectVoice: () -> Unit = {
        val speechWebIntent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val voiceCommandIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(speechWebIntent) }.isFailure &&
            runCatching { context.startActivity(assistIntent) }.isFailure &&
            runCatching { context.startActivity(voiceCommandIntent) }.isFailure
        ) {
            startVoiceSearchFor(VoiceSearchTarget.SMART_ALL)
        }
    }

    val triggerRemoteMicAction: () -> Unit = {
        when (state.settings.remoteMicAction) {
            RemoteMicAction.SMART_ALL -> startVoiceSearchFor(VoiceSearchTarget.SMART_ALL)
            RemoteMicAction.GOOGLE_VOICE -> startVoiceSearchFor(VoiceSearchTarget.GOOGLE_WEB)
            RemoteMicAction.YOUTUBE_VOICE -> startVoiceSearchFor(VoiceSearchTarget.YOUTUBE)
            RemoteMicAction.GOOGLE_DIRECT -> startGoogleDirectVoice()
            RemoteMicAction.LAUNCHER_SEARCH -> startVoiceSearchFor(VoiceSearchTarget.LAUNCHER)
        }
    }

    val currentTriggerRemoteMicAction by rememberUpdatedState(triggerRemoteMicAction)
    val startVoiceSearch: () -> Unit = { startVoiceSearchFor(VoiceSearchTarget.SMART_ALL) }

    DisposableEffect(onRegisterVoiceKeyHandler) {
        onRegisterVoiceKeyHandler { currentTriggerRemoteMicAction() }
        onDispose { onRegisterVoiceKeyHandler(null) }
    }

    DisposableEffect(
        onRegisterRemoteKeyHandler,
        state.isCapturingMicKey,
        state.settings.remoteMicEnabled,
        state.settings.remoteMicKeyCode,
    ) {
        onRegisterRemoteKeyHandler { event ->
            if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) {
                return@onRegisterRemoteKeyHandler false
            }
            val keyCode = event.keyCode
            if (state.isCapturingMicKey) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    viewModel.cancelCapturingMicKey()
                    return@onRegisterRemoteKeyHandler true
                }
                if (keyCode in RemoteKeyHelper.ignoredCaptureKeys) {
                    return@onRegisterRemoteKeyHandler false
                }
                viewModel.updateRemoteMicKey(keyCode)
                return@onRegisterRemoteKeyHandler true
            }
            if (!state.settings.remoteMicEnabled) {
                return@onRegisterRemoteKeyHandler false
            }
            val mappedKey = state.settings.remoteMicKeyCode
            val matched = if (mappedKey == RemoteKeyHelper.KEY_AUTO) {
                keyCode in RemoteKeyHelper.defaultMicKeys
            } else {
                keyCode == mappedKey
            }
            if (matched) {
                currentTriggerRemoteMicAction()
                return@onRegisterRemoteKeyHandler true
            }
            false
        }
        onDispose { onRegisterRemoteKeyHandler(null) }
    }

    // Zero-permission Photo Picker for custom wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(uri)
        }
    }

    // Zero-permission Photo Picker for custom circular icon photo
    val iconEditorPkg = (state.activeOverlay as? ActiveOverlay.IconEditor)?.packageName
    val iconPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && iconEditorPkg != null) {
            viewModel.saveCustomIconPhoto(iconEditorPkg, uri)
        }
    }

    // Auto-dismiss transient glass status toast
    LaunchedEffect(state.statusToast) {
        if (state.statusToast != null) {
            delay(2_600L)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric Scene Wallpaper
        SceneBackdrop(
            scene = state.settings.scene,
            customWallpaperPath = state.settings.customWallpaperPath,
            scrimAlpha = if (state.activeOverlay == ActiveOverlay.None) 0.24f else 0.42f,
        )

        // Primary Launcher Home Screen
        HomeScreen(
            state = state,
            onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
            onEditAppIcon = { app -> viewModel.openOverlay(ActiveOverlay.IconEditor(app.packageName)) },
            onOpenOverlay = { overlay -> viewModel.openOverlay(overlay) },
            onVoiceSearch = triggerRemoteMicAction,
            onCleanMemory = { viewModel.cleanMemory() },
        )

        // Modal Overlays
        when (val overlay = state.activeOverlay) {
            ActiveOverlay.None -> Unit

            ActiveOverlay.AllApps -> {
                AllAppsModal(
                    apps = state.visibleApps,
                    iconSizeScale = state.settings.iconSizeScale,
                    ringStyle = state.settings.ringStyle,
                    onLaunchApp = { app ->
                        viewModel.closeOverlay()
                        viewModel.launchApp(app.packageName, app.activityName)
                    },
                    onEditAppIcon = { app ->
                        viewModel.openOverlay(ActiveOverlay.IconEditor(app.packageName))
                    },
                    onOpenSearch = { viewModel.openOverlay(ActiveOverlay.Search) },
                    onClose = { viewModel.closeOverlay() },
                )
            }

            ActiveOverlay.Search -> {
                SearchModal(
                    apps = state.visibleApps,
                    query = state.searchQuery,
                    recentSearches = state.recentSearches,
                    ringStyle = state.settings.ringStyle,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onVoiceSearch = startVoiceSearch,
                    onSearchWeb = startGoogleWebSearch,
                    onSearchYouTube = startYouTubeSearch,
                    onSearchGlobalTv = startGlobalTvSearch,
                    onRecordSearch = { viewModel.recordRecentSearch(it) },
                    onLaunchApp = { app ->
                        viewModel.closeOverlay()
                        viewModel.launchApp(app.packageName, app.activityName)
                    },
                    onEditAppIcon = { app ->
                        viewModel.openOverlay(ActiveOverlay.IconEditor(app.packageName))
                    },
                    onOpenSettings = { viewModel.openOverlay(ActiveOverlay.Settings) },
                    onClose = { viewModel.closeOverlay() },
                )
            }

            ActiveOverlay.ControlCenter -> {
                ControlCenterModal(
                    state = state,
                    onCleanMemory = { viewModel.cleanMemory() },
                    onSelectScene = { viewModel.updateScene(it) },
                    onSelectMode = { viewModel.updateAppearanceMode(it) },
                    onSelectRingStyle = { viewModel.updateRingStyle(it) },
                    onOpenSystemSetting = { action -> viewModel.openSystemSetting(action) },
                    onVoiceSearch = triggerRemoteMicAction,
                    onOpenScreensaver = { viewModel.openOverlay(ActiveOverlay.Screensaver) },
                    onOpenSettings = { viewModel.openOverlay(ActiveOverlay.Settings) },
                    onClose = { viewModel.closeOverlay() },
                )
            }

            ActiveOverlay.Settings -> {
                SettingsModal(
                    state = state,
                    onSelectMode = { viewModel.updateAppearanceMode(it) },
                    onSelectScene = { viewModel.updateScene(it) },
                    onPickWallpaper = {
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectClockStyle = { viewModel.updateClockStyle(it) },
                    onChangeIconScale = { viewModel.updateIconSizeScale(it) },
                    onChangeDockRows = { viewModel.updateDockRows(it) },
                    onSelectRingStyle = { viewModel.updateRingStyle(it) },
                    onToggleWidgets = { viewModel.updateShowDashboardWidgets(it) },
                    onToggleLabels = { viewModel.updateShowAppLabels(it) },
                    onToggleSearch = { viewModel.updateShowSearchButton(it) },
                    onToggleRemoteMic = { viewModel.updateRemoteMicEnabled(it) },
                    onSelectRemoteMicKey = { viewModel.updateRemoteMicKey(it) },
                    onSelectRemoteMicAction = { viewModel.updateRemoteMicAction(it) },
                    onStartCaptureMicKey = { viewModel.startCapturingMicKey() },
                    onCancelCaptureMicKey = { viewModel.cancelCapturingMicKey() },
                    onTestRemoteMic = triggerRemoteMicAction,
                    onToggleFixHomeKey = { viewModel.updateFixHomeKeyEnabled(it) },
                    onShowNotice = { viewModel.showNotice(it) },
                    onCleanMemory = { viewModel.cleanMemory() },
                    onOpenSystemSetting = { action -> viewModel.openSystemSetting(action) },
                    onOpenScreensaver = { viewModel.openOverlay(ActiveOverlay.Screensaver) },
                    onToggleAppInDock = { pkg, inDock -> viewModel.setAppInDock(pkg, inDock) },
                    onUnhideApp = { viewModel.setAppHidden(it, false) },
                    onResetAll = { viewModel.resetAllCustomizations() },
                    onClose = { viewModel.closeOverlay() },
                )
            }

            is ActiveOverlay.IconEditor -> {
                val app = state.allApps.firstOrNull { it.packageName == overlay.packageName }
                if (app != null) {
                    IconEditorModal(
                        app = app,
                        ringStyle = state.settings.ringStyle,
                        onPickCustomPhoto = {
                            iconPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onMoveOrder = { delta -> viewModel.moveAppInOrder(app.packageName, delta) },
                        onRemoveFromDock = { viewModel.setAppInDock(app.packageName, false) },
                        onHideApp = { viewModel.setAppHidden(app.packageName, true) },
                        onReset = { viewModel.resetAppIcon(app.packageName) },
                        onSave = { newLabel, newConfig, inDock ->
                            viewModel.saveIconEdits(app.packageName, newLabel, newConfig, inDock)
                            viewModel.closeOverlay()
                        },
                        onClose = { viewModel.closeOverlay() },
                    )
                } else {
                    LaunchedEffect(overlay.packageName) {
                        viewModel.closeOverlay()
                    }
                }
            }

            ActiveOverlay.NotesEditor -> {
                NotesModal(
                    initialNotes = state.settings.quickNotes,
                    onSave = { viewModel.updateQuickNotes(it) },
                    onClose = { viewModel.closeOverlay() },
                )
            }

            ActiveOverlay.Screensaver -> {
                ScreensaverOverlay(
                    state = state,
                    onDismiss = { viewModel.closeOverlay() },
                )
            }
        }

        // Transient Liquid Glass Status Toast
        AnimatedVisibility(
            visible = state.statusToast != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 24.dp, end = 24.dp),
        ) {
            state.statusToast?.let { msg ->
                LiquidGlassSurface(
                    shape = CircleShape,
                    containerColor = Color(0xDC0C1628),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

private enum class VoiceSearchTarget {
    SMART_ALL,
    LAUNCHER,
    GOOGLE_WEB,
    YOUTUBE,
}
