package com.example

import com.example.model.AppItem
import com.example.ui.components.AppIcons
import com.example.util.LocalImageLoader
import com.example.util.VietnameseLunarCalendar
import com.example.util.VoiceCommand
import com.example.util.VoiceCommandRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizationUnitTest {

    @Test
    fun allAppIconsParseCleanly() {
        assertEquals(27, AppIcons.allIcons.size)
        for ((name, icon) in AppIcons.allIcons) {
            assertTrue("Expected non-empty icon name", name.isNotBlank())
            assertEquals("Expected 24f viewport width for $name", 24f, icon.viewportWidth)
            assertEquals("Expected 24f viewport height for $name", 24f, icon.viewportHeight)
            assertTrue("Expected vector nodes for $name", icon.root.size > 0)
        }
    }

    @Test
    fun inSampleSizeDownsamplesLargeImages() {
        assertEquals(1, LocalImageLoader.calculateInSampleSize(1280, 720, 1280, 720))
        assertEquals(1, LocalImageLoader.calculateInSampleSize(1920, 1080, 1280, 720))
        assertEquals(2, LocalImageLoader.calculateInSampleSize(4000, 3000, 1280, 720))
        assertEquals(16, LocalImageLoader.calculateInSampleSize(4096, 4096, 256, 256))
    }

    @Test
    fun lunarCalendarConvertsTet2025() {
        val lunar = VietnameseLunarCalendar.convertSolarToLunar(29, 1, 2025)
        assertEquals(1, lunar.day)
        assertEquals(1, lunar.month)
        assertEquals(2025, lunar.year)
        assertEquals("Ất Tỵ", lunar.yearCanChi)
    }

    @Test
    fun voiceCommandRouterHandlesVietnameseAndEnglish() {
        val yt = AppItem(
            packageName = "com.google.android.youtube.tv",
            activityName = "MainActivity",
            originalLabel = "YouTube",
            displayLabel = "YouTube",
            isSystemApp = false,
            isTvLeanback = true,
            iconBitmap = null,
            dominantColorArgb = 0xFFFF0000L,
        )
        val openYt = VoiceCommandRouter.resolve("Mở YouTube giúp tôi", listOf(yt))
        assertTrue(openYt is VoiceCommand.OpenApp && openYt.app.packageName == yt.packageName)

        val searchYt = VoiceCommandRouter.resolve("Mở YouTube tìm nhạc vàng", listOf(yt))
        assertTrue(searchYt is VoiceCommand.SearchYouTube && searchYt.query.contains("nhạc vàng", ignoreCase = true))

        val cleanRam = VoiceCommandRouter.resolve("dọn ram", listOf(yt))
        assertEquals(VoiceCommand.CleanMemory, cleanRam)

        assertEquals("don ram", VoiceCommandRouter.normalize("Dọn RAM!"))
    }
}
