package mz.gqr.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithText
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
    fun cancelarMapaPreservaCoordenadas() {
        compose.onNodeWithTag("nav-create").performClick()
        compose.onNodeWithText("Localização").performScrollTo().performClick()
        compose.onNodeWithText("Latitude").performScrollTo().performTextInput("-25.9")
        compose.onNodeWithText("Longitude").performScrollTo().performTextInput("32.6")
        compose.onNodeWithText("Seleccionar no mapa").performScrollTo().performClick()
        compose.onNodeWithText("Cancelar").assertIsDisplayed().performClick()
        compose.onNodeWithText("-25.9").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("32.6").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cancelarCorPreservaHex() {
        compose.onNodeWithTag("nav-create").performClick()
        compose.onNodeWithText("Personalizar QR").performScrollTo().performClick()
        compose.onAllNodesWithText("Seleccionar cor")[0].performScrollTo().performClick()
        compose.onNodeWithContentDescription("Cor #6D28D9").performScrollTo().performClick()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("#000000").performScrollTo().assertIsDisplayed()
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
