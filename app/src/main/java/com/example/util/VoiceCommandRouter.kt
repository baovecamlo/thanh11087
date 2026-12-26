package com.example.util

import android.provider.Settings
import com.example.model.AppItem
import java.text.Normalizer
import java.util.Locale

sealed interface VoiceCommand {
    data class OpenApp(val app: AppItem, val spokenText: String) : VoiceCommand
    data class SearchInApp(val app: AppItem, val query: String, val spokenText: String) : VoiceCommand
    data class SearchYouTube(val query: String, val spokenText: String) : VoiceCommand
    data class SearchGoogle(val query: String, val spokenText: String) : VoiceCommand
    data class OpenSystemSetting(val action: String, val label: String) : VoiceCommand
    data object OpenLauncherSettings : VoiceCommand
    data object OpenScreensaver : VoiceCommand
    data object CleanMemory : VoiceCommand
    data class UniversalSearch(val query: String) : VoiceCommand
}

/**
 * Parses natural Vietnamese and English voice commands spoken after pressing the TV remote Mic key.
 * Handles launching installed apps, searching inside YouTube/Google/other apps, quick TV controls,
 * and falls back to universal search showing matching apps + web/YouTube/TV search options.
 */
object VoiceCommandRouter {

    private val openPrefixes = listOf(
        "hay mo ",
        "lam on mo ",
        "vui long mo ",
        "cho toi mo ",
        "mo ung dung ",
        "mo app ",
        "bat ung dung ",
        "bat app ",
        "chay ung dung ",
        "chay app ",
        "khoi dong ",
        "open app ",
        "launch app ",
        "open ",
        "launch ",
        "start ",
        "mo ",
        "bat ",
        "vao ",
        "chay ",
    )

    private val searchPrefixes = listOf(
        "tim kiem ",
        "tim ",
        "search for ",
        "search ",
        "tra cuu ",
        "xem ",
        "nghe ",
        "play ",
    )

    private val trailingNoise = listOf(
        " giup toi",
        " cho toi",
        " giup",
        " nhe",
        " nha",
        " di",
        " len",
        " please",
    )

    private val youtubeTargets = setOf(
        "youtube",
        "you tube",
        "ytb",
        "yt",
        "du tup",
        "diu tup",
        "diu tuc",
        "du tuc",
        "smarttube",
        "smart tube",
    )

    private val googleTargets = setOf(
        "google",
        "gu go",
        "gu gol",
        "gu gon",
        "gg",
        "web",
        "mang",
    )

    private val appAliases: Map<String, List<String>> = mapOf(
        "com.google.android.youtube.tv" to listOf("youtube", "youtube tv", "diu tup", "du tup", "ytb", "yt"),
        "com.google.android.youtube" to listOf("youtube", "diu tup", "du tup", "ytb", "yt"),
        "org.smarttube.stable" to listOf("smarttube", "smart tube", "smart youtube", "youtube"),
        "com.teamsmart.videomanager.tv" to listOf("smarttube", "smart tube", "smart youtube", "youtube"),
        "com.liskovsoft.smarttubetv.beta" to listOf("smarttube", "smart tube", "youtube"),
        "com.netflix.ninja" to listOf("netflix", "net flix", "net flich"),
        "com.netflix.mediaclient" to listOf("netflix", "net flix"),
        "com.google.android.apps.tv.launcherx" to listOf("google tv"),
        "com.android.vending" to listOf("ch play", "play store", "google play", "cua hang play", "cua hang ung dung"),
        "com.spotify.tv.android" to listOf("spotify", "spo ti fi", "nhac spotify"),
        "com.spotify.music" to listOf("spotify", "spo ti fi"),
        "com.fpt.fptplay" to listOf("fpt play", "fpt"),
        "com.fptplay.tv" to listOf("fpt play", "fpt"),
        "vn.vtv.vtvgo" to listOf("vtv go", "vtvgo", "vtv"),
        "com.vieon.tv" to listOf("vieon", "vie on"),
        "com.kodi.xbmc" to listOf("kodi"),
        "org.xbmc.kodi" to listOf("kodi"),
        "com.android.chrome" to listOf("chrome", "trinh duyet", "google chrome"),
        "com.google.android.apps.searchlite" to listOf("google"),
    )

    private val openThenSearchRegex =
        Regex("^(?:mo|bat|vao|open|launch)\\s+(.+?)\\s+(?:tim kiem|tim|xem|nghe|search|play)\\s+(.+)$")
    private val onTargetRegex =
        Regex("^(?:tim kiem |tim |xem |nghe |search |play )?(.+?)\\s+(?:tren|o|trong|bang|on|in)\\s+(.+)$")
    private val originalTargetSuffixRegex =
        Regex("(?i)\\s+(?:trên|tren|ở|o|trong|bằng|bang|on|in)\\s+[^\\s].*$")
    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphaNumRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    private val quickCleanRamSet =
        setOf("don ram", "giai phong ram", "tang toc", "tang toc tv", "xoa bo nho", "clean ram", "clear ram")
    private val quickScreensaverSet = setOf("man hinh cho", "screensaver", "nghi ngoi")
    private val quickWifiSet = setOf("wifi", "wi fi", "mang wifi", "cai dat wifi", "open wifi")
    private val quickBluetoothSet = setOf("bluetooth", "cai dat bluetooth", "open bluetooth")
    private val quickSoundSet = setOf("am thanh", "cai dat am thanh", "volume", "sound settings")
    private val quickDisplaySet = setOf("hien thi", "do sang", "cai dat man hinh", "display settings")
    private val quickAccessibilitySet = setOf("ho tro tiep can", "accessibility")
    private val quickSystemSettingsSet =
        setOf("cai dat he thong", "cai dat tv", "cai dat android", "system settings", "android settings")
    private val quickLauncherSettingsSet = setOf("cai dat", "mo cai dat", "settings", "open settings")

    private val openThenSearchKeywords =
        listOf("tìm kiếm", "tim kiem", "tìm", "tim", "xem", "nghe", "search", "play")

    fun resolve(
        spokenText: String,
        visibleApps: List<AppItem>,
        allApps: List<AppItem> = visibleApps,
    ): VoiceCommand {
        val raw = spokenText.trim()
        if (raw.isBlank()) return VoiceCommand.UniversalSearch("")

        val normalized = stripTrailingNoise(normalize(raw))
        if (normalized.isBlank()) return VoiceCommand.UniversalSearch(raw)

        // 1. Built-in quick launcher / TV control commands
        when (normalized) {
            in quickCleanRamSet -> return VoiceCommand.CleanMemory
            in quickScreensaverSet -> return VoiceCommand.OpenScreensaver
            in quickWifiSet -> return VoiceCommand.OpenSystemSetting(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi")
            in quickBluetoothSet -> return VoiceCommand.OpenSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth")
            in quickSoundSet -> return VoiceCommand.OpenSystemSetting(Settings.ACTION_SOUND_SETTINGS, "Âm thanh")
            in quickDisplaySet -> return VoiceCommand.OpenSystemSetting(Settings.ACTION_DISPLAY_SETTINGS, "Hiển thị")
            in quickAccessibilitySet ->
                return VoiceCommand.OpenSystemSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Hỗ trợ tiếp cận")
            in quickSystemSettingsSet ->
                return VoiceCommand.OpenSystemSetting(Settings.ACTION_SETTINGS, "Cài đặt TV")
            in quickLauncherSettingsSet -> return VoiceCommand.OpenLauncherSettings
        }

        // 2. "mở <app> tìm <query>" pattern (e.g. "mở youtube tìm nhạc vàng")
        openThenSearchRegex.find(normalized)?.let { match ->
            val targetNorm = match.groupValues[1].trim()
            val queryNorm = match.groupValues[2].trim()
            val queryRaw = extractOriginalAfterKeyword(raw, openThenSearchKeywords)
                .ifBlank { queryNorm }
            if (targetNorm in youtubeTargets) {
                return VoiceCommand.SearchYouTube(queryRaw, raw)
            }
            if (targetNorm in googleTargets) {
                return VoiceCommand.SearchGoogle(queryRaw, raw)
            }
            findBestAppMatch(targetNorm, allApps)?.let { app ->
                return VoiceCommand.SearchInApp(app, queryRaw, raw)
            }
        }

        // 3. "<query> trên <target>" / "tìm <query> trên <target>" pattern
        onTargetRegex.find(normalized)?.let { match ->
            val queryPartNorm = match.groupValues[1].trim()
            val targetNorm = match.groupValues[2].trim()
            val queryRaw = extractOriginalQueryForOnTarget(raw)
                .ifBlank { queryPartNorm }
            if (targetNorm in youtubeTargets && queryRaw.isNotBlank()) {
                return VoiceCommand.SearchYouTube(queryRaw, raw)
            }
            if (targetNorm in googleTargets && queryRaw.isNotBlank()) {
                return VoiceCommand.SearchGoogle(queryRaw, raw)
            }
            if (queryRaw.isNotBlank()) {
                findBestAppMatch(targetNorm, allApps)?.let { app ->
                    return VoiceCommand.SearchInApp(app, queryRaw, raw)
                }
            }
        }

        // 4. Direct "youtube <query>" / "google <query>" shortcuts
        for (yt in listOf("youtube ", "you tube ", "ytb ", "diu tup ", "du tup ")) {
            if (normalized.startsWith(yt) && normalized.length > yt.length) {
                val queryRaw = raw.substringAfter(" ").trim()
                val cleanedQuery = stripLeadingSearchPrefix(queryRaw).ifBlank { normalized.removePrefix(yt).trim() }
                return VoiceCommand.SearchYouTube(cleanedQuery, raw)
            }
        }
        for (gg in listOf("google ", "gu go ")) {
            if (normalized.startsWith(gg) && normalized.length > gg.length) {
                val queryRaw = raw.substringAfter(" ").trim()
                val cleanedQuery = stripLeadingSearchPrefix(queryRaw).ifBlank { normalized.removePrefix(gg).trim() }
                return VoiceCommand.SearchGoogle(cleanedQuery, raw)
            }
        }

        // 5. Explicit "mở <tên ứng dụng>" / "open <app>"
        for (prefix in openPrefixes) {
            if (normalized.startsWith(prefix)) {
                val target = normalized.removePrefix(prefix).trim()
                if (target.isNotBlank()) {
                    // Check quick system settings after "mở"
                    resolveSettingTarget(target)?.let { return it }
                    // Match against visible apps first, then all installed apps
                    findBestAppMatch(target, visibleApps)?.let { return VoiceCommand.OpenApp(it, raw) }
                    findBestAppMatch(target, allApps)?.let { return VoiceCommand.OpenApp(it, raw) }
                    // Not an installed app -> fall back to universal search
                    return VoiceCommand.UniversalSearch(target)
                }
            }
        }

        // 6. Explicit search prefix without specifying an app -> Universal Search
        for (prefix in searchPrefixes) {
            if (normalized.startsWith(prefix)) {
                val cleaned = stripLeadingSearchPrefix(raw)
                return VoiceCommand.UniversalSearch(cleaned.ifBlank { raw })
            }
        }

        // 7. Bare app name (e.g. user simply says "YouTube", "Netflix", "VTV Go", "SmartTube")
        findExactOrCompactAppMatch(normalized, visibleApps)?.let {
            return VoiceCommand.OpenApp(it, raw)
        }

        // 8. Anything else -> Universal Search with matching apps + YouTube/Google/TV buttons
        return VoiceCommand.UniversalSearch(raw)
    }

    private fun resolveSettingTarget(target: String): VoiceCommand? = when (target) {
        "wifi", "wi fi", "mang", "mang wifi" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi")
        "bluetooth" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth")
        "am thanh", "sound", "volume" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_SOUND_SETTINGS, "Âm thanh")
        "hien thi", "man hinh", "do sang", "display" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_DISPLAY_SETTINGS, "Hiển thị")
        "ho tro tiep can", "accessibility" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Hỗ trợ tiếp cận")
        "cai dat he thong", "cai dat tv", "cai dat android", "system settings" ->
            VoiceCommand.OpenSystemSetting(Settings.ACTION_SETTINGS, "Cài đặt TV")
        "cai dat", "settings" ->
            VoiceCommand.OpenLauncherSettings
        else -> null
    }

    private fun findExactOrCompactAppMatch(queryNorm: String, apps: List<AppItem>): AppItem? {
        val compactQuery = queryNorm.replace(" ", "")
        if (compactQuery.length < 2) return null
        return apps.firstOrNull { app ->
            val candidates = appCandidateNames(app)
            candidates.any { cand ->
                cand == queryNorm || cand.replace(" ", "") == compactQuery
            }
        }
    }

    private fun findBestAppMatch(queryNorm: String, apps: List<AppItem>): AppItem? {
        val compactQuery = queryNorm.replace(" ", "")
        if (compactQuery.length < 2) return null
        var bestApp: AppItem? = null
        var bestScore = 0
        val queryTokens = queryNorm.split(" ").filter { it.isNotBlank() }.toSet()

        for (app in apps) {
            val candidates = appCandidateNames(app)
            var appScore = 0
            for (cand in candidates) {
                val compactCand = cand.replace(" ", "")
                val score = when {
                    cand == queryNorm || compactCand == compactQuery -> 100
                    cand.startsWith(queryNorm) && queryNorm.length >= 3 -> 85
                    queryNorm.startsWith(cand) && cand.length >= 3 -> 80
                    cand.contains(queryNorm) && queryNorm.length >= 4 -> 72
                    compactCand.contains(compactQuery) && compactQuery.length >= 4 -> 68
                    else -> {
                        val candTokens = cand.split(" ").filter { it.isNotBlank() }.toSet()
                        if (queryTokens.isNotEmpty() && candTokens.isNotEmpty()) {
                            val overlap = queryTokens.intersect(candTokens).size
                            val ratio = overlap.toFloat() / maxOf(queryTokens.size, candTokens.size)
                            if (ratio >= 0.5f && overlap > 0) (55 + (ratio * 20).toInt()) else 0
                        } else 0
                    }
                }
                if (score > appScore) appScore = score
            }
            if (appScore > bestScore) {
                bestScore = appScore
                bestApp = app
            }
        }
        return if (bestScore >= 65) bestApp else null
    }

    private fun appCandidateNames(app: AppItem): List<String> = buildList {
        add(normalize(app.displayLabel))
        add(normalize(app.originalLabel))
        appAliases[app.packageName]?.forEach { add(normalize(it)) }
    }.filter { it.isNotBlank() }.distinct()

    private fun extractOriginalQueryForOnTarget(raw: String): String {
        val withoutTarget = raw.replace(originalTargetSuffixRegex, "").trim()
        return stripLeadingSearchPrefix(withoutTarget)
    }

    private fun extractOriginalAfterKeyword(raw: String, keywords: List<String>): String {
        val lower = raw.lowercase(Locale.ROOT)
        for (kw in keywords) {
            val idx = lower.indexOf(" $kw ")
            if (idx >= 0) {
                return raw.substring(idx + kw.length + 2).trim()
            }
        }
        return ""
    }

    private fun stripLeadingSearchPrefix(raw: String): String {
        var result = raw.trim()
        val prefixes = listOf(
            "tìm kiếm ", "tim kiem ", "tìm ", "tim ",
            "search for ", "search ", "tra cứu ", "tra cuu ",
            "xem ", "nghe ", "play ",
        )
        val lower = result.lowercase(Locale.ROOT)
        for (p in prefixes) {
            if (lower.startsWith(p)) {
                result = result.substring(p.length).trim()
                break
            }
        }
        return result
    }

    private fun stripTrailingNoise(norm: String): String {
        var out = norm
        for (suffix in trailingNoise) {
            if (out.endsWith(suffix) && out.length > suffix.length + 1) {
                out = out.removeSuffix(suffix).trim()
            }
        }
        return out
    }

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed
            .replace(combiningMarksRegex, "")
            .replace('đ', 'd')
            .replace(nonAlphaNumRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }
}
