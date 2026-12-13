package io.github.p5rrecomp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.pow

class UiAuditTests {

    private fun luminance(c: Color): Double {
        fun lin(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }

    private fun contrast(fg: Color, bg: Color): Double {
        val l1 = maxOf(luminance(fg), luminance(bg))
        val l2 = minOf(luminance(fg), luminance(bg))
        return (l1 + 0.05) / (l2 + 0.05)
    }

    @Test
    fun darkThemeMeetsWcagContrast() {
        val s = P5rDarkColorScheme
        val e = DarkExtendedColors
        assertTrue(contrast(s.onSurface, s.surface) >= 4.5)
        assertTrue(contrast(s.onSurface, s.surfaceContainer) >= 4.5)
        assertTrue(contrast(s.onSurfaceVariant, s.surfaceContainer) >= 4.5)
        assertTrue(contrast(e.disabledText, s.surfaceContainerHigh) >= 4.5)
        assertTrue(contrast(e.onVividPrimary, e.vividPrimary) >= 4.5)
        assertTrue(contrast(e.readyFg, e.readyBg) >= 4.5)
        assertTrue(contrast(e.infoFg, e.infoBg) >= 4.5)
        assertTrue(contrast(e.warnFg, e.warnBg) >= 4.5)
        assertTrue(contrast(s.outlineVariant, s.surfaceContainer) >= 3.0)
        assertTrue(contrast(s.outline, s.surfaceContainerHigh) >= 3.0)
        assertTrue(contrast(e.progressAccent, s.surfaceContainerHighest) >= 3.0)
    }

    @Test
    fun lightThemeMeetsWcagContrast() {
        val s = P5rLightColorScheme
        val e = LightExtendedColors
        assertTrue(contrast(s.onSurface, s.surface) >= 4.5)
        assertTrue(contrast(s.onSurface, s.surfaceContainer) >= 4.5)
        assertTrue(contrast(s.onSurfaceVariant, s.surfaceContainer) >= 4.5)
        assertTrue(contrast(e.disabledText, s.surfaceContainerHigh) >= 4.5)
        assertTrue(contrast(s.primary, s.surfaceContainer) >= 4.5)
        assertTrue(contrast(e.onVividPrimary, e.vividPrimary) >= 4.5)
        assertTrue(contrast(s.onPrimaryContainer, s.primaryContainer) >= 4.5)
        assertTrue(contrast(s.onSecondaryContainer, s.secondaryContainer) >= 4.5)
        assertTrue(contrast(e.readyFg, e.readyBg) >= 4.5)
        assertTrue(contrast(e.infoFg, e.infoBg) >= 4.5)
        assertTrue(contrast(e.warnFg, e.warnBg) >= 4.5)
        assertTrue(contrast(s.outlineVariant, s.surfaceContainer) >= 3.0)
        assertTrue(contrast(s.outline, s.surfaceContainerHigh) >= 3.0)
        assertTrue(contrast(e.progressAccent, s.surfaceContainerHighest) >= 3.0)
    }

    @Test
    fun langTracksDynamicLocaleAndHasNoEmDashes() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("en", Lang.device())
            assertEquals("OK", Lang.t("Aceptar", "OK"))

            Locale.setDefault(Locale("es", "ES"))
            assertEquals("es", Lang.device())
            assertEquals("Aceptar", Lang.t("Aceptar", "OK"))

            Locale.setDefault(Locale.JAPAN)
            assertEquals("ja", Lang.device())
            assertEquals("スティック", Lang.t("Palanca", "Stick"))
        } finally {
            Locale.setDefault(prev)
        }

        for ((en, translations) in Lang.allEntries()) {
            assertEquals("Column count mismatch for $en", Lang.columnCount(), translations.size)
            assertFalse("Em dash found in $en", en.contains('\u2014'))
            for (tr in translations) {
                assertFalse("Em dash found in translation of $en", tr.contains('\u2014'))
            }
        }
    }

    @Test
    fun touchLayoutCodecSupportsFreeIndividualPositioningAndSizing() {
        // Free move moves ONLY the selected button, never snapping A/B/X/Y or D-pad together.
        assertEquals(listOf(0), TouchLayoutCodec.indicesToMove(0, linkClusters = false))
        assertEquals(listOf(10), TouchLayoutCodec.indicesToMove(10, linkClusters = false))
        // Optional link mode groups ABXY or D-pad when toggled on.
        assertEquals(listOf(0, 1, 2, 3), TouchLayoutCodec.indicesToMove(0, linkClusters = true))
        assertEquals(listOf(10, 11, 12, 13), TouchLayoutCodec.indicesToMove(10, linkClusters = true))

        // Arbitrary un-snapped coordinates and custom per-button radii round-trip within runtime bounds.
        val pos = TouchLayoutCodec.defaults(false)
        pos[0] = floatArrayOf(0.8317f, 0.5923f, 0.0912f) // A moved freely & enlarged
        pos[10] = floatArrayOf(0.2149f, 0.2731f, 0.0365f) // UP moved freely & shrunk
        val serialized = TouchLayoutCodec.serialize(pos)

        val restored = TouchLayoutCodec.defaults(false)
        TouchLayoutCodec.parse(serialized, restored)
        assertEquals(0.8317f, restored[0][0], 0.0005f)
        assertEquals(0.5923f, restored[0][1], 0.0005f)
        assertEquals(0.0912f, restored[0][2], 0.0005f)
        assertEquals(0.2149f, restored[10][0], 0.0005f)
        assertEquals(0.2731f, restored[10][1], 0.0005f)
        assertEquals(0.0365f, restored[10][2], 0.0005f)

        // Verify all serialized radii satisfy runtime/src/touch_layout.cpp (0.01 < r < 0.30).
        for (entry in restored) {
            assertTrue(entry[0] in 0f..1f)
            assertTrue(entry[1] in 0f..1f)
            assertTrue(entry[2] > 0.01f && entry[2] < 0.30f)
        }

        // Verify sizeScale-safe max radius & relative % helper.
        assertEquals(100, TouchLayoutCodec.sizePercent(0, TouchLayoutCodec.DEFAULTS[0][2]))
        val maxAt125 = TouchLayoutCodec.maxRadiusFor(0, 1.25f)
        assertTrue(maxAt125 * 1.25f <= TouchLayoutCodec.MAX_VISUAL_RADIUS + 0.001f)

        // Verify hit-testing prioritizes currently selected control when separating overlapped buttons.
        val overlapped = TouchLayoutCodec.defaults(false)
        overlapped[0] = floatArrayOf(0.50f, 0.50f, 0.068f) // A
        overlapped[1] = floatArrayOf(0.50f, 0.50f, 0.068f) // B right on top of A
        assertEquals(1, TouchLayoutCodec.hitControl(500f, 500f, 1000f, 1000f, overlapped, 1f, preferredIndex = 1))
        assertEquals(0, TouchLayoutCodec.hitControl(500f, 500f, 1000f, 1000f, overlapped, 1f, preferredIndex = 0))

        // Verify overlap outline contrast >= 3:1 in both themes (onPrimaryContainer on primaryContainer).
        assertTrue(contrast(P5rDarkColorScheme.onPrimaryContainer, P5rDarkColorScheme.primaryContainer) >= 3.0)
        assertTrue(contrast(P5rLightColorScheme.onPrimaryContainer, P5rLightColorScheme.primaryContainer) >= 3.0)
    }
}
