package com.pracely.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Test

/** Status colors are used as text, so they need WCAG AA contrast (4.5:1) wherever they land. */
class StatusColorContrastTest {

    @Test
    fun lightStatusText_isReadableOnCardsAndChips() {
        assertEquals(emptyList<String>(), unreadable(LightStatusColors, card = Color(0xFFE8E8E8)))
    }

    @Test
    fun darkStatusText_isReadableOnCardsAndChips() {
        assertEquals(emptyList<String>(), unreadable(DarkStatusColors, card = Color(0xFF2B2B2B)))
    }

    @Test
    fun everythingWrittenOnTheBoard_isReadable() {
        val unreadable = mapOf("light" to LightBoardColors, "dark" to DarkBoardColors).flatMap { (theme, board) ->
            (board.status.named() + ("ink" to board.ink) + ("quiet" to board.quiet)).mapNotNull { (name, color) ->
                val ratio = contrast(color, board.surface)
                if (ratio < MIN_CONTRAST) "$name on the $theme board: %.2f".format(ratio) else null
            }
        }
        assertEquals(emptyList<String>(), unreadable)
    }

    /**
     * [card] is surfaceContainerHigh in gray: wallpaper colors change its hue but keep its
     * tone. Chips tint that card with up to 18% of the status color.
     */
    private fun unreadable(colors: StatusColors, card: Color): List<String> =
        colors.named().flatMap { (name, color) ->
            val chip = color.copy(alpha = 0.18f).compositeOver(card)
            listOf("card" to card, "chip" to chip).mapNotNull { (place, background) ->
                val ratio = contrast(color, background)
                if (ratio < MIN_CONTRAST) "$name on $place: %.2f".format(ratio) else null
            }
        }

    private fun StatusColors.named() = listOf(
        "created" to created,
        "transit" to transit,
        "outForDelivery" to outForDelivery,
        "delivered" to delivered,
        "delayed" to delayed,
        "failed" to failed,
        "exception" to exception,
        "returned" to returned,
        "unknown" to unknown,
        "archived" to archived,
    )

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private companion object {
        const val MIN_CONTRAST = 4.5f
    }
}
