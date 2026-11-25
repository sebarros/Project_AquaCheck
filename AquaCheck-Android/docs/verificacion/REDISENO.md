# AquaCheck · Rediseño visual y verificación

## Cambios

- Tema Material 3 con fondo blanco, azul océano `#168BCB`, agua `#55B9E8`, hielo `#DDF2FC` y profundo `#123B5D`. Azul de acción `#0876B2` para mejorar el contraste con texto blanco.
- Inicio: misma organización y navegación; foto ficticia del supervisor, generada para la demostración y almacenada localmente. Las cuentas de otros perfiles conservan sus iniciales.
- Login: encabezado de marca compacto, campos y validaciones existentes.
- Detalle: resumen y secciones desplegables de datos, AST, buzos, checklist, evidencias y observaciones de cierre; acciones siempre accesibles según rol y estado.
- Cuenta: datos de ejemplo identificados como ficticios, información de la aplicación desplegable y cierre de sesión fijo.
- Nueva faena, AST, salud, resultado, ficha de buzo y post-chequeo: formulario desplazable con acción principal fija. Checklist, historial, confirmación y listado de buzos: reducción de espacios. No se fuerza una altura que recorte formularios o impida el acceso con pantallas pequeñas.
- Se conservan navegación, Room, repositorios, ViewModels, validaciones de los formularios y persistencia. Se desactiva el bypass `ModoPresentacion.ACTIVO` y se ajusta el texto informativo de verde y amarillo para no presentarlos como autorización real.

## Verificación real

- Análisis sintáctico de los 66 archivos Kotlin en `app/src` con el parser del compilador Kotlin local (1.9.0): 0 errores de sintaxis. No equivale a compilación de Compose ni comprobación de tipos.
- Se intentó ejecutar `./gradlew :app:assembleDebug :app:testDebugUnitTest` sobre el proyecto final. Falló antes de configurar el proyecto: `UnknownHostException: services.gradle.org`, al descargar Gradle 9.4.1. El entorno tampoco dispone de Android SDK. Se mantienen las versiones y configuración Gradle originales.
- No se verificó ejecución en emulador/teléfono, pruebas unitarias, cobertura ni APK firmada. Los logs reales se incluyen en esta carpeta.

En Android Studio con SDK 37 y acceso a las dependencias, sincronizar Gradle y ejecutar desde PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

La segunda orden requiere un dispositivo o emulador conectado. Comprobar además tamaños de pantalla y escala de texto, las secciones del detalle, fotos y acciones por rol.

## Alcance frente a EA4

Este ZIP es el rediseño de la aplicación Android existente; no es una implementación nueva de todos los requisitos de EA4. El proyecto recibido tiene Room, login de demostración, roles, catálogos locales, checklist, evidencias, reglas locales, post-chequeo e historial. No contiene un backend Spring Boot, Retrofit, API externa, DataStore ni WorkManager. Falta implementación y acreditación de los servicios y sincronización offline-first, IMC y comparación fotográfica de línea base, panel de alertas persistentes, bloqueo de cierre crítico según el anexo (actualmente se puede registrar un resultado no apto como registro cerrado, que no es una autorización), cobertura >90% de ViewModel/Repository con JUnit/MockK, prueba Compose de incumplimiento crítico y APK release firmada. No se acreditó colaboración real mediante GitHub/Trello. No se crearon credenciales ni llaves de firma.
