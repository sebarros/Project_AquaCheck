<p align="center">
  <img src="AquaCheck-Android/docs/diseno/encabezado-aquacheck.png" width="100%" alt="AquaCheck — Seguridad en operaciones de buceo" />
</p>

<h1 align="center">AquaCheck</h1>

<p align="center">
  <strong>Sistema de gestión y trazabilidad de controles de seguridad en operaciones de buceo</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Material_3-6750A4?logo=materialdesign&logoColor=white" alt="Material 3" />
  <img src="https://img.shields.io/badge/MVVM-0D9488" alt="MVVM" />
  <img src="https://img.shields.io/badge/Room-4479A1?logo=sqlite&logoColor=white" alt="Room" />
</p>
<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Swagger-85EA2D?logo=swagger&logoColor=black" alt="Swagger" />
  <img src="https://img.shields.io/badge/Render-000000?logo=render&logoColor=white" alt="Render" />
  <img src="https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white" alt="Docker" />
</p>
<p align="center">
  <img src="https://img.shields.io/badge/Android-API_26%2B-3DDC84" alt="Android API 26+" />
  <img src="https://img.shields.io/badge/Versi%C3%B3n-2.5-168BCB" alt="Versión 2.5" />
  <img src="https://img.shields.io/badge/Estado-MVP_acad%C3%A9mico-0D9488" alt="MVP académico" />
</p>

---

<p align="center">
  <a href="#descripción-general">Descripción</a> ·
  <a href="#funcionalidades">Funcionalidades</a> ·
  <a href="#arquitectura">Arquitectura</a> ·
  <a href="#instalación-y-ejecución">Instalación</a> ·
  <a href="#pruebas-y-cobertura">Pruebas</a>
</p>

## Descripción general

**AquaCheck** es una solución móvil y web desarrollada en el contexto de AquaChile para digitalizar los controles de seguridad antes y después de las operaciones de buceo en centros de cultivo.

La versión **2.5** centraliza la planificación, el AST, el checklist, la salud de los participantes, las autorizaciones, las evidencias y el cierre de las faenas. Permite registrar información sin conexión y sincronizarla con el servidor al recuperar internet.

> **Alcance:** MVP académico con datos ficticios. No sustituye la evaluación profesional, la planificación de buceo ni la autorización de la autoridad marítima. Las plantillas y reglas deben validarse operacionalmente antes de un uso real.

## Funcionalidades

| Módulo | Descripción |
| --- | --- |
| Registro de faenas | Centro, supervisor, asistente, buzos operativos y de emergencia. |
| Plan de inmersión | Contraste automático de profundidad y tiempo previsto con referencias de la circular DIRECTEMAR A-42/002, sujeto a revisión profesional. |
| AST | Etapas según la tarea, riesgos seleccionables y controles sugeridos automáticamente, sujetos a confirmación. |
| Checklist DPR-24 | Secciones desplegables, avance, estados individuales y fotografías por equipo. |
| Salud | Evaluación previa de los participantes, incluido el asistente, mediante datos y parámetros simulados. |
| Semáforo | Evaluación preliminar, validación en el servidor y bloqueo de incumplimientos críticos. |
| Autorización | Revisión del jefe de centro mediante una acción «Decidir»: autorizar, rechazar o solicitar correcciones según corresponda. |
| Post-chequeo | Bitácora de múltiples inmersiones, profundidad, tiempo de fondo, velocidades, intervalos en superficie y condición posterior de quienes descendieron. |
| Historial y notificaciones | Registros compartidos, folio, filtros, alertas y decisiones en una bandeja de pantalla completa. |
| Panel administrativo | Gestión de faenas, buzos, usuarios, centros, comprobaciones portuarias, alertas e informes. |
| Información marítima | Consulta de SITPORT y datos contextuales de oleaje mediante Open-Meteo Marine. |

### Checklist simplificado

Para la dotación habitual de dos buzos operativos y uno de emergencia, la plantilla V6 presenta **21 puntos visibles**: 18 tarjetas de controles y tres fotografías generales. Conserva 36 comprobaciones individuales; los equipos personales aparecen una sola vez con los estados y evidencias independientes de cada buzo. El asistente no recibe controles de equipamiento personal. Las plantillas históricas se conservan. La versión 2.4.1 mejora la alineación de las tarjetas, las confirmaciones del AST y el acceso al inicio desde el registro guardado, sin cambiar las validaciones críticas.

## Roles y permisos

| Rol | Responsabilidades |
| --- | --- |
| Supervisor | Usa Android para registrar pre y post-chequeos, evidencias, consultar decisiones y corregir registros. |
| Jefe de centro | Usa Android para revisar faenas de su centro, decidir y consultar alertas. |
| Administrador | Usa exclusivamente el panel web para gestionar el catálogo, consultar registros de todos los centros y registrar comprobaciones portuarias. |

Cuentas de demostración: `supervisor`, `jefe` y `admin`. Las contraseñas se configuran mediante variables de entorno y los permisos se verifican en Spring Boot.

## Flujo de seguridad

```mermaid
flowchart TD
    A[Registro y plan de inmersión] --> B[AST]
    B --> C[Checklist y evidencias]
    C --> D[Evaluación de salud]
    D --> E[Resultado preliminar]
    E --> F[Sincronización y validación del servidor]
    F --> G[Revisión del jefe de centro]
    G --> H{Decisión}
    H -->|Autorizar si cumple| I[Operación]
    H -->|Solicitar correcciones| J[Corrección y reevaluación]
    J --> F
    H -->|Rechazar| K[Faena rechazada]
    I --> L[Post-chequeo]
    L --> M[Faena finalizada o con alertas]
```

| Resultado | Significado |
| --- | --- |
| 🟢 Verde | Controles favorables; todavía requiere autorización del jefe. |
| 🟡 Amarillo | Observaciones pendientes de revisión. |
| 🔴 Rojo | Incumplimiento crítico que impide la aprobación. |

La comprobación portuaria vigente se registra desde el módulo Centros del administrador. El plan utiliza referencias tabuladas para el alcance limitado de la implementación; no calcula descompresión ni ajusta automáticamente inmersiones sucesivas. Las desviaciones registradas en el post-chequeo generan alertas para revisión. No se afirma conexión real con Census.

## Arquitectura

Android utiliza **MVVM y Repository**, persistencia local y comunicación REST. El backend Spring Boot comparte código base y se ejecuta con dos perfiles independientes.

```mermaid
flowchart TB
    UI[Android · Compose] --> VM[ViewModel]
    VM --> R[Repository]
    R <--> L[(Room)]
    R --> DS[DataStore]
    R --> W[WorkManager]
    R --> HTTP[Retrofit · HTTPS]
    W --> HTTP
    HTTP --> C[Catálogo]
    HTTP --> O[Operaciones]
    HTTP --> M[Open-Meteo Marine]
    O --> C
    WEB[Panel administrativo] --> O
    C --> DB[(PostgreSQL)]
    O --> DB
```

### Servicios

| Servicio | Puerto local | Responsabilidad |
| --- | --- | --- |
| Catálogo | `8081` | Sesiones, usuarios, centros y buzos. |
| Operaciones | `8080` | Faenas, evaluaciones, evidencias, decisiones, bitácoras, alertas y panel web. |

En Render se utiliza PostgreSQL con los esquemas `catalogo` y `operaciones`. En desarrollo local se utiliza H2.

### Estructura del repositorio

```text
Project_AquaCheck/
├── AquaCheck-Android/
│   ├── app/src/             # Aplicación y pruebas
│   ├── docs/diseno/         # Recursos visuales
│   └── gradle.properties
├── AquaCheck-Backend/
│   ├── src/main/            # API y panel web
│   ├── src/test/            # Pruebas
│   ├── Dockerfile
│   └── pom.xml
├── verificacion/            # Evidencias técnicas
├── render.yaml
└── README.md
```

## Tecnologías utilizadas

| Capa | Tecnologías |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3, MVVM, StateFlow y Coroutines. |
| Persistencia y sincronización | Room, DataStore, WorkManager y Retrofit. |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA y Maven. |
| Base de datos | PostgreSQL y H2. |
| Panel web | HTML, CSS y JavaScript. |
| API y pruebas | Swagger/OpenAPI, JUnit, MockK, MockMvc, Compose UI Test y JaCoCo. |
| Despliegue y colaboración | Docker, Render, GitHub y Trello. |

## Sincronización y modo offline

Room conserva los formularios y WorkManager procesa los registros pendientes cuando se recupera la conexión y existe una sesión activa. El historial compartido mantiene una copia local según los permisos del usuario.

- El supervisor intenta sincronizar inmediatamente si tiene conexión; WorkManager conserva el respaldo persistente. Las evidencias se transfieren con concurrencia limitada a tres y la evaluación espera a que todas estén guardadas.
- La bandeja de la jefa consulta faenas y alertas aproximadamente cada 8 segundos mientras está activa; el catálogo se refresca periódicamente y también se puede actualizar manualmente.
- Un registro local pendiente de sincronización no representa una autorización.
- En «Decidir», la jefa puede declarar la comprobación oficial en SITPORT con su referencia real, sin un registro previo del administrador. Se conserva la vigencia, el bloqueo por restricciones y la auditoría. La app muestra los motivos de rechazo del servidor.
- El inicio de sesión, las decisiones del jefe y la consulta de evidencias no descargadas requieren conexión.
- Las notificaciones son internas de la aplicación, no push en segundo plano. El tiempo de recepción depende de la conexión, la sincronización y el servidor.

## Panel web administrativo

Interfaz adaptable a distintos tamaños de pantalla con módulos de **Faenas e historial, Buzos, Alertas, Usuarios y Centros**. Permite consultar el folio, resultados, bitácoras y evidencias asociadas al checklist, gestionar el catálogo y descargar informes. La comprobación portuaria se realiza manualmente desde Centros.

Acceso: [Panel administrativo](https://aquacheck-operaciones-mrt7.onrender.com/admin), con una cuenta de administrador.

## Instalación y ejecución

### Requisitos

JDK 21, Maven 3.9+, Android Studio con SDK 37, Git y un dispositivo Android 8.0 (API 26) o superior.

### Backend local

Abrir dos terminales en `AquaCheck-Backend` y configurar en ambas las contraseñas privadas `SUPERVISOR_PASSWORD`, `JEFE_PASSWORD`, `ADMIN_PASSWORD` y el `JEFE_CENTRO_ID` correspondiente. Ejemplos para Git Bash:

```bash
# Terminal 1: catálogo
export PORT=8081
export DB_URL='jdbc:h2:file:./data/catalogo'
export OPERACIONES_URL='http://localhost:8080'
mvn spring-boot:run -Dspring-boot.run.profiles=catalogo
```

```bash
# Terminal 2: operaciones
export PORT=8080
export DB_URL='jdbc:h2:file:./data/operaciones'
export CATALOGO_URL='http://localhost:8081'
mvn spring-boot:run -Dspring-boot.run.profiles=operaciones
```

### Android

Abrir `AquaCheck-Android` en Android Studio y configurar el SDK local. Las URLs se definen en `gradle.properties` y deben terminar en `/`:

```properties
AQUACHECK_API_URL=https://aquacheck-operaciones-mrt7.onrender.com/
AQUACHECK_CATALOGO_URL=https://aquacheck-catalogo-cnko.onrender.com/
```

Para el emulador local, usar `http://10.0.2.2:8080/` y `http://10.0.2.2:8081/` respectivamente. La variante release requiere HTTPS.

```bash
bash verificar-android.sh :app:assembleDebug
```

## Despliegue en Render

`render.yaml` define los servicios Docker de catálogo y operaciones, junto con PostgreSQL. Configurar credenciales, centro asignado, conexión a la base de datos y URLs entre servicios como variables de entorno. No publicar secretos.

La versión 2.5 requiere desplegar ambos servicios del backend y generar una nueva APK. Conserva las URLs y la estructura de datos anteriores.

## API REST y Swagger

| Recurso | Acceso |
| --- | --- |
| Swagger Catálogo | [Documentación](https://aquacheck-catalogo-cnko.onrender.com/swagger-ui/index.html) |
| Swagger Operaciones | [Documentación](https://aquacheck-operaciones-mrt7.onrender.com/swagger-ui/index.html) |
| Panel administrativo | [Administración](https://aquacheck-operaciones-mrt7.onrender.com/admin) |

Swagger documenta las rutas `/api/v1/sesion`, `/api/v1/buzos`, `/api/v1/centros`, `/api/v1/faenas` y `/api/v1/alertas`, junto con sus operaciones y permisos. Autenticarse mediante **Authorize**.

## Pruebas y cobertura

El objetivo académico es superar el **90% de cobertura de la lógica de negocio**. Ejecutar las pruebas y consultar los reportes reales antes de acreditar el resultado.

```bash
# Desde AquaCheck-Backend
mvn -Pcoverage clean verify

# Desde AquaCheck-Android
bash verificar-android.sh
bash verificar-android.sh :app:connectedDebugAndroidTest
```

Reportes JaCoCo:
- Backend: `target/site/jacoco/index.html`.
- Android: `app/build/reports/jacoco/logicCoverage/html/index.html`.

Las comprobaciones aisladas se documentan en `verificacion/`. La cobertura completa, las pruebas de integración y la compilación de la versión actual requieren confirmación en el entorno del equipo.

## APK release firmada

En Android Studio: **Build → Generate Signed Bundle / APK → APK → release**. Usar la llave de firma existente o configurar `keystore.properties` de forma privada y ejecutar:

```bash
bash verificar-android.sh :app:assembleRelease
```

Salida: `app/build/outputs/apk/release/`. Verificar instalación y conexión HTTPS. No subir claves `.jks`, contraseñas ni archivos privados de firma al repositorio.

## Demostración del sistema

1. Registrar una faena como supervisor: plan, AST, checklist, salud y evidencias.
2. Mostrar el semáforo, los bloqueos críticos y la revisión del jefe de centro.
3. Autorizar una faena apta, registrar su post-chequeo y comprobar las alertas de desviación.
4. Demostrar persistencia offline y sincronización entre dos dispositivos.
5. Consultar notificaciones, historial, evidencias e informes desde el panel administrativo.
6. Presentar Swagger, reportes de pruebas y APK firmada.

## Contexto académico

Proyecto desarrollado para la asignatura **Desarrollo de Aplicaciones Móviles**, Duoc UC, en el contexto del caso AquaChile / AquaCheck y la evaluación EA4. Integra desarrollo móvil, servicios REST, persistencia offline-first y prácticas de calidad de software.

## Equipo de desarrollo

| Integrante | GitHub |
| --- | --- |
| Sebastián Barros | [@sebarros](https://github.com/sebarros) |
| Sebastián Mansilla | [@seba-l1g](https://github.com/seba-l1g) |
| Alonso Contreras | [@thealonsiiniix](https://github.com/thealonsiiniix) |

---

<p align="center">
  <img src="AquaCheck-Android/docs/diseno/logo-aquacheck.png" width="100" alt="Logo AquaCheck" />
</p>
<p align="center"><strong>AquaCheck</strong> · Duoc UC<br/>MVP académico de gestión de seguridad en operaciones de buceo</p>
