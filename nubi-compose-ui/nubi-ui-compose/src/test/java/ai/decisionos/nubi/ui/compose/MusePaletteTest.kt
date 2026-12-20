package ai.decisionos.nubi.ui.compose

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusePaletteTest {
    @Test fun systemModesHaveDistinctOpaqueCanvases() {
        assertEquals(Color.White, MusePalette(false).Canvas)
        assertEquals(Color.Black, MusePalette(true).Canvas)
    }

    @Test fun composerAndMessageTextRemainReadable() {
        for (dark in listOf(false, true)) {
            val p = MusePalette(dark)
            for (surface in listOf(p.Canvas, p.Surface, p.Input, p.AssistantBubble, p.SurfaceElevated)) {
                for (ink in listOf(p.TextPrimary, p.TextSecondary, p.Link)) {
                    assertContrast(ink, surface)
                }
            }
        }
    }

    @Test fun whiteModeKeepsWhiteLabelsOnBlueReadable() {
        val p = MusePalette(false)
        assertContrast(Color.White, p.UserBubbleBlue)
        assertContrast(Color.White, p.AccentBlue)
    }

    private fun assertContrast(ink: Color, surface: Color) {
        val a = ink.luminance()
        val b = surface.luminance()
        val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
        assertTrue("Contrast $ratio for $ink on $surface", ratio >= 4.5f)
    }
}
