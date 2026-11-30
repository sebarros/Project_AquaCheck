package cl.aquacheck.ui.components

// ARCHIVO: Captura de fotos con la cámara (sin galería) reutilizable por las pantallas de evidencia.

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import cl.aquacheck.util.Almacenamiento
import java.io.File

/**
* Devuelve una función que abre la cámara. Al tomar la foto se llama a [onFoto] con el archivo; si el usuario
* cancela, el archivo temporal se borra. [onError] se llama si no se puede abrir la cámara.
*/
@Composable
fun rememberCamara(onFoto: (File) -> Unit, onError: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var ruta by rememberSaveable { mutableStateOf<String?>(null) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) {
        tomada ->
        val actual = ruta
        ruta = null
        if (actual != null) {
            if (tomada) onFoto(File(actual)) else File(actual).delete()
        }
    }

    return {
        val archivo = Almacenamiento.nuevoArchivo(context)
        ruta = archivo.absolutePath
        runCatching {
            camara.launch(Almacenamiento.uriParaCamara(context, archivo))
        }
        .onFailure {
            ruta = null
            onError()
        }
    }
}
