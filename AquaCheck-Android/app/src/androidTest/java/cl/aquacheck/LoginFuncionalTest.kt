package cl.aquacheck

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import cl.aquacheck.ui.auth.LoginScreen
import cl.aquacheck.ui.theme.AquaCheckTheme
import cl.aquacheck.viewmodel.SesionViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
/**
* Test funcional instrumentado: ejecuta la pantalla real de login en Android
* y valida el recorrido del usuario hasta iniciar sesión.
*/
class LoginFuncionalTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun loginCorrecto_muestraBienvenidaYPermiteIngresar() {
        val sesionVm = SesionViewModel({
            usuario, _ -> cl.aquacheck.model.Usuario("Supervisor", usuario, "", cl.aquacheck.model.Rol.SUPERVISOR)
            }, {})

        composeRule.setContent {
            AquaCheckTheme {
                LoginScreen(sesionVm = sesionVm, onIngreso = {})
            }
        }

        composeRule.onNodeWithText("Bienvenido").assertIsDisplayed()
        composeRule.onNodeWithText("Usuario").performTextInput("supervisor")
        composeRule.onNodeWithText("Contraseña").performTextInput("1234")
        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.waitUntil(5000) { sesionVm.uiState.value.usuario != null }
        composeRule.runOnIdle {
            check(sesionVm.uiState.value.usuario?.usuario == "supervisor") {
                "El login funcional no inició sesión correctamente"
            }
        }
    }

    @Test
    fun loginVacio_muestraErroresDeCampos() {
        val sesionVm = SesionViewModel({
            usuario, _ -> cl.aquacheck.model.Usuario("Supervisor", usuario, "", cl.aquacheck.model.Rol.SUPERVISOR)
            }, {})

        composeRule.setContent {
            AquaCheckTheme {
                LoginScreen(sesionVm = sesionVm, onIngreso = {})
            }
        }

        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.onNodeWithText("Ingresa tu usuario").assertIsDisplayed()
        composeRule.onNodeWithText("Ingresa tu contraseña").assertIsDisplayed()
    }
}
