package cl.aquacheck.model

// ARCHIVO: Modelo de usuario de la sesión.

/** Usuario de la aplicación. En producción provendría del servicio de autenticación de la empresa. */
data class Usuario(
    val nombre: String,
    val usuario: String,
    val clave: String,
    val rol: Rol,
    val centroId: Long? = null
)
