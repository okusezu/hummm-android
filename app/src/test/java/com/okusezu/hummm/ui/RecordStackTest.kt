package com.okusezu.hummm.ui

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.okusezu.hummm.data.Item
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xxhdpi")
class RecordStackTest {
    @get:Rule val rule = createComposeRule()

    private val records = List(3) { Item(Item.Kind.ALBUM, "al$it", "Album $it", "Artist $it") }
    private val indices = mutableListOf<Int>()
    private val opened = mutableListOf<Item>()

    private fun show(list: List<Item>, index: Int, hint: Boolean = false) = rule.setContent {
        HummmTheme { Surface { RecordStack(list, index, { indices += it }, { opened += it }, showHint = hint) } }
    }

    @Test fun tapOpensFrontRecord() {
        show(records, 1)
        rule.onNodeWithText("Album 1").assertExists()
        rule.onNodeWithText("Artist 1 ·").assertExists()
        rule.onNodeWithText("2/3").assertExists()
        rule.onNodeWithTag("front-record").performClick()
        assertEquals(listOf(records[1]), opened)
    }

    @Test fun swipeUpAdvancesAndWraps() {
        show(records, 2)
        rule.onNodeWithTag("front-record").performTouchInput { swipeUp() }
        rule.waitForIdle()
        assertEquals(listOf(0), indices)
    }

    @Test fun swipeDownGoesBack() {
        show(records, 0)
        rule.onNodeWithTag("front-record").performTouchInput { swipeDown() }
        rule.waitForIdle()
        assertEquals(listOf(2), indices)
    }

    @Test fun singleRecordSwipeIsNoOp() {
        show(records.take(1), 0)
        rule.onNodeWithTag("front-record").performTouchInput { swipeUp() }
        rule.waitForIdle()
        assertEquals(emptyList<Int>(), indices)
    }

    @Test fun positionSurvivesLongByline() {
        val long = Item(Item.Kind.PLAYLIST, "pl", "Mix", List(12) { "Artist number $it" }.joinToString(", "))
        show(listOf(long, records[0]), 0)
        rule.onNodeWithText("1/2").assertExists() // its own text, so the byline's ellipsis can't cut it off
    }

    @Test fun flipLegendAlwaysShown() {
        show(records, 0, hint = true)
        rule.onNodeWithText("↑↓ flip records   ←→ next crate").assertExists()
    }

    @Test fun flipLegendStaysAfterHintSeen() {
        show(records, 0, hint = false)
        rule.onNodeWithText("↑↓ flip records   ←→ next crate").assertExists()
    }

    @Test fun crateHeaderShowsNameAndArrowsButNoCount() {
        var moved = 0
        rule.setContent { HummmTheme { Surface { CrateHeader("New releases", page = 1, count = 12, onMove = { moved += it }) } } }
        rule.onNodeWithText("New releases").assertExists()
        rule.onAllNodesWithText("2/12").assertCountEquals(0)
        rule.onNodeWithText("›").performClick()
        rule.onNodeWithText("‹").performClick()
        rule.onNodeWithText("›").performClick()
        assertEquals(1, moved)
    }

    @Test fun crateHeaderHidesArrowsAtTheEnds() {
        rule.setContent { HummmTheme { Surface { CrateHeader("Only one", page = 0, count = 1, onMove = {}) } } }
        rule.onAllNodesWithText("‹").assertCountEquals(0)
        rule.onAllNodesWithText("›").assertCountEquals(0)
    }

    @Test fun emptyCrateShowsNothingToFlip() {
        show(emptyList(), 0)
        rule.onNodeWithText("nothing in this crate").assertExists()
    }
}
