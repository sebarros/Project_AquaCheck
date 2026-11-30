package cl.aquacheck.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalUriHandler
import cl.aquacheck.model.Usuario

@Composable
fun PuertosScreen(usuario: Usuario, onVolver: () -> Unit) {
    val uri = LocalUriHandler.current
    LaunchedEffect(usuario.usuario) {
        uri.openUri("https://sitport.directemar.cl/#/general")
        onVolver()
    }
}
