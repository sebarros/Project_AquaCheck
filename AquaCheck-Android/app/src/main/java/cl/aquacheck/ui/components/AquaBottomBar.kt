package cl.aquacheck.ui.components

// ARCHIVO: Barra inferior flotante: Inicio y Cuenta a los lados y, al centro, la acción principal según el rol.

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cl.aquacheck.model.Rol
import cl.aquacheck.ui.theme.AzulMarino
import cl.aquacheck.ui.theme.AzulSuave

/** Las dos secciones fijas de la barra. El historial no es una pestaña: se abre desde el inicio o desde la acción central. */
enum class TabPrincipal(val etiqueta: String, val icono: ImageVector, val iconoActivo: ImageVector) {
    INICIO("Inicio", Icons.Outlined.Home, Icons.Filled.Home),
    CUENTA("Cuenta", Icons.Outlined.Person, Icons.Filled.Person)
}

/** Botón central de la barra. */
data class AccionCentral(val etiqueta: String, val icono: ImageVector)

/** El supervisor inicia una faena; el administrador, que solo consulta, va directo al historial. */
fun Rol.accionCentral(): AccionCentral = when (this) {
    Rol.SUPERVISOR -> AccionCentral("Nueva faena", Icons.Filled.Add)
    Rol.JEFE_CENTRO, Rol.ADMIN -> AccionCentral("Historial", Icons.Filled.History)
}

@Composable
fun AquaBottomBar(
    seleccion: TabPrincipal,
    accion: AccionCentral,
    onSeleccion: (TabPrincipal) -> Unit,
    onAccion: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
            .height(88.dp)
    ) {
        // Cápsula flotante
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(66.dp),
            shape = RoundedCornerShape(30.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 10.dp
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ItemBarra(TabPrincipal.INICIO, seleccion == TabPrincipal.INICIO, Modifier.weight(1f)) { onSeleccion(TabPrincipal.INICIO) }
                Spacer(Modifier.width(88.dp))
                ItemBarra(TabPrincipal.CUENTA, seleccion == TabPrincipal.CUENTA, Modifier.weight(1f)) { onSeleccion(TabPrincipal.CUENTA) }
            }
        }

        // Acción principal, elevada sobre la cápsula
        Surface(
            onClick = onAccion,
            modifier = Modifier.align(Alignment.TopCenter).size(62.dp),
            shape = CircleShape,
            color = AzulMarino,
            contentColor = Color.White,
            border = BorderStroke(4.dp, Color.White),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(accion.icono, contentDescription = accion.etiqueta, modifier = Modifier.size(30.dp))
            }
        }
        Text(
            accion.etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = AzulMarino,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun ItemBarra(tab: TabPrincipal, activo: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fondo by animateColorAsState(if (activo) AzulSuave else Color.Transparent, label = "indicador")
    val color = if (activo) AzulMarino else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(Modifier.width(54.dp).height(28.dp).clip(RoundedCornerShape(14.dp)).background(fondo), contentAlignment = Alignment.Center) {
            Icon(if (activo) tab.iconoActivo else tab.icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Text(tab.etiqueta, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
