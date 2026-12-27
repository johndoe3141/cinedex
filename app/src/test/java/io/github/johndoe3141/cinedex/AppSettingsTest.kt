package io.github.johndoe3141.cinedex

import io.github.johndoe3141.cinedex.data.AppSettings
import io.github.johndoe3141.cinedex.data.TmdbConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for AppSettings locale resolution and TmdbConfig image URL builders.
 */
class AppSettingsTest {

    @Test
    fun appSettings_explicitOverridesTakePrecedence() {
        val settings = AppSettings(
            languageOverride = "ja-JP",
            regionOverride = "CA",
            includeAdult = true
        )

        assertEquals("ja-JP", settings.resolvedLanguage)
        assertEquals("CA", settings.resolvedRegion)
        assertTrue(settings.includeAdult)
    }

    @Test
    fun appSettings_blankOverridesFallBackToDetectedLocale() {
        val settings = AppSettings(
            languageOverride = "",
            regionOverride = ""
        )

        assertTrue(settings.resolvedLanguage.isNotBlank())
        assertEquals(2, settings.resolvedRegion.length)
        assertTrue(settings.languageDisplayLabel.startsWith("System Default"))
        assertTrue(settings.regionDisplayLabel.startsWith("System Default"))
    }

    @Test
    fun tmdbConfig_imageUrlHelpersHandleNullAndBlankSafely() {
        assertNull(TmdbConfig.posterUrl(null))
        assertNull(TmdbConfig.posterUrl("   "))
        assertNull(TmdbConfig.logoUrl(""))

        assertEquals(
            "https://image.tmdb.org/t/p/w342/abc.jpg",
            TmdbConfig.posterUrl("/abc.jpg")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w92/logo.png",
            TmdbConfig.logoUrl("/logo.png")
        )
    }
}
