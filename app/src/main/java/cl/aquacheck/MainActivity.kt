package cl.aquacheck

// ARCHIVO: Punto de entrada: crea la Activity, aplica el tema y muestra la navegación.

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.aquacheck.navigation.AppNavigation
import cl.aquacheck.ui.theme.AquaCheckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // La app es siempre clara (fondo blanco): los íconos de las barras del sistema deben ser oscuros
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x1A, 0, 0, 0))
        )
        setContent {
            AquaCheckTheme {
                AppNavigation()
            }
        }
    }
}
