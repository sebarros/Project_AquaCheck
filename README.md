# AquaCheck · Android + Spring Boot

MVP académico de seguridad en operaciones de buceo, basado en los proyectos originales del equipo. No es certificación médica, permiso de inmersión ni sistema para operar buceos reales. Utilizar exclusivamente datos ficticios.

## Estructura

- `AquaCheck-Android/`: Kotlin, Compose, MVVM, Room, DataStore, Retrofit, WorkManager, pruebas JUnit/MockK y Compose UI Test. Conserva las pantallas del proyecto rediseñado.
- `AquaCheck-Backend/`: Java 21, Maven, Spring Boot, JPA, H2 (o PostgreSQL), Spring Security, Swagger. Un código base con dos perfiles desplegables independientemente: `catalogo` y `operaciones`. El servicio de operaciones consulta el catálogo vía REST y falla de forma segura si no está disponible. Cada instancia utiliza una BD diferente. El modo sin perfil permite desarrollo integrado en un solo proceso.
- `verificacion/`: resultados reales de las comprobaciones de esta entrega. Los informes anteriores dentro de cada proyecto son históricos.

## 1. Backend en Visual Studio Code (dos terminales PowerShell)

Requisitos: JDK 21 y Maven 3.9+, red para descargar dependencias. Abre `AquaCheck-Backend` en VS Code. Usa contraseñas de desarrollo diferentes en ambos servicios, mínimo ocho caracteres. Los siguientes valores son ejemplos, no credenciales reales. No compartirlos ni utilizarlos fuera del entorno local.

Terminal 1 (catálogo):

```powershell
$env:SUPERVISOR_PASSWORD = 'SupervisorLocal123'
$env:ADMIN_PASSWORD = 'AdminLocal123'
$env:PORT = '8081'
$env:DB_URL = 'jdbc:h2:file:./data/catalogo'
$env:OPERACIONES_URL = 'http://localhost:8080'
mvn spring-boot:run '-Dspring-boot.run.profiles=catalogo'
```

Terminal 2 (operaciones):

```powershell
$env:SUPERVISOR_PASSWORD = 'SupervisorLocal123'
$env:ADMIN_PASSWORD = 'AdminLocal123'
$env:PORT = '8080'
$env:DB_URL = 'jdbc:h2:file:./data/operaciones'
$env:CATALOGO_URL = 'http://localhost:8081'
mvn spring-boot:run '-Dspring-boot.run.profiles=operaciones'
```

Swagger operaciones: http://localhost:8080/swagger-ui/index.html

Swagger catálogo: http://localhost:8081/swagger-ui/index.html

En Swagger, Authorize con `supervisor` o `admin`. Probar GET `/api/v1/buzos` en catálogo, GET `/api/v1/faenas` en operaciones y GET `/api/v1/alertas` con admin. Los supervisores no editan fichas del catálogo ni revisan alertas; el jefe de centro sí. Los perfiles comparten credenciales académicas de configuración; no hay un servicio de identidad de producción.

Modo alternativo de desarrollo: iniciar `mvn spring-boot:run` sin perfil ni DB_URL para utilizar un backend combinado en 8080. En ese caso, configurar ambos URL de Android con puerto 8080. No confundir este modo con la demostración de dos servicios.

## 2. Android Studio

Abre `AquaCheck-Android` como proyecto Android. Instala el SDK compatible con el `compileSdk` declarado por el proyecto, sincroniza Gradle y usa la variante debug. Agrega estas propiedades en `AquaCheck-Android/gradle.properties` (solo desarrollo; no contienen credenciales):

```properties
AQUACHECK_API_URL=http://10.0.2.2:8080/
AQUACHECK_CATALOGO_URL=http://10.0.2.2:8081/
```

El ejemplo es para el emulador. En teléfono físico conectado a la misma red privada sustituye `10.0.2.2` por la IP LAN del computador (consulta `ipconfig`). Si es necesario habilita los puertos 8080 y 8081 en el firewall únicamente para esa red privada. El HTTP está permitido exclusivamente en la variante debug; release requiere HTTPS válido para ambos servicios. Las rutas base deben terminar en `/` y estar en la raíz del host.

Login: usuarios `supervisor` y `admin`, con las contraseñas configuradas al iniciar Spring Boot. No se usa `1234`. Los buzos se descargan al ingresar y se conservan en Room. DataStore recuerda el nombre de usuario, no la contraseña. La primera autenticación y la autenticación después de cerrar el proceso requieren conexión; durante una sesión iniciada es posible registrar faenas offline. Si se reinicia la aplicación, los registros pendientes permanecen y WorkManager se reactiva al iniciar sesión nuevamente. La cola sincroniza la solicitud de cierre y el post-chequeo; los borradores intermedios se mantienen localmente. No existe un mecanismo de login offline persistente.

## 3. Demostración académica

1. Iniciar los dos servicios y verificar Swagger.
2. Ingresar como supervisor, crear una faena con dos buzos habilitados, AST, checklist y salud. Los cuatro controles fotográficos específicos de aletas, Census, maleta y filtros son obligatorios, además de las evidencias originales de la app.
3. Crear una faena normal. Solicitar cierre; el estado queda pendiente hasta que operaciones valida datos y fotos contra el catálogo. Solo un cierre verde aceptado por servidor habilita post-chequeo. Amarillo y rojo permiten registrar el intento/alerta pero no autorizar.
4. Repetir con compresor o buzo de emergencia en No cumple y comprobar que Solicitar cierre está deshabilitado. Registrar alerta para auditar el intento. El jefe de centro la consulta y revisa desde Inicio.
5. Registrar una bitácora de una faena aprobada; descenso >24 o ascenso >9 m/min generan alertas. El origen actual es SIMULACION: no existe integración con un dispositivo Census real.
6. En una sesión iniciada, desactivar Wi-Fi/datos, completar faena y solicitar cierre. Mostrar Pendiente de sincronizar; no mostrar aprobación definitiva. Recuperar conectividad y comprobar la respuesta del servidor. La cola usa UUID persistente, reintentos de red y conflicto visible (no sobreescribe automáticamente). Los registros bloqueados auditados se conservan; si se corrigen condiciones, crear una nueva faena.
7. Desde una faena sincronizada, Detalle > Evidencia fotográfica > Comparación con línea base. La referencia se selecciona por tipo de equipo en inspección anterior; la primera inspección no tiene comparación. No identifica físicamente cada equipo por número de serie.
8. Nueva Faena muestra oleaje contextual obtenido por Retrofit desde Open-Meteo Marine (https://open-meteo.com/en/docs/marine-weather-api). Usa puntos costeros aproximados y nunca participa en la decisión de seguridad.

## 4. Pruebas y cobertura

En el backend: `mvn verify`; informe JaCoCo en `target/site/jacoco/index.html`.

En Android (PowerShell):

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:logicCoverage
.\gradlew.bat :app:logicCoverageCheck
.\gradlew.bat :app:connectedDebugAndroidTest
```

La última tarea requiere dispositivo o emulador. La tarea `logicCoverageCheck` intenta exigir más de 90% de líneas de ViewModel/Repository y reglas, y falla si no encuentra los datos. Verificar que el informe HTML incluya todas las clases lógicas del proyecto; la ubicación de los archivos de AGP puede requerir ajustar los patrones de la tarea según la versión. No hay un porcentaje acreditado. Los tests incluidos no garantizan alcanzar el objetivo; ampliar especialmente pruebas de repositorios, worker y ViewModels completos después de compilar. El test Compose incluido ejerce el componente de cierre real con estado crítico, no una prueba E2E del flujo completo.

## 5. APK release, GitHub, Trello

Configura HTTPS accesible desde teléfono y agrega las URL correspondientes en Gradle. En Android Studio, Build > Generate Signed App Bundle or APK > APK > Create new (o selecciona tu keystore privado). Usa `keystore.properties.example` como guía y mantén `keystore.properties`, `.jks` y claves fuera de GitHub y AVA. `versionCode=2`, `versionName=1.1`. Ejecuta `:app:assembleRelease` y verifica instalación en el dispositivo. No se incluye un APK firmado ni una llave: no se ha podido ejecutar el build.

Antes de publicar, revisa los documentos históricos para eliminar cualquier dato personal o del cliente. GitHub y Trello deben ser actualizados por los integrantes con aportes reales, commits y asignación de tareas. No se simulan contribuciones, capturas de funcionamiento ni entregas AVA.

## Estado de verificación de esta entrega

- Ejecutado: 12 escenarios Java de las reglas de seguridad; 9 escenarios Kotlin de las reglas puras (compilados con stubs de anotaciones Room, no con Android SDK); análisis sintáctico de 74 archivos Kotlin sin errores de parser.
- No ejecutado: Spring Boot y Swagger, pruebas Maven/JUnit/MockK instrumentadas, pruebas de integración REST entre servicios, compilación Android, pruebas de WorkManager/Room, API externa en ejecución y cobertura. Maven no disponible, descarga Gradle bloqueada por DNS y SDK Android no instalado.
- Limitaciones funcionales pendientes de completar/verificar: historial local no descarga automáticamente todas las faenas de otros dispositivos; mapeo de buzos por nombre/empresa y centros por nombre (no una identidad remota persistida en el catálogo local); conflictos requieren revisión manual; primera autenticación requiere conexión; CRUD completo del catálogo de centros disponible por Swagger, no en una pantalla de administración Android; verificación de permisos y concurrencia entre servicios pendiente. Los borradores previos a la versión integrada se conservan, y cierres antiguos se marcan como LEGADO, no como validaciones de servidor.

Por lo anterior, este ZIP es una integración de código avanzada y no una entrega EA4 certificada como 100% funcional. Ejecuta primero los servicios y los builds, corrige los errores que se detecten y reúne evidencia real.

## Despliegue en Render
Consulta [RENDER.md](RENDER.md).
