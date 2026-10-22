# AquaCheck 🌊

### Sistema móvil para la gestión de pre y post chequeos de seguridad en operaciones de buceo

AquaCheck es un MVP académico orientado a digitalizar y centralizar el proceso de control de seguridad previo y posterior a una operación de buceo. Busca reemplazar registros manuales y facilitar la trazabilidad de las faenas.

## Caso de uso

El **Supervisor de Buceo** registra la faena, completa el checklist basado en TPR-24, agrega observaciones y evidencias, registra parámetros preventivos ficticios y guarda el resultado del chequeo.

El **Administrador** puede consultar el historial y revisar el detalle de las operaciones registradas.

El buzo no utiliza directamente la aplicación.

## Pantallas

1. Inicio de sesión
2. Menú principal
3. Nuevo pre-chequeo
4. Checklist TPR-24 (grilla de 2 columnas; opciones Cumple / Observaciones / No cumple; foto obligatoria por ítem)
5. Salud del buzo
6. Resultado del pre-chequeo
7. Confirmación de registro (descarga en PDF o CSV)
8. Post-chequeo
9. Historial
10. Detalle del registro (descarga y botón para volver al inicio)

## Flujo

```text
Login
  ↓
Inicio
  ↓
Nuevo pre-chequeo
  ↓
Checklist TPR-24 (con fotos)
  ↓
Salud del buzo
  ↓
Resultado
  ↓
Confirmación
  ↓
Detalle / Historial
  ↓
Post-chequeo
```

## Tecnologías

- Kotlin
- Android
- Jetpack Compose
- Material Design 3
- Navigation Compose
- MVVM + StateFlow
- Room
- Cámara y galería mediante Activity Result APIs; descarga de informes (PDF/CSV) en Descargas con MediaStore
- Coil para visualizar evidencias
- Git y GitHub

## Identidad visual

La interfaz utiliza una identidad propia de AquaCheck basada en la propuesta del proyecto:

- Azul principal: `#006B8F`
- Turquesa: `#00A6A6`
- Fondo: `#F5F7F8`
- Texto: `#1F2933`
- Verde: `#22C55E`
- Rojo: `#EF4444`

El diseño prioriza una interfaz clara, sobria y rápida para uso en terreno.

## Datos de demostración

```text
Supervisor: supervisor / 1234
Administrador: admin / 1234
```

Todos los datos utilizados por el MVP son ficticios.

## Alcance académico

La aplicación no emite autorizaciones reales de buceo, diagnósticos médicos ni decisiones operacionales. Los parámetros preventivos y reglas de resultado son simulados exclusivamente para demostrar el funcionamiento del MVP.
