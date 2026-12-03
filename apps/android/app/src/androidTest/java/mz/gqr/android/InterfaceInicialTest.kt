package mz.gqr.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class InterfaceInicialTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun apresentaIdentidade() {
        compose.onNodeWithText("Gen QR").assertIsDisplayed()
        compose.onNodeWithText("Cria o teu código QR").assertIsDisplayed()
        listOf("Início", "Modelos", "Criar", "Histórico", "Perfil").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Início").assertIsSelected()
    }

    @Test
    fun abreEditorEConservaTipo() {
        compose.onNodeWithText("Wi-Fi").performClick()
        compose.onNodeWithText("Criar").assertIsSelected()
        compose.onNodeWithText("Nome da rede Wi-Fi").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Mostrar palavra-passe").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Ocultar palavra-passe").assertIsDisplayed()
        compose.onNodeWithContentDescription("Ocultar palavra-passe").performClick()
        compose.onNodeWithText("Início").performClick()
        compose.onNodeWithText("Criar").performClick()
        compose.onNodeWithText("Nome da rede Wi-Fi").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun navegaEntreCincoDestinos() {
        listOf("templates", "create", "history", "profile", "home").forEach { route ->
            compose.onNodeWithTag("nav-$route").performClick()
            compose.onNodeWithTag("nav-$route").assertIsSelected()
        }
    }

    @Test
    fun alternaTemaNoCabecalho() {
        val claro = compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Activar tema escuro"))
        val wasLight = claro.fetchSemanticsNodes().isNotEmpty()
        val initial = if (wasLight) "Activar tema escuro" else "Activar tema claro"
        val opposite = if (wasLight) "Activar tema claro" else "Activar tema escuro"
        compose.onNodeWithContentDescription(initial).performClick()
        compose.onNodeWithContentDescription(opposite).assertIsDisplayed()
        compose.onNodeWithContentDescription(opposite).performClick()
    }
}
