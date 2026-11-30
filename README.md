<p align="center">
  <img src="AquaCheck-Android/docs/diseno/encabezado-aquacheck.png" width="100%" alt="AquaCheck — Seguridad en operaciones de buceo" />
</p>

<h1 align="center">AquaCheck</h1>

> **Versión 2.0 — ajuste de interfaz y flujo de seguridad.** Consultar [ACTUALIZACION.md](ACTUALIZACION.md) y [MIGRACION_V2.md](MIGRACION_V2.md) antes de desplegar. Se conserva la dotación, planificación, verificación manual de SITPORT y revisión obligatoria del jefe de centro. El acceso Consultar puerto es independiente de Nueva faena. El checklist resumido se aplica a registros nuevos y conserva las plantillas históricas. La evaluación no sustituye la autorización marítima ni profesional; utilizar únicamente datos de prueba, sin información médica real. Los resultados de comprobaciones se encuentran en `verificacion/ajuste-final/`. La cobertura completa aún no está acreditada.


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
  <img src="https://img.shields.io/badge/Versi%C3%B3n-1.1-168BCB" alt="Versión 1.1" />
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

**AquaCheck** es una solución móvil y web desarrollada en el contexto de AquaChile para digitalizar los controles de seguridad previos y posteriores a las operaciones de buceo en centros de cultivo.

El sistema centraliza los registros de faenas, la evaluación de los buzos, los controles de equipos, las evidencias fotográficas y las alertas. Su arquitectura permite trabajar en terreno sin conexión, sincronizar registros al recuperar internet y consultar información desde distintos dispositivos según el perfil del usuario.

> **Alcance:** MVP educativo con datos ficticios. El semáforo no sustituye la evaluación médica, el supervisor de buceo ni la autoridad marítima, y no constituye una autorización real de inmersión.

## Funcionalidades

| Módulo | Descripción |
| --- | --- |
| Gestión de faenas | Registro de centros, tareas, participantes y antecedentes de la operación. |
| AST | Análisis Seguro del Trabajo con descripciones sugeridas según el tipo de faena y medidas de control editables. |
| Checklist TPR-24 | Verificación de condiciones operativas, equipos y elementos críticos de emergencia. |
| Salud del buzo | Evaluación de antecedentes, encuesta preventiva y parámetros de salud simulados. |
| Semáforo | Clasificación automática y bloqueo de incumplimientos críticos, con validación definitiva en el servidor. |
| Evidencias | Captura de fotografías, trazabilidad y comparación con una inspección de referencia. |
| Post-chequeo | Registro de profundidad, tiempo de fondo, velocidades y observaciones posteriores a la inmersión. |
| Revisión de faenas | Solicitudes de corrección, comentarios, reevaluación y registro de responsables. |
| Historial compartido | Búsqueda, filtros, consulta entre dispositivos y caché local. |
| Alertas | Notificación y seguimiento de observaciones e incumplimientos por el jefe de centro. |
| Panel web | Consulta administrativa, gestión de buzos, galería y exportación de registros. |
| Información marítima | Consulta contextual de oleaje mediante Open-Meteo Marine. |

## Roles y permisos

| Funcionalidad | Supervisor | Jefe de centro | Administrador |
| --- | :---: | :---: | :---: |
| Acceso a Android | Sí | Sí | — |
| Registro de pre y post-chequeos | Sí | — | — |
| Consulta de historial y evidencias | Sí | Su centro | Todos los centros |
| Solicitud de correcciones y revisión de alertas | — | Sí | Consulta |
| Corrección documentada de ítems no críticos | Sí | — | — |
| Administración de fichas de buzos | — | — | Sí |
| Acceso al panel web | — | — | Sí |

El supervisor registra los controles de la faena; el jefe de centro revisa los registros correspondientes a su centro asignado; el administrador gestiona las fichas y consulta los datos centralizados desde el navegador. Los permisos se verifican en Spring Boot.

Las cuentas de demostración son `supervisor`, `jefe` y `admin`. Las contraseñas se configuran en el servidor mediante variables de entorno y no forman parte del código fuente.

## Flujo de seguridad

```mermaid
flowchart TD
    A[Registrar faena] --> B[Análisis Seguro del Trabajo]
    B --> C[Checklist TPR-24 y evidencias]
    C --> D[Salud del buzo]
    D --> E[Resultado preliminar]
    E --> F[Sincronización y validación Spring Boot]
    F --> G[Verde: conforme]
    F --> H[Amarillo: observaciones]
    F --> I[Rojo: bloqueo]
    G --> J[Bitácora post-inmersión]
    H --> K[Revisión del jefe de centro]
    K --> L[Corrección documentada por supervisor]
    L --> F
    I --> M[Nuevo control ante incumplimiento crítico]
    M --> A
    J --> N[Historial y alertas]
```

| Resultado | Significado |
| --- | --- |
| 🟢 Verde | Requisitos completos y conformes en la simulación. El cierre definitivo requiere respuesta del servidor. |
| 🟡 Amarillo | Observaciones no críticas pendientes de revisión. No representa autorización. |
| 🔴 Rojo | Incumplimiento crítico o antecedente indispensable faltante. Se bloquea la aprobación. |

Las reglas académicas consideran edad, IMC, examen preocupacional, test de esfuerzo, puntaje de escuela de buceo, encuesta preventiva y estado de equipos. Se bloquea el cierre ante edad superior a 45 años sin test vigente, parámetros críticos alterados, incumplimiento de equipos críticos o ausencia de fotografías obligatorias.

Las evidencias específicas incluyen maleta de suministro de aire, filtros del compresor, aletas y dispositivo Census. La bitácora genera alertas cuando el descenso supera 24 m/min o el ascenso supera 9 m/min. Los datos del dispositivo son simulados.

## Arquitectura

AquaCheck utiliza **MVVM y Repository** en Android, con persistencia local y comunicación REST. El backend tiene un código base Spring Boot con dos perfiles ejecutables de forma independiente.

```mermaid
flowchart TB
    UI[Android · Jetpack Compose] --> VM[ViewModel]
    VM --> R[Repository]
    R <--> L[(Room · SQLite)]
    R --> DS[DataStore]
    R <--> W[WorkManager · Cola persistente]
    R --> HTTP[Retrofit · HTTPS]
    W --> HTTP
    HTTP --> C[Servicio de catálogo]
    HTTP --> O[Servicio de operaciones]
    HTTP --> M[Open-Meteo Marine]
    O --> C
    WEB[Panel web administrativo] --> O
    C --> DB[(PostgreSQL · catálogo y operaciones)]
    O --> DB
```

### Servicios

| Servicio | Puerto local | Responsabilidad |
| --- | --- | --- |
| Catálogo | `8081` | Sesión, perfiles, centros y fichas de buzos. |
| Operaciones | `8080` | Faenas, evaluaciones, evidencias, bitácoras, revisiones, alertas y panel web. |

En Render, ambos servicios utilizan una instancia PostgreSQL con esquemas separados (`catalogo` y `operaciones`). Para desarrollo local se utiliza H2 con archivos independientes. Los esquemas no equivalen a servidores de base de datos físicamente independientes.

### Estructura del repositorio

```text
Project_AquaCheck/
├── AquaCheck-Android/
│   ├── app/
│   │   └── src/
│   │       ├── main/         # Código Android
│   │       ├── test/         # Pruebas unitarias
│   │       └── androidTest/  # Pruebas instrumentadas
│   ├── docs/diseno/         # Identidad visual y recursos
│   ├── gradle/
│   ├── gradle.properties
│   ├── verificar-android.sh
│   └── build.gradle.kts
├── AquaCheck-Backend/
│   ├── src/main/            # API REST y panel web
│   ├── src/test/            # Pruebas Java y Spring
│   ├── Dockerfile
│   └── pom.xml
├── verificacion/            # Evidencias técnicas
├── render.yaml
├── .gitignore
└── README.md
```

## Tecnologías utilizadas

| Tecnología | Uso |
| --- | --- |
| Kotlin, Jetpack Compose y Material 3 | Interfaz Android y componentes visuales. |
| ViewModel, StateFlow y Coroutines | Estado de presentación y operaciones asíncronas. |
| Room y DataStore | Persistencia local y preferencias. |
| Retrofit | Consumo de servicios REST y API marítima externa. |
| WorkManager | Cola persistente y reintentos de sincronización. |
| Java 21, Spring Boot y Maven | Servicios REST y construcción del backend. |
| Spring Security y Spring Data JPA | Control de acceso y persistencia. |
| PostgreSQL / H2 | Almacenamiento remoto y desarrollo local. |
| Springdoc OpenAPI / Swagger UI | Documentación y prueba de endpoints. |
| HTML, CSS y JavaScript | Panel administrativo integrado en operaciones. |
| JUnit, MockK, MockMvc y Compose UI Test | Pruebas unitarias, de integración e instrumentadas. |
| JaCoCo | Medición de cobertura. |
| Docker y Render | Despliegue de servicios. |
| GitHub y Trello | Control de versiones y planificación colaborativa. |

## Sincronización y modo offline

Room conserva formularios y registros pendientes. WorkManager procesa la cola cuando existe conectividad y una sesión activa. Los identificadores de operación permiten evitar duplicados, y los conflictos se informan sin sobrescribir borradores pendientes.

El historial consulta el servidor al entrar en Inicio o Historial, manualmente y cada 45 segundos mientras se muestran esas pantallas. La copia descargada se conserva en Room según usuario, rol y centro.

- Un borrador local no se comparte hasta sincronizarse.
- Un registro pendiente nunca se presenta como aprobación definitiva.
- La primera autenticación y el acceso después de cerrar la sesión o terminar el proceso requieren internet.
- Las fotografías remotas y las acciones de revisión requieren conexión; un detalle no descargado puede estar incompleto offline.

## Panel web administrativo

El panel permite consultar faenas, estados, alertas, bitácoras y fotografías; buscar y filtrar registros; registrar y editar fichas de buzos; y exportar listados CSV, detalles JSON e informes mediante impresión PDF.

Acceso: `<URL_OPERACIONES>/admin`, con el usuario `admin` y la contraseña configurada en el servidor.

El nombre y la empresa de una ficha existente permanecen fijos para preservar los vínculos históricos. No se incluye eliminación de buzos desde el panel.

## Instalación y ejecución

### Requisitos

- JDK 21 completo (incluye `javac` y `jlink`).
- Maven 3.9 o superior.
- Android Studio o Visual Studio Code con Android SDK 37 instalado.
- Android 8.0 (API 26) o superior para instalar la aplicación.
- Git y conexión para descargar dependencias.

Clonar el repositorio desde su URL en GitHub y abrir `AquaCheck-Android` en Android Studio y `AquaCheck-Backend` en Visual Studio Code. Los comandos siguientes están escritos para Git Bash.

### Backend local

En dos terminales dentro de `AquaCheck-Backend`, configurar las contraseñas mediante variables de entorno (usar valores privados y distintos para cada rol, iguales entre servicios). No guardar contraseñas reales en el repositorio.

```bash
# Configurar en ambas terminales antes de iniciar los servicios
export SUPERVISOR_PASSWORD='<contraseña-supervisor>'
export JEFE_PASSWORD='<contraseña-jefe>'
export ADMIN_PASSWORD='<contraseña-admin>'
export JEFE_CENTRO_ID=2
```

**Terminal 1 · Catálogo**

```bash
export PORT=8081
export DB_URL='jdbc:h2:file:./data/catalogo'
export OPERACIONES_URL='http://localhost:8080'
mvn spring-boot:run -Dspring-boot.run.profiles=catalogo
```

**Terminal 2 · Operaciones**

```bash
export PORT=8080
export DB_URL='jdbc:h2:file:./data/operaciones'
export CATALOGO_URL='http://localhost:8081'
mvn spring-boot:run -Dspring-boot.run.profiles=operaciones
```

### Android

En `AquaCheck-Android/gradle.properties`, configurar las dos direcciones base, con `/` al final:

```properties
# Desarrollo local mediante emulador Android
AQUACHECK_API_URL=http://10.0.2.2:8080/
AQUACHECK_CATALOGO_URL=http://10.0.2.2:8081/
```

Para un teléfono físico en la misma red, sustituir `10.0.2.2` por la IP LAN del computador. Para servicios desplegados, utilizar sus URLs HTTPS reales. La variante release requiere HTTPS.

Configurar `local.properties` con la ruta real del SDK (`sdk.dir`) o definir `ANDROID_HOME`. No subir archivos de configuración local a GitHub.

Desde `AquaCheck-Android`:

```bash
bash verificar-android.sh :app:assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Despliegue en Render

El archivo `render.yaml` define los dos servicios Docker y la instancia PostgreSQL. Crear un Blueprint desde el repositorio de GitHub o utilizar los recursos ya desplegados.

| Variable | Configuración |
| --- | --- |
| `SUPERVISOR_PASSWORD` | Contraseña privada del supervisor, en ambos servicios. |
| `JEFE_PASSWORD` | Contraseña privada del jefe, en ambos servicios. |
| `ADMIN_PASSWORD` | Contraseña privada del administrador, en ambos servicios. |
| `JEFE_CENTRO_ID` | ID del centro asignado, en ambos servicios. Verificar en catálogo. |
| `CATALOGO_URL` | URL HTTPS real de catálogo, en operaciones. |
| `OPERACIONES_URL` | URL HTTPS real de operaciones, en catálogo. |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Referencias al recurso PostgreSQL definidas en el Blueprint. |
| `DB_SCHEMA` | `catalogo` u `operaciones`, según el servicio. |

Configurar las URLs entre servicios sin barra final. En Android usar las mismas direcciones con barra final:

```properties
AQUACHECK_API_URL=https://<servicio-operaciones>.onrender.com/
AQUACHECK_CATALOGO_URL=https://<servicio-catalogo>.onrender.com/
```

Después de un cambio de backend, ejecutar las pruebas y subir los cambios a GitHub; Render puede redesplegar automáticamente. Los cambios exclusivamente visuales en Android requieren una nueva APK, no un nuevo despliegue de Spring Boot.

El plan gratuito de Render está sujeto a cuotas, suspensión por inactividad y caducidad de bases gratuitas. Consultar las [condiciones de Render](https://render.com/docs/free) antes de la demostración y respaldar los datos de prueba necesarios.

## API REST y Swagger

| Recurso | URL local |
| --- | --- |
| Swagger Catálogo | [localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html) |
| Swagger Operaciones | [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| Panel administrativo | [localhost:8080/admin](http://localhost:8080/admin) |

En la nube, reemplazar `localhost` y el puerto por la URL HTTPS del servicio correspondiente. Autenticarse con **Authorize** en Swagger utilizando una cuenta con permisos adecuados.

| Endpoint de consulta | Servicio |
| --- | --- |
| `GET /api/v1/sesion` | Catálogo |
| `GET /api/v1/centros` | Catálogo |
| `GET /api/v1/buzos` | Catálogo |
| `GET /api/v1/faenas` | Operaciones |
| `GET /api/v1/faenas/{id}/evaluacion` | Operaciones |
| `GET /api/v1/faenas/{id}/evidencias` | Operaciones |
| `GET /api/v1/faenas/{id}/bitacora` | Operaciones |
| `GET /api/v1/alertas` | Operaciones |

Swagger es la referencia para los contratos completos, métodos de escritura y cuerpos de las solicitudes. La API externa [Open-Meteo Marine](https://open-meteo.com/en/docs/marine-weather-api) ofrece información contextual de oleaje, sin intervenir en las decisiones de seguridad.

## Pruebas y cobertura

El objetivo académico es superar el **90% de cobertura de líneas** en la lógica de ViewModels, repositorios y reglas Android. El backend dispone además de un perfil de verificación con umbral del 90,01% sobre sus clases de producción.

### Backend

Desde `AquaCheck-Backend`:

```bash
mvn -Pcoverage clean verify
```

Reporte HTML: `target/site/jacoco/index.html`.

### Android

Desde `AquaCheck-Android`:

```bash
bash verificar-android.sh
```

El script selecciona un JDK 21 completo y ejecuta las pruebas unitarias y la verificación de cobertura. Si no detecta el JDK, definir `AQUACHECK_JDK_HOME` con la ruta real del JDK instalado.

Reporte HTML: `app/build/reports/jacoco/logicCoverage/html/index.html`.

Para las pruebas instrumentadas, conectar un teléfono con depuración habilitada o iniciar un emulador:

```bash
bash verificar-android.sh :app:connectedDebugAndroidTest
```

Las pruebas abarcan reglas del semáforo, bloqueos críticos, fotografías, límites de inmersión, permisos, correcciones, persistencia y sincronización. El resultado de cobertura debe acreditarse con reportes reales de JaCoCo; un `BUILD SUCCESS` por sí solo no demuestra el porcentaje requerido. Los registros de comprobaciones aisladas se conservan en `verificacion/`.

**Estado de verificación:** la cobertura superior al 90% de los dos módulos no está acreditada en esta versión documentada. Las últimas pruebas completas y la instalación de la release deben verificarse en el entorno del equipo.

## APK release firmada

Crear o reutilizar una llave privada `.jks` desde **Build → Generate Signed Bundle / APK → APK** en Android Studio. Seleccionar `release` y comprobar la instalación en un teléfono físico.

Para compilar desde terminal, configurar el archivo privado `AquaCheck-Android/keystore.properties` a partir de `keystore.properties.example`, con `storeFile`, `storePassword`, `keyAlias` y `keyPassword` reales. Luego ejecutar:

```bash
bash verificar-android.sh :app:assembleRelease
```

El resultado se genera en `app/build/outputs/apk/release/`. Verificar que la APK esté firmada, versionada y utilice HTTPS. Conservar la misma llave para futuras actualizaciones. Nunca publicar el `.jks`, contraseñas, tokens ni `keystore.properties` en GitHub o AVA.

## Demostración del sistema

1. Comprobar Swagger y los servicios desplegados.
2. Ingresar como supervisor y registrar una faena ficticia con AST, checklist, salud y fotografías.
3. Comprobar los tres semáforos y el bloqueo por incumplimiento crítico.
4. Registrar una observación no crítica y revisarla desde el perfil jefe de centro; solicitar una corrección y verificar la reevaluación.
5. Registrar un post-chequeo de una faena conforme y comprobar las alertas por velocidades fuera de los límites académicos.
6. Usar dos teléfonos para verificar que una faena sincronizada aparezca en el historial del otro dispositivo, según sus permisos.
7. Probar modo avión durante una sesión iniciada, guardar un registro y verificar la sincronización al recuperar internet.
8. Consultar la información y evidencias en el panel web y registrar una ficha ficticia de buzo.
9. Presentar los reportes de pruebas, la APK firmada y las evidencias de colaboración de GitHub y Trello.

## Contexto académico

Proyecto desarrollado para la asignatura **Desarrollo de Aplicaciones Móviles**, Duoc UC, en el contexto del caso AquaChile / AquaCheck y los requerimientos de la evaluación EA4.

La solución se orienta a la digitalización de los controles de seguridad, el desarrollo móvil con servicios REST, la persistencia offline-first y la aplicación de prácticas de calidad de software.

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
