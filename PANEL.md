# AquaCheck · Panel administrativo
Copiar la carpeta AquaCheck-Backend de este parche sobre la carpeta del mismo nombre del repositorio existente. No reemplazar Android, gradle.properties ni render.yaml. Si SecurityConfig.java tuvo cambios posteriores, integrar manualmente la regla ADMIN de este parche en vez de sobrescribirlos.

El panel es de solo lectura. Abre https://TU-SERVICIO-OPERACIONES.onrender.com/admin e inicia sesión en el diálogo HTTP Basic con usuario admin y la contraseña ADMIN_PASSWORD configurada en Render. No se guardan contraseñas en el navegador mediante JavaScript. Para cambiar de sesión, cerrar el navegador o utilizar una ventana privada. No usar datos reales.

Compila con mvn clean verify en AquaCheck-Backend. Sube los cambios y verifica el nuevo despliegue de operaciones. Comprueba acceso con admin, rechazo 403 con supervisor, listado de faenas, detalle de una evidencia y actualización de datos. Los catálogos se recuperan a través del gateway existente. Si hay servicios suspendidos, reintentar. El panel muestra datos sincronizados y no aprueba ni edita registros.

Verificación en este entorno: node --check panel.js correcto. No se ejecutó Maven ni se comprobó el despliegue real; se requiere verificarlo en el entorno del usuario.
