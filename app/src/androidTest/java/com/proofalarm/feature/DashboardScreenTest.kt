package com.proofalarm.feature

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.proofalarm.feature.dashboard.DashboardScreen
import com.proofalarm.feature.dashboard.DashboardUiState
import com.proofalarm.feature.theme.ProofAlarmTheme
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyDashboardExplainsHowToStart() {
        compose.setContent {
            ProofAlarmTheme(darkTheme = true) {
                DashboardScreen(DashboardUiState(isLoading = false), onQuickAdd = {})
            }
        }
        compose.onNodeWithText("Today's routine").assertIsDisplayed()
        compose.onNodeWithText("Nothing scheduled yet").assertIsDisplayed()
        compose.onNodeWithText("Quick add alarm").assertIsDisplayed()
    }
}
