package git.imnathanzero.royalerecomp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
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
    fun langIsEnglishOnlyAndFormatsCleanly() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("en", Lang.device())
            assertEquals("Game ready: P5R", Lang.f("Game ready: %s", "P5R"))

            Locale.setDefault(Locale("es", "ES"))
            assertEquals("en", Lang.device())

            Locale.setDefault(Locale.JAPAN)
            assertEquals("en", Lang.device())
        } finally {
            Locale.setDefault(prev)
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

    @Test
    fun modManagerScansAemulusLooseModsTogglesAndReordersPriority() {
        val tempRoot = Files.createTempDirectory("royalerecomp_mods_test").toFile()
        try {
            val modsRoot = File(tempRoot, "mods")
            // 1. Aemulus Package.xml loose-file mod
            val modA = File(modsRoot, "JokerOutfit")
            File(modA, "MODEL/CHARACTER/0001").mkdirs()
            File(modA, "Package.xml").writeText(
                "<Metadata><Name>Joker Trenchcoat</Name><Author>Velvet</Author><Version>1.2</Version></Metadata>"
            )
            File(modA, "MODEL/CHARACTER/0001/C0001.GMD").writeText("gmd_data")

            // 2. Reloaded-II P5REssentials/CPK + ExeFS patch mod
            val modB = File(modsRoot, "60FpsTweaks")
            File(modB, "P5REssentials/CPK/Tweaks/INIT").mkdirs()
            File(modB, "exefs").mkdirs()
            File(modB, "ModConfig.json").writeText(
                """{"ModName":"UI & Battle Tweaks","ModAuthor":"Phantom","ModVersion":"0.9"}"""
            )
            File(modB, "P5REssentials/CPK/Tweaks/INIT/DAT.PAK").writeText("pak_data")
            File(modB, "exefs/708BCACA873EA32B.pchtxt").writeText("@nsobid-708BCACA873EA32B\n")

            // 3. Legacy underscore-disabled mod
            val modC = File(modsRoot, "_OldMod")
            File(modC, "EN/MSG").mkdirs()
            File(modC, "EN/MSG/M01.BMD").writeText("bmd_data")

            // Simulate C++ runtime .loaded.tsv report
            File(modsRoot, ".loaded.tsv").writeText(
                "timestamp=1000\ttotal=3\tenabled=2\tcpk_overrides=2\texefs_applied=1\n" +
                    "JokerOutfit\t1\t1\t0\t0\n" +
                    "60FpsTweaks\t1\t1\t0\t1\n" +
                    "_OldMod\t0\t1\t0\t0\n"
            )

            val snap1 = ModManager.scan(tempRoot)
            assertEquals(3, snap1.mods.size)
            assertNotNull(snap1.lastRun)
            assertEquals(2, snap1.lastRun!!.enabledModsCount)

            val itemB = snap1.mods.first { it.id == "60FpsTweaks" }
            assertEquals("UI & Battle Tweaks", itemB.displayName)
            assertEquals("Phantom", itemB.author)
            assertEquals(1, itemB.looseCpkFiles)
            assertEquals(1, itemB.exefsPatches)
            assertTrue(itemB.enabled)
            assertTrue(itemB.verifiedLoadedLastRun)

            val itemC = snap1.mods.first { it.id == "_OldMod" }
            assertFalse(itemC.enabled)

            // Disable 60FpsTweaks, enable _OldMod, and move _OldMod to priority #1
            var updated = ModManager.setEnabled(snap1.mods, "60FpsTweaks", false)
            updated = ModManager.setEnabled(updated, "_OldMod", true)
            val oldIdx = updated.indexOfFirst { it.id == "_OldMod" }
            while (updated.first().id != "_OldMod") {
                val cur = updated.indexOfFirst { it.id == "_OldMod" }
                updated = ModManager.movePriority(updated, cur, -1)
            }
            assertTrue(oldIdx >= 0)
            assertTrue(ModManager.writeManifest(updated, tempRoot))

            // Reload from disk and verify exact order & enabled flags match mods.txt
            val snap2 = ModManager.scan(tempRoot)
            assertEquals("_OldMod", snap2.mods[0].id)
            assertTrue(snap2.mods[0].enabled)
            assertFalse(snap2.mods.first { it.id == "60FpsTweaks" }.enabled)

            // Test ZIP mod import (with single top-level wrapper folder)
            val zipBytes = ByteArrayOutputStream().also { bos ->
                ZipOutputStream(bos).use { zos ->
                    zos.putNextEntry(ZipEntry("CustomMusicMod/Package.xml"))
                    zos.write("<Metadata><Name>Custom BGM</Name></Metadata>".toByteArray())
                    zos.closeEntry()
                    zos.putNextEntry(ZipEntry("CustomMusicMod/SOUND/BGM/B01.ACB"))
                    zos.write("acb_bytes".toByteArray())
                    zos.closeEntry()
                }
            }.toByteArray()

            val importedFolder = ModManager.importZip(
                inputFn = { ByteArrayInputStream(zipBytes) },
                zipDisplayName = "CustomMusicMod.zip",
                dataRoot = tempRoot
            )
            assertEquals("CustomMusicMod", importedFolder)
            val snap3 = ModManager.scan(tempRoot)
            val bgmMod = snap3.mods.first { it.id == "CustomMusicMod" }
            assertEquals("Custom BGM", bgmMod.displayName)
            assertEquals(1, bgmMod.looseCpkFiles)

            // Test Aemulus Switch output ZIP (p5r/bind/ + p5r/mods.cpk) preserves p5r/ structure
            val p5rZipBytes = ByteArrayOutputStream().also { bos ->
                ZipOutputStream(bos).use { zos ->
                    zos.putNextEntry(ZipEntry("p5r/bind/MODEL/CHARACTER/C01.GMD"))
                    zos.write("gmd".toByteArray())
                    zos.closeEntry()
                    zos.putNextEntry(ZipEntry("p5r/mods.cpk"))
                    zos.write("CPK ".toByteArray())
                    zos.closeEntry()
                }
            }.toByteArray()
            val p5rImported = ModManager.importZip(
                inputFn = { ByteArrayInputStream(p5rZipBytes) },
                zipDisplayName = "AemulusSwitchOutput.zip",
                dataRoot = tempRoot
            )
            assertEquals("AemulusSwitchOutput", p5rImported)
            val snap4 = ModManager.scan(tempRoot)
            val swMod = snap4.mods.first { it.id == "AemulusSwitchOutput" }
            assertEquals(2, swMod.looseCpkFiles)

            // Conflict detection: two enabled mods touching the same CPK path flag conflictCount = 1
            val modX = File(tempRoot, "mods/ConflictA/FIELD/DATA")
            val modY = File(tempRoot, "mods/ConflictB/FIELD/DATA")
            modX.mkdirs()
            modY.mkdirs()
            File(modX, "TEST_CONFLICT.BIN").writeBytes(byteArrayOf(1, 2))
            File(modY, "TEST_CONFLICT.BIN").writeBytes(byteArrayOf(3, 4))
            val snap5 = ModManager.scan(tempRoot)
            assertEquals(1, snap5.mods.first { it.id == "ConflictA" }.conflictCount)
            assertEquals(1, snap5.mods.first { it.id == "ConflictB" }.conflictCount)
            val disabledB = ModManager.setEnabled(snap5.mods, "ConflictB", false)
            assertTrue(ModManager.writeManifest(disabledB, tempRoot))
            val snap6 = ModManager.scan(tempRoot)
            assertEquals(0, snap6.mods.first { it.id == "ConflictA" }.conflictCount)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun otaVersionComparison() {
        assertTrue(OtaUpdater.isNewerVersion("v0.6.2", "0.6.1"))
        assertTrue(OtaUpdater.isNewerVersion("v0.7.0", "0.6.1"))
        assertTrue(OtaUpdater.isNewerVersion("1.0.0", "0.6.1"))
        assertTrue(OtaUpdater.isNewerVersion("v0.6.1.1", "0.6.1"))
        assertFalse(OtaUpdater.isNewerVersion("v0.6.1", "0.6.1"))
        assertFalse(OtaUpdater.isNewerVersion("v0.6.0", "0.6.1"))
        assertFalse(OtaUpdater.isNewerVersion("v0.5.9", "0.6.1"))
    }
}
