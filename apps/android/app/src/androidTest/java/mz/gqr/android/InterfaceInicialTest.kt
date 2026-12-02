package mz.gqr.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class InterfaceInicialTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun apresentaIdentidade() {
        compose.onNodeWithText("Gen QR").assertIsDisplayed()
    }
}
