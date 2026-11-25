> **Actualización de integración:** consultar `../README.md` para arrancar los dos servicios, configurar las URL y revisar los límites de verificación. La autenticación local anterior ya no se usa.

 <p align="center">
  <img src="docs/diseno/encabezado-aquacheck.png" width="100%" alt="AquaCheck — Sistema de gestión de seguridad en operaciones de buceo" />
</p>

<h1 align="center">AquaCheck</h1>

<p align="center">
  Sistema móvil para la gestión de pre y post chequeos de seguridad en operaciones de buceo
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=black" alt="Android" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Material_3-6750A4?logo=materialdesign&logoColor=white" alt="Material 3" />
  <img src="https://img.shields.io/badge/Room-4479A1?logo=sqlite&logoColor=white" alt="Room SQLite" />
  <img src="https://img.shields.io/badge/Architecture-MVVM-0D9488" alt="MVVM" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Status-Academic_MVP-0D9488" alt="Academic MVP" />
  <img src="https://img.shields.io/badge/Minimum_SDK-26%2B-3DDC84" alt="Minimum SDK 26" />
</p>

---

## Descripción general

**AquaCheck** es una aplicación móvil desarrollada para digitalizar y mejorar la gestión de los controles de seguridad realizados antes y después de las operaciones de buceo en AquaChile.

La solución busca reemplazar los registros manuales en papel por un sistema digital que permita registrar faenas, verificar las condiciones de seguridad de los equipos, evaluar el estado de salud de los buzos y mantener un historial organizado de las operaciones realizadas.

Mediante formularios estructurados, listas de verificación, evidencias fotográficas y reglas de validación, AquaCheck facilita el seguimiento de cada faena y contribuye a fortalecer la trazabilidad de los controles de seguridad.

## Funcionalidades principales

- **Gestión de faenas:** registro de nuevas operaciones de buceo, asignación de participantes y antecedentes de la actividad.
- **Análisis Seguro del Trabajo (AST):** planificación de la actividad mediante pasos, medidas de control y confirmaciones de seguridad.
- **Checklist TPR-24:** verificación de equipos, condiciones operativas, elementos de emergencia y entorno de trabajo.
- **Evidencias fotográficas:** captura de fotografías mediante la cámara del dispositivo, con fecha y hora incorporadas.
- **Evaluación de salud:** registro de signos vitales y condiciones previas de los participantes.
- **Indicador de aptitud:** clasificación de la faena según los resultados de seguridad y salud: Apto, Apto con observaciones o No apto.
- **Post-chequeo:** registro de las condiciones posteriores a la inmersión y control de parámetros de la operación.
- **Registro de buzos:** administración de fichas, antecedentes, categorías, habilitaciones y restricciones.
- **Historial de operaciones:** consulta de faenas registradas mediante búsqueda y filtros.
- **Exportación de informes:** generación de documentos PDF y CSV para respaldar y consultar los registros.

## Flujo de usuario

El siguiente diagrama representa el recorrido principal del usuario dentro de AquaCheck, desde el acceso a la aplicación hasta la ejecución de los controles de seguridad, el registro de resultados y la consulta del historial de faenas.

<p align="center">
  <img src="docs/diseno/flujo-usuario-uml.png" width="100%" alt="Diagrama de flujo de usuario de AquaCheck" />
</p>

## Tecnologías utilizadas

| Tecnología | Aplicación en el proyecto |
|---|---|
| [Kotlin](https://kotlinlang.org/) | Lenguaje principal de desarrollo. |
| [Android Studio](https://developer.android.com/studio) | Entorno de desarrollo de la aplicación. |
| [Jetpack Compose](https://developer.android.com/compose) | Construcción de interfaces mediante componentes declarativos. |
| [Material 3](https://m3.material.io/) | Componentes visuales, estilos y diseño de la interfaz. |
| [Room](https://developer.android.com/training/data-storage/room) | Persistencia local de información mediante SQLite. |
| [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) | Administración del estado y lógica de presentación. |
| [StateFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-state-flow/) | Observación y actualización reactiva de información. |
| [Navigation Compose](https://developer.android.com/develop/ui/compose/navigation) | Navegación entre pantallas y flujos de la aplicación. |
| [KSP](https://kotlinlang.org/docs/ksp-overview.html) | Procesamiento de código utilizado por Room. |
| [JUnit](https://junit.org/junit4/) | Ejecución de pruebas unitarias. |
| [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) | Ejecución de operaciones asíncronas. |

## Arquitectura del proyecto

AquaCheck utiliza el patrón arquitectónico **MVVM (Model - View - ViewModel)**, complementado con el patrón Repository para separar las responsabilidades y organizar el acceso a los datos.

La aplicación se estructura de la siguiente manera:

```text
cl.aquacheck/
│
├── model/                 # Entidades y modelos de datos
│
├── data/
│   ├── local/             # Base de datos Room, DAO y conversores
│   └── repository/        # Acceso y administración de datos
│
├── viewmodel/             # Estado y lógica de presentación
│
├── navigation/            # Rutas y navegación de la aplicación
│
├── ui/
│   ├── auth/              # Inicio de sesión
│   ├── home/              # Pantalla principal
│   ├── faena/             # Flujo de pre y post chequeo
│   ├── historial/         # Historial y detalle de registros
│   ├── buzos/             # Registro y gestión de buzos
│   ├── cuenta/            # Información de la cuenta
│   ├── components/        # Componentes reutilizables
│   ├── theme/             # Tema, colores y tipografía
│   └── splash/            # Pantalla de inicio
│
├── util/                  # Validaciones, reglas y exportaciones
│
└── MainActivity.kt        # Punto de entrada de la aplicación
```

### Responsabilidades de las capas

| Capa | Responsabilidad |
|---|---|
| Model | Define las entidades y estructuras de datos. |
| View | Presenta las interfaces mediante Jetpack Compose. |
| ViewModel | Administra el estado y la lógica de presentación. |
| Repository | Centraliza el acceso y la gestión de los datos. |
| Local Data Source | Gestiona la persistencia mediante Room y SQLite. |

### Flujo de datos

La comunicación entre las capas sigue el siguiente recorrido:

```text
       VIEW
  Jetpack Compose
        │
        ▼
    VIEWMODEL
  StateFlow / State
        │
        ▼
   REPOSITORY
  Acceso a los datos
        │
        ▼
      ROOM
     SQLite
```

Esta separación permite mantener la interfaz independiente del almacenamiento, centralizar las reglas de negocio y facilitar el mantenimiento y las pruebas del proyecto.

## Persistencia de datos

AquaCheck utiliza **Room**, una biblioteca de persistencia de Android que permite almacenar y recuperar información localmente mediante SQLite.

La base de datos permite conservar los registros de la aplicación incluso después de cerrarla, facilitando la consulta de información histórica.

La implementación utiliza entidades y DAO (Data Access Objects) para organizar las operaciones de almacenamiento, actualización, eliminación y consulta de datos.

## Reglas de negocio y controles de seguridad

La aplicación incorpora reglas de negocio destinadas a verificar las condiciones necesarias para el desarrollo de una faena.

### Habilitación de buzos

La participación de un buzo considera diferentes antecedentes:

- Examen preocupacional vigente.
- Test de esfuerzo actualizado para mayores de 45 años.
- Evaluación de la escuela de buceo con un mínimo del 60 %.
- Ausencia de restricciones vigentes.
- Categoría compatible con la profundidad prevista.

### Checklist de seguridad

Los elementos críticos contemplan componentes relacionados con el suministro de aire respirable y la capacidad de rescate. Un incumplimiento en estos elementos afecta directamente el resultado de la evaluación.

### Evaluación de salud

Se consideran parámetros como temperatura, presión arterial, saturación de oxígeno, pulso y condiciones previas a la inmersión.

### Post-chequeo

Se verifican las condiciones posteriores de los buzos y parámetros de la inmersión, generando alertas cuando se superan los límites establecidos.

Las principales reglas se centralizan en `util/Reglas.kt`, mientras que los elementos del checklist se definen en `util/Catalogos.kt`.

## Instalación y ejecución

### Requisitos previos

Antes de ejecutar el proyecto, asegúrate de contar con:

- [Android Studio](https://developer.android.com/studio).
- [JDK 17](https://adoptium.net/).
- Android SDK 37.
- Un dispositivo Android o emulador compatible con Android 8.0 (API 26) o superior.
- Git, para clonar el repositorio.

### Clonar el repositorio

```bash
git clone https://github.com/sebarros/Project_AquaCheck.git
cd Project_AquaCheck
```

### Abrir el proyecto

1. Abre Android Studio.
2. Selecciona **Open**.
3. Selecciona la carpeta del proyecto que contiene `settings.gradle.kts`.
4. Espera a que Gradle sincronice las dependencias.
5. Selecciona un dispositivo Android o inicia un emulador.
6. Ejecuta la aplicación mediante **Run**.

### Compilación desde terminal

**Windows**

```bash
gradlew.bat assembleDebug
```

**Linux / macOS**

```bash
./gradlew assembleDebug
```

El APK de depuración se genera en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Pruebas

El proyecto incorpora pruebas unitarias mediante JUnit para comprobar el comportamiento de las reglas de negocio y las validaciones de seguridad.

Para ejecutar las pruebas:

**Windows**

```bash
gradlew.bat test
```

**Linux / macOS**

```bash
./gradlew test
```

Las pruebas se encuentran en:

```text
app/src/test/
```

## Contexto del proyecto

AquaCheck se desarrolla en el contexto de una problemática vinculada a AquaChile, donde los controles de seguridad previos y posteriores a las operaciones de buceo requieren una gestión organizada y registros confiables.

La solución busca contribuir a la digitalización de estos procedimientos, disminuyendo la dependencia de documentación física y facilitando el registro, consulta y seguimiento de la información.

El proyecto corresponde a una iniciativa académica de la asignatura **Desarrollo de Aplicaciones Móviles**, de Duoc UC, con enfoque en la aplicación práctica de tecnologías Android para resolver una necesidad identificada en un contexto organizacional real.

## Equipo de desarrollo

| Integrante | GitHub |
|---|---|
| Sebastián Barros | [@sebarros](https://github.com/sebarros) |
| Sebastián Mansilla | [@seba-l1g](https://github.com/seba-l1g) |
| Alonso Contreras | [@thealonsiiniix](https://github.com/thealonsiiniix) |

## Limitaciones actuales

- La aplicación utiliza una base de datos local Room (SQLite), sin sincronización con un servidor remoto.
- El inicio de sesión utiliza credenciales de demostración y no cuenta con un sistema de autenticación conectado a un servicio externo.
- La información almacenada permanece en el dispositivo y no se comparte automáticamente entre distintos usuarios o equipos.
- La captura de evidencias requiere un dispositivo con cámara compatible.
- La aplicación corresponde a un MVP académico y no constituye, por sí sola, un sistema de certificación o autorización real para ejecutar operaciones de buceo.

## Estado del proyecto

**Academic MVP · En desarrollo**

Desarrollado en el contexto de la asignatura **Desarrollo de Aplicaciones Móviles**, Duoc UC.