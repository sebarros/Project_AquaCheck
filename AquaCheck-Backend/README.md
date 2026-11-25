# AquaCheck Backend

Servicio REST para el MVP académico de operaciones de buceo de AquaCheck. Java 21, Spring Boot, Maven, Spring Security, Spring Data JPA, H2 y Springdoc OpenAPI. No certifica ni autoriza inmersiones reales.

## Inicio local (Windows PowerShell)

Instala JDK 21 y Maven 3.9+, o abre la carpeta como proyecto Maven en IntelliJ IDEA y utiliza su Maven integrado. Configura contraseñas de desarrollo distintas (mínimo 8 caracteres) antes de arrancar:

```powershell
$env:SUPERVISOR_PASSWORD = 'CAMBIAR-supervisor-local'
$env:ADMIN_PASSWORD = 'CAMBIAR-admin-local'
mvn spring-boot:run
```

Las contraseñas mostradas son ejemplos, cámbialas. No se usan las claves locales `1234` de Android. Usuarios: `supervisor` (SUPERVISOR) y `admin` (ADMIN/jefe de centro). Las credenciales se reciben por HTTP Basic; usar exclusivamente en localhost o detrás de HTTPS. H2 persistente en `data/`, excluida de Git. Para PostgreSQL configurar `DB_URL`, `DB_USER` y `DB_PASSWORD` y crear la base previamente. La configuración `ddl-auto=update` es para el MVP; no es una estrategia de migraciones de producción.

Swagger: http://localhost:8080/swagger-ui/index.html — pulsa Authorize e ingresa las credenciales. OpenAPI: http://localhost:8080/v3/api-docs.

## Rutas

Prefijo `/api/v1`. Los catálogos contienen registros ficticios correspondientes al proyecto Android.

| Método | Ruta | Función |
|---|---|---|
| GET | /sesion | Login autenticado y rol |
| GET | /catalogos | Empresas, tipos y plantilla TPR-24 |
| GET, POST | /centros | Listado y creación |
| GET, PUT, DELETE | /centros/{id} | Detalle, cambio y eliminación si no se usa |
| GET, POST | /buzos | Listado (buscar opcional) y creación |
| GET, PUT, DELETE | /buzos/{id} | CRUD de ficha |
| GET, POST | /faenas | Listado y alta con UUID generado por cliente |
| GET, PUT, DELETE | /faenas/{id} | Detalle, edición con versión, borrar borrador sin auditoría |
| GET | /faenas/{id}/evaluacion | Semáforo calculado en servidor |
| POST | /faenas/{id}/cierre | Intento auditado de cierre; 409 si no es verde |
| GET | /faenas/{id}/intentos | Historial de intentos de cierre |
| GET, POST | /faenas/{id}/evidencias | Metadatos y carga multipart |
| GET | /faenas/{id}/evidencias/{fotoId}/archivo | Imagen real almacenada |
| GET, POST | /faenas/{id}/bitacora | Registro y consulta post-inmersión con sello de servidor |
| GET | /alertas | Alertas históricas (admin) |
| PUT | /alertas/{id}/revision | Marcar revisada (admin) |

Supervisor registra faenas. Admin gestiona catálogo y revisa alertas; ninguno puede forzar cierre. Los dos perfiles autenticados consultan los registros del MVP; modificaciones de faenas por su responsable o admin. Las imágenes requieren autenticación. No hay gestión de usuarios dinámica ni JWT. Usar solo datos ficticios.

## Prueba rápida

1. En Swagger autoriza como supervisor y consulta `/sesion`, `/centros` y `/buzos`.
2. POST `/faenas` con un UUID propio (ejemplo en `docs/faena-borrador.json`).
3. POST `/faenas/{id}/cierre` con `{"version":0}`. Debe devolver 409 con motivos, conservar el intento y crear alertas. GET de faena devuelve versión nueva.
4. Para una faena completa, usa la plantilla de `/catalogos` para registrar todos los ítems. Los 9 personales se repiten por cada buzo, y los 10 comunes se registran una vez. Los ítems críticos y hallazgos requieren foto vinculada al ítem. Subir además cuatro equipos obligatorios. Las referencias deben corresponder al mismo tipo de equipo de una faena anterior. Consultar GET evaluación, después POST cierre con versión actual.
5. Para una faena cerrada, registra bitácora. Valores estrictamente mayores que 24/9 generan alertas. Autoriza como admin y consulta `/alertas`.

## Arquitectura y límites

Un solo servicio modular con controladores separados y almacenamiento JPA de agregados JSON y evidencia binaria; no son microservicios desplegables separados ni un esquema relacional normalizado. El servidor define la plantilla y criticidad, obtiene fichas desde la BD, calcula el resultado y registra intentos. Los parámetros académicos de IMC son simulados y configurables mediante IMC_MIN e IMC_MAX; no representan criterios médicos reales. Edad, nota y signos vitales parten de las reglas Android y el anexo técnico; los parámetros alterados bloquean. Amarillo no autoriza. La vigencia de exámenes/test es un booleano simulado, no un certificado real. Las fotos se comprueban por firma JPEG/PNG y asociación, no se verifica su contenido ni se realiza clasificación visual. La comparación se ofrece mediante referencia a una inspección previa, falta la interfaz Android. La versión de agregado ayuda a detectar conflictos; no es una cola offline completa. Autenticación de dos cuentas y catálogo inicial adecuados solo para una instancia académica de prueba; antes de desplegar múltiples instancias revisar concurrencia, migraciones, permisos y gestión de usuarios.

## Pruebas

```powershell
mvn clean verify
```

JaCoCo generará `target/site/jacoco/index.html` si la ejecución tiene éxito. No se acredita ningún porcentaje. Los casos de lógica Java se ejecutaron sin dependencias Spring y están en `docs/pruebas-java.log`; los tests JUnit y MockMvc quedan pendientes de ejecución Maven. Ver `docs/VERIFICACION.md`.

La app Android no fue modificada en esta etapa. Ver `docs/RETROFIT.md` para el contrato de integración. La cobertura >90% de ViewModel/Repository, Compose UI Test, API externa, sincronización y APK siguen pendientes.
