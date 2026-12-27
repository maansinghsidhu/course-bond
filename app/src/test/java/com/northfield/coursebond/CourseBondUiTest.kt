package com.northfield.coursebond

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-mdpi")
class CourseBondUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStartRendersStudioCanvasAndNavigatesAllTabs() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("course_elevation_canvas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("course_elevation_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("haptic_course_ruler").assertIsDisplayed()
        composeRule.onNodeWithTag("kpi_total_units").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_ruler_course_up").performClick()

        composeRule.onNodeWithTag("nav_SCHEDULE").performClick()
        composeRule.onNodeWithTag("val_schedule_units").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_INSPECTOR").performClick()
        composeRule.onNodeWithTag("btn_unlock_inspector_pro").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_PROJECTS").performClick()
        composeRule.onNodeWithTag("btn_new_wall").assertIsDisplayed()
    }

    @Test
    fun openingDialogAndDebugProPreviewUnlockFlow() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_add_opening").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_add_opening").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_opening_label").performTextReplacement("Bay Door")
        composeRule.onNodeWithTag("btn_save_opening").performClick()

        composeRule.onNodeWithTag("btn_header_tier_pill").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_buy_yearly").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_buy_yearly").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_close_paywall").performClick()

        composeRule.onNodeWithTag("nav_PROJECTS").performClick()
        composeRule.onNodeWithTag("switch_debug_pro_preview").performScrollTo().performClick()

        composeRule.onNodeWithTag("nav_INSPECTOR").performClick()
        composeRule.onNodeWithTag("btn_assess_sample_wall").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("card_latest_assessment").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("card_latest_assessment").assertIsDisplayed()
    }
}
