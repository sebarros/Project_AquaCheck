# Despliegue AquaCheck en Render

## GitHub
Copiar los archivos de esta versión al repositorio existente, conservando `.git` y tus cambios posteriores. Revisar que no exista `**/data/` en ningún `.gitignore` aplicable a Android. No subir secretos. Este ZIP parte del proyecto integrado anterior, no de tu repositorio actual.

## Render (dos servicios, una base con esquemas separados)
1. Iniciar sesión en https://dashboard.render.com/ con GitHub. New > Blueprint, seleccionar el repositorio y la rama correcta. El archivo `render.yaml` debe estar en la raíz.
2. Revisar que los dos Web Services y PostgreSQL estén en plan Free. Introducir las mismas contraseñas de supervisor y admin en ambos servicios, diferentes entre sí y de al menos 8 caracteres. Usar solo datos ficticios y compartir solo las credenciales de supervisor para pruebas.
3. Para `CATALOGO_URL` y `OPERACIONES_URL` introducir inicialmente `http://localhost:10000` como valor temporal. No realizar operaciones hasta actualizar ambas URLs.
4. Aplicar el Blueprint. Una vez creados, copiar las URL HTTPS reales que muestra Render. En Environment de operaciones cambiar `CATALOGO_URL` a la URL de catálogo; en Environment de catálogo cambiar `OPERACIONES_URL` a la URL de operaciones. Guardar y redesplegar ambos. No usar las URLs de ejemplo como si existieran.
5. Abrir `/swagger-ui/index.html` en cada URL. En Authorize utilizar las credenciales definidas. Probar GET `/api/v1/sesion` y `/api/v1/buzos` en catálogo y GET `/api/v1/faenas` en operaciones. Probar también una faena con evidencias y verificar persistencia y bloqueo. Los datos locales H2 no se migran automáticamente.
6. En `AquaCheck-Android/gradle.properties` reemplazar cualquier URL local por las URLs HTTPS reales (con barra final):

```properties
AQUACHECK_API_URL=https://URL-REAL-OPERACIONES.onrender.com/
AQUACHECK_CATALOGO_URL=https://URL-REAL-CATALOGO.onrender.com/
```

7. Sincronizar Gradle, generar APK debug y probar desde datos móviles. Para la entrega generar release firmada con tu propia llave, sin publicarla. La versión release ya requiere HTTPS.

## Límites y verificación
- Render Free: 750 horas de instancia compartidas al mes, suspensión por inactividad, PostgreSQL gratuito expira a los 30 días. Los dos servicios consumen horas por separado. Consultar https://render.com/docs/free.
- Los esquemas separan las tablas, pero comparten servidor y credenciales de base de datos: no equivalen a dos bases independientes. Para aislamiento estricto usar bases y usuarios separados (puede tener costo).
- Se mantiene H2 para ejecución local. Render usa PostgreSQL y el perfil adicional `render`. El cliente Android tiene tiempos de espera más amplios para arranques en frío; no garantiza que todas las solicitudes tengan éxito al primer intento.
- No se ha compilado ni desplegado esta versión en Render desde este entorno. La compilación Docker ejecutará `mvn clean verify`; comprobar logs, Swagger, PostgreSQL y APK antes de dar por funcional el despliegue.
