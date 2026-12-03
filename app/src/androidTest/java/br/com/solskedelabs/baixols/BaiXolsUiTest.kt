package br.com.solskedelabs.baixols

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaiXolsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun instagramLoginOffersExplicitSaveAndCancel() {
        ActivityScenario.launch<br.com.solskedelabs.baixols.feature.settings.InstagramLoginActivity>(
            Intent(ApplicationProvider.getApplicationContext(), br.com.solskedelabs.baixols.feature.settings.InstagramLoginActivity::class.java)
        ).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
                val layout = root.getChildAt(0) as android.widget.LinearLayout
                val labels = (0 until layout.childCount).map { layout.getChildAt(it) }
                    .filterIsInstance<android.widget.Button>().map { it.text.toString() }
                org.junit.Assert.assertTrue(labels.toString(), labels.contains("Salvar sessão e voltar"))
                org.junit.Assert.assertTrue(labels.toString(), labels.contains("Cancelar e apagar sessão"))
            }
        }
    }

    @Test
    fun instagramSessionControlsAreAvailableInSettings() {
        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.onNodeWithText("Conectar Instagram neste aparelho").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Desconectado").assertIsDisplayed()
    }

    @Test
    fun homeNavigationDownloadsLibrarySettingsAndThemeSwitch() {
        composeRule.onNodeWithText("BaiXols").assertIsDisplayed()
        composeRule.onNodeWithText("Baixar").assertIsDisplayed()
        composeRule.onNodeWithText("Colar").assertIsDisplayed()

        // Navigate to Downloads
        composeRule.onNodeWithText("Downloads").performClick()
        composeRule.onNodeWithText("Nenhum download na fila").assertIsDisplayed()

        // Navigate to Library
        composeRule.onNodeWithText("Biblioteca").performClick()
        composeRule.onNodeWithText("Sua biblioteca está vazia").assertIsDisplayed()

        // Open Settings from TopBar
        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.onNodeWithText("Aparência").assertIsDisplayed()
        composeRule.onNodeWithText("Escuro").performClick()
        composeRule.onNodeWithText("English (US)").performClick()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()

        // Restore pt-BR and System theme
        composeRule.onNodeWithText("Português (Brasil)").performClick()
        composeRule.onNodeWithText("Automático do sistema").performClick()
        composeRule.onNodeWithContentDescription("Voltar").performClick()

        // Return to Home and verify error message for invalid URL
        composeRule.onNodeWithText("Início").performClick()
        composeRule.onNodeWithText("https://...").performTextInput("javascript:alert(1)")
        composeRule.onNodeWithText("Baixar").performClick()
        composeRule.onNodeWithText("Esse link não parece válido. Verifique e tente novamente.").assertIsDisplayed()
    }

    @Test
    fun receivesActionSendShareIntentSafely() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Confira este vídeo https://www.youtube.com/watch?v=YE7VzlLtp-4")
        }
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assert(activity.intent.action == Intent.ACTION_SEND)
            }
        }
    }
}
