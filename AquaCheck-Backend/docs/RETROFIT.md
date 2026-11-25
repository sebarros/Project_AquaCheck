> Guía histórica del backend inicial. Para el estado de la entrega integrada y los comandos actuales, consulta `../../README.md`.

# Integración con el Android actual (pendiente de implementar)

El backend es independiente; no reemplaza ningún archivo de Android. El proyecto original usa Room con IDs locales Long y URI locales para fotos. No enviar esas URI al servidor como evidencia.

- Añadir Retrofit, conversor Gson o Moshi y OkHttp. Para pruebas con emulador, base URL `http://10.0.2.2:8080/`; en teléfono físico usar IP de la máquina en la misma red. HTTP básico solo para desarrollo local; usar HTTPS en una red no confiable. No guardar credenciales en código ni subirlas a GitHub. Para release, no habilitar HTTP sin cifrar.
- `GET /api/v1/sesion` autentica con Basic y retorna nombre, usuario y rol; sustituir el login local por una llamada real, sin caer silenciosamente en una aprobación local.
- Mapear IDs de catálogo por ID remoto estable. El catálogo del servidor contiene IMC ficticio; la ficha Android aún no tiene ese campo.
- Mantener `PreChequeo.id` local y agregar UUID remoto persistente, versión remota y estado de sincronización en Room con migración. Usar el UUID como clave de operación de creación. `DatosFaena.centroId` es el ID del catálogo remoto. `Item.participanteId` es el **ID remoto del buzo**, no `Participante.id` local.
- Crear la faena, enviar AST, participantes y checklist mediante PUT, subir imágenes JPEG/PNG como multipart y guardar UUID de evidencia, actualizar items con esos UUID. Para las cuatro categorías obligatorias usar `equipo=MALETA`, `FILTROS`, `ALETAS`, `CENSUS`. El formulario de Android debe incorporar estas evidencias explícitas.
- GET evaluación es preliminar; solo POST cierre exitoso desde servidor permite registrar aprobación académica. HTTP 409 devuelve motivos o conflicto de versión: recuperar faena y mostrar el conflicto. El amarillo nunca autoriza. No considerar un registro offline como aprobado.
- WorkManager y cola persistente aún deben implementarse; no están incluidos en esta entrega. Reintentar con UUID persistente; ante 409 de versión, reconciliar, no sobrescribir. Si se pierde respuesta de cierre, GET de faena permite saber si ya se cerró.
- La bitácora incluye los dos participantes, datos de inmersión del operativo y origen CENSUS o SIMULACION. El panel de jefe de centro usa GET alertas y PUT revisión.

Ejemplo de interfaz (adaptar DTO Kotlin al contrato Swagger):

```kotlin
interface AquaCheckApi {
    @GET("api/v1/centros") suspend fun centros(): List<CentroDto>
    @GET("api/v1/buzos") suspend fun buzos(): List<BuzoDto>
    @GET("api/v1/sesion") suspend fun sesion(): SesionDto
    @POST("api/v1/faenas") suspend fun crear(@Body datos: CrearFaenaDto): FaenaDto
    @PUT("api/v1/faenas/{id}") suspend fun editar(@Path("id") id: String, @Body datos: ActualizarFaenaDto): FaenaDto
    @POST("api/v1/faenas/{id}/cierre") suspend fun cerrar(@Path("id") id: String, @Body version: CerrarDto): Response<EvaluacionDto>
}
```

Este fragmento es una guía, no código Android ejecutado. La API externa marítima se integrará desde Android como contexto, independientemente de este servicio.
