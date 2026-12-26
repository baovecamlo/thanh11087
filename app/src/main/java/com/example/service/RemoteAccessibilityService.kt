package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.LauncherPreferences
import com.example.model.LauncherSettings
import com.example.model.RemoteKeyHelper
import com.example.model.RemoteMicAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Key-only AccessibilityService for Android TV remotes.
 * Does NOT read screen content (canRetrieveWindowContent=false).
 * Caches preferences in memory so D-pad navigation has zero disk I/O overhead.
 */
class RemoteAccessibilityService : AccessibilityService() {

    private var prefs: LauncherPreferences? = null
    @Volatile
    private var cachedSettings: LauncherSettings = LauncherSettings()

    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        prefs?.let { cachedSettings = it.loadSettings(verifyFiles = false) }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val p = LauncherPreferences(applicationContext)
        prefs = p
        cachedSettings = p.loadSettings(verifyFiles = false)
        p.registerOnChangeListener(prefsChangeListener)
        _isServiceConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: this service only intercepts remote key events.
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onDestroy() {
        prefs?.unregisterOnChangeListener(prefsChangeListener)
        prefs = null
        _isServiceConnected.value = false
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) {
            return false
        }
        val settings = cachedSettings
        val keyCode = event.keyCode

        // 1. Optional Home key redirect to keep tvOS Launcher as default Home
        if (settings.fixHomeKeyEnabled && keyCode == KeyEvent.KEYCODE_HOME) {
            openLauncherHome()
            return true
        }

        // 2. Global remote Mic / Voice Search button mapping
        if (settings.remoteMicEnabled) {
            val mappedKey = settings.remoteMicKeyCode
            val matched = if (mappedKey == RemoteKeyHelper.KEY_AUTO) {
                keyCode in RemoteKeyHelper.defaultMicKeys
            } else {
                keyCode == mappedKey
            }
            if (matched) {
                when (settings.remoteMicAction) {
                    RemoteMicAction.GOOGLE_DIRECT -> launchGoogleDirectVoice()
                    RemoteMicAction.SMART_ALL,
                    RemoteMicAction.GOOGLE_VOICE,
                    RemoteMicAction.YOUTUBE_VOICE,
                    RemoteMicAction.LAUNCHER_SEARCH,
                    -> openLauncherForMicTrigger()
                }
                return true
            }
        }

        return false
    }

    private fun openLauncherHome() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun openLauncherForMicTrigger() {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_TRIGGER_REMOTE_MIC
            putExtra(EXTRA_TRIGGER_REMOTE_MIC, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun launchGoogleDirectVoice() {
        val speechWebIntent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val voiceCommandIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(speechWebIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(assistIntent)
            } catch (_: ActivityNotFoundException) {
                try {
                    startActivity(voiceCommandIntent)
                } catch (_: ActivityNotFoundException) {
                    openLauncherForMicTrigger()
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMOTE_MIC = "com.example.action.TRIGGER_REMOTE_MIC"
        const val EXTRA_TRIGGER_REMOTE_MIC = "extra_trigger_remote_mic"

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()
    }
}
