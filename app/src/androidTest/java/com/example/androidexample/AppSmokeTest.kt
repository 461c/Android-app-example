package com.example.androidexample

import android.util.Log
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun saveTaskAndBindService() {
        compose.onNodeWithContentDescription("新建待办").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("模拟器测试待办")
        compose.onNodeWithText("保存").performClick()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("模拟器测试待办").fetchSemanticsNodes().isNotEmpty()
        }
        // Let the save snackbar finish so that a real tap is not covered on small screens.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("已保存").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("已保存").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("组件").performClick()
        compose.onNodeWithText("绑定服务").performScrollTo().performClick()
        try {
            compose.waitUntil(timeoutMillis = 10_000) {
                compose.onAllNodesWithText("已连接，计数：0").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (error: Throwable) {
            Log.e("ExampleSmoke", compose.onRoot(useUnmergedTree = true).printToString())
            throw error
        }
        compose.onNodeWithText("计数 +1").performClick()
        compose.onNodeWithText("已连接，计数：1").assertExists()
    }
}
