# Verificación real

- Java 21 disponible. Se ejecutó `javac` con Model, Checklist, Reglas y CasosReglas y se ejecutó la clase CasosReglas. Los 12 escenarios finalizaron correctamente; ver log.
- Maven no está instalado (`mvn: command not found`); la conexión a repo.maven.apache.org falló por DNS. No fue posible ejecutar Maven, Spring Boot, JPA, Swagger, MockMvc, JUnit ni JaCoCo. Los endpoints y configuración son código entregado, no servicios verificados. No se afirma que la compilación completa sea exitosa.
- La fuente Android usada como referencia fue AquaCheck_Rediseno.zip. No se modificó Android, no se generó APK ni se comprobó cobertura Android.
