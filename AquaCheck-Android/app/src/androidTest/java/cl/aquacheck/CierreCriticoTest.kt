package cl.aquacheck
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import cl.aquacheck.model.*
import cl.aquacheck.ui.components.CierreFaena
import cl.aquacheck.ui.theme.AquaCheckTheme
import cl.aquacheck.util.Reglas
import org.junit.Rule
import org.junit.Test

class CierreCriticoTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun incumplimientoCriticoBloqueaCierre() {
        compose.setContent {
            AquaCheckTheme {
                var estado by remember { mutableStateOf(EstadoItem.CUMPLE) }
                val item = ItemChequeo(preChequeoId = 1, categoria = "Equipo", nombre = "Compresor operativo",
                    critico = true, estado = estado)
                Column {
                    Text("Compresor operativo")
                    TextButton(onClick = { estado = EstadoItem.NO_CUMPLE }) { Text("No cumple") }
                    CierreFaena(Reglas.calcularResultado(listOf(item), NivelSalud.OK), true, {})
                }
            }
        }
        compose.onNodeWithText("Solicitar cierre").assertIsEnabled()
        compose.onNodeWithText("No cumple").performClick()
        compose.onNodeWithText("Cierre bloqueado: requiere revisión").assertIsDisplayed()
        compose.onNodeWithText("Solicitar cierre").assertIsNotEnabled()
    }
}
