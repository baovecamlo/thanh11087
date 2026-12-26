package com.example.util

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.MainActivity
import com.example.service.RemoteAccessibilityService

/**
 * Helper for checking Accessibility Service status, ADB-granted WRITE_SECURE_SETTINGS,
 * auto-enabling the remote key Accessibility Service, and generating exact ADB commands.
 */
object RemoteAccessHelper {

    fun serviceComponent(context: Context): ComponentName =
        ComponentName(context.packageName, RemoteAccessibilityService::class.java.name)

    fun serviceId(context: Context): String =
        "${context.packageName}/${RemoteAccessibilityService::class.java.name}"

    fun hasWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = serviceId(context)
        val expectedShort = "${context.packageName}/.service.${RemoteAccessibilityService::class.java.simpleName}"
        return enabled.split(':').any {
            it.equals(expected, ignoreCase = true) || it.equals(expectedShort, ignoreCase = true)
        }
    }

    /**
     * Enables RemoteAccessibilityService automatically when WRITE_SECURE_SETTINGS has been
     * granted once via ADB. Never throws if permission is absent.
     */
    fun tryEnableAccessibilityViaAdb(context: Context): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            val resolver = context.contentResolver
            val target = serviceId(context)
            val current = Settings.Secure.getString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            val list = current
                .split(':')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (list.none { it.equals(target, ignoreCase = true) }) {
                list.add(target)
            }
            Settings.Secure.putString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                list.joinToString(":"),
            )
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        }.getOrDefault(false)
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun adbGrantSecureSettingsCommand(context: Context): String =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    fun adbSetDefaultHomeCommand(context: Context): String =
        "adb shell cmd package set-home-activity ${context.packageName}/${MainActivity::class.java.name}"

    fun adbEnableAccessibilityCommand(context: Context): String {
        val svc = serviceId(context)
        return "adb shell settings put secure enabled_accessibility_services $svc && adb shell settings put secure accessibility_enabled 1"
    }

    fun combinedAdbSetupCommand(context: Context): String =
        listOf(
            adbGrantSecureSettingsCommand(context),
            adbSetDefaultHomeCommand(context),
        ).joinToString(" && ")
}
