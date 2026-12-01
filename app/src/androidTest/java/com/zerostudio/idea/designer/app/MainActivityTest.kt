package com.zerostudio.idea.designer.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun workspaceDisplaysTheRealRenderEmptyState() {
        composeRule.onNodeWithText("Ruomeng Layout Designer").assertIsDisplayed()
        composeRule.onNodeWithText("等待真实 Layoutlib 渲染结果").assertIsDisplayed()
    }
}
