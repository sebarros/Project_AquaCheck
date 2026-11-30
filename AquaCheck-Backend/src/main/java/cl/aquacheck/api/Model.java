package cl.aquacheck.api;
import java.util.*;
import java.time.Instant;
public final class Model {
    private Model() {}
    public enum Categoria {
        BASICO, INTERMEDIO, PROFESIONAL;
        public int profundidad() {
            return switch (this) {
                case BASICO -> 20;
                case INTERMEDIO -> 36;
                case PROFESIONAL -> 40;
            };
        }
    }
    public enum Funcion { OPERATIVO, EMERGENCIA, ASISTENTE }
    public enum Estado { PENDIENTE, CUMPLE, OBSERVADO, NO_CUMPLE, NO_APLICA }
    public enum Resultado { CUMPLE, OBSERVADO, REQUIERE_REVISION }
    public enum Equipo { MALETA, FILTROS, ALETAS, CENSUS }
    public record Buzo(Long id, String nombre, Categoria categoria, String empresa, Integer edad, Boolean examenVigente,
        Boolean testEsfuerzo, Integer notaEscuela, String restriccion, Double imc) {}
    public record Centro(Long id, String nombre, String region) {
        public Centro(Long id, String nombre) {
            this(id, nombre, null);
        }
    }
    public record Participante(Long buzoId, Funcion funcion, Boolean saludRegistrada, Double temperatura,
        Integer sistolica, Integer diastolica, Integer saturacion, Integer pulso, Integer glicemia, Boolean sintomas,
        Boolean malDescanso, Boolean medicamentos, Boolean halito) {}
    public record Item(Long participanteId, String nombre, Estado estado, String observacion, UUID evidenciaId) {}
    public record Paso(String descripcion, String medidaControl, String riesgo) {
        public Paso(String descripcion, String medidaControl) {
            this(descripcion, medidaControl, null);
        }
    }
    public record Plan(String asistente, Integer tiempoPrevisto, String tabla, String referencia, Boolean revisada,
        List<String> confirmaciones, Integer limiteReferencia) {
        public Plan(String asistente, Integer tiempoPrevisto, String tabla, String referencia, Boolean revisada,
            List<String> confirmaciones) {
            this(asistente, tiempoPrevisto, tabla, referencia, revisada, confirmaciones, null);
        }
    }
    public record DatosFaena(Long centroId, String empresaBuceo, String supervisorBuceo, Integer profundidad,
        String tipoFaena, Boolean astEntiende, Boolean astPermisos, List<Paso> pasos, List<Participante> participantes,
        List<Item> items, Plan plan) {
        public DatosFaena(Long centroId, String empresaBuceo, String supervisorBuceo, Integer profundidad,
            String tipoFaena, Boolean astEntiende, Boolean astPermisos, List<Paso> pasos, List<Participante> participantes,
            List<Item> items) {
            this(centroId, empresaBuceo, supervisorBuceo, profundidad, tipoFaena, astEntiende, astPermisos,
                pasos, participantes, items, null);
        }
    }
    public record Bitacora(Long buzoId, Integer postProfundidad, Integer postTiempo, Integer postVelDescenso,
        Integer postVelAscenso, String postCondicion, String observaciones, String origen, Integer postSaturacion, Integer numero, Integer intervaloSuperficieMin) {
        public Bitacora(Long buzoId, Integer postProfundidad, Integer postTiempo, Integer postVelDescenso, Integer postVelAscenso, String postCondicion, String observaciones, String origen, Integer postSaturacion) {
            this(buzoId, postProfundidad, postTiempo, postVelDescenso, postVelAscenso, postCondicion, observaciones, origen, postSaturacion, null, null);
        }
        public Bitacora(Long buzoId, Integer postProfundidad, Integer postTiempo, Integer postVelDescenso,
            Integer postVelAscenso, String postCondicion, String observaciones, String origen) {
            this(buzoId, postProfundidad, postTiempo, postVelDescenso, postVelAscenso, postCondicion,
                observaciones, origen, null, null, null);
        }
    }
    public record Evaluacion(Resultado resultado, boolean aprobado, List<String> motivos) {}
    public record Faena(UUID id, Long version, DatosFaena datos, String supervisor, Instant creada, boolean cerrado,
        Evaluacion evaluacion, Instant cierre, List<Bitacora> bitacoras, String estadoRevision) {
        public Faena(UUID id, Long version, DatosFaena datos, String supervisor, Instant creada, boolean cerrado,
            Evaluacion evaluacion, Instant cierre, List<Bitacora> bitacoras) {
            this(id, version, datos, supervisor, creada, cerrado, evaluacion, cierre, bitacoras, null);
        }
    }
    public record Evidencia(UUID id, UUID faenaId, Equipo equipo, String nombreItem, Long participanteId,
        Instant fecha, String responsable, String estado, String tipo, UUID referenciaId, String observaciones) {}
    public record Alerta(UUID id, UUID faenaId, String motivo, Instant fecha, String responsable, String estado,
        Instant revisada, String revisadaPor) {}
    public record RegistroPost(UUID faenaId, Instant fecha, String responsable, List<Bitacora> bitacoras, String observacionSuperficie) {
        public RegistroPost(UUID faenaId, Instant fecha, String responsable, List<Bitacora> bitacoras) { this(faenaId, fecha, responsable, bitacoras, null); }
    }
    public record Intento(UUID id, UUID faenaId, Instant fecha, String responsable, Evaluacion evaluacion) {}
}
