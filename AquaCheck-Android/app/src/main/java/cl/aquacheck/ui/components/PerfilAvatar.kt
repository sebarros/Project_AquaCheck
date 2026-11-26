package cl.aquacheck.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.aquacheck.R
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario

@Composable
fun PerfilAvatar(usuario: Usuario, tamano: Dp = 56.dp) {
    val foto = when (usuario.rol) {
        Rol.SUPERVISOR -> R.drawable.supervisor_demo
        Rol.JEFE_CENTRO -> R.drawable.jefe_demo
        else -> null
    }
    if (foto != null) {
        Image(
            painter = painterResource(foto),
            contentDescription = "Fotografía ficticia de perfil",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(tamano).clip(CircleShape).border(2.dp, Color.White, CircleShape)
        )
    } else Avatar(usuario.nombre, tamano = tamano)
}
