package com.radi0dud3.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreen_showsBrandHeader() {
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText("RADI0", substring = true)
                .or(hasText("radi0", substring = true)),
        ).assertExists()
    }

    @Test
    fun settingsScreen_cyclesTheme() {
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription("Настройки")).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Change theme").assertIsDisplayed()

        val labels = listOf("New Retro", "Norton Commander", "Terminal")
        fun currentLabel(): String = labels.first { label ->
            composeRule.onAllNodes(hasText("current: $label", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        val before = currentLabel()
        composeRule.onNode(hasContentDescription("Сменить тему", substring = true)).performClick()
        composeRule.waitForIdle()
        val after = currentLabel()
        assert(before != after) { "theme should cycle, was still $before" }
    }
}

