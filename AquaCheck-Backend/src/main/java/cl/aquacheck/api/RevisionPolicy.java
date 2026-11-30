package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import java.util.Objects;
final class RevisionPolicy {
    static boolean visible(String role, String user, long center, Faena f) {
        return switch (role) {
            case "ADMIN" -> true;
            case "JEFE_CENTRO" -> Objects.equals(f.datos().centroId(), center);
            case "SUPERVISOR" -> Objects.equals(f.supervisor(), user);
            default -> false;
        };
    }
    static String estado(Faena f, String ultimo) {
        if (f.cerrado() && f.datos().plan() == null)return "CONFORME";
        if (f.cerrado()) {
            if (f.bitacoras() != null && !f.bitacoras().isEmpty()) return "FINALIZADA";
            if ("INICIO_OPERACION".equals(ultimo)) return "EN_EJECUCION";
            if ("FIN_OPERACION".equals(ultimo)) return "POST_PENDIENTE";
            return "AUTORIZADA";
        }
        if ("RECHAZADA".equals(ultimo))return ultimo;
        if (f.evaluacion() == null)return "EN_PROCESO";
        if (f.evaluacion().resultado() == Resultado.REQUIERE_REVISION)return "BLOQUEADA";
        return "CORRECCION_SOLICITADA".equals(ultimo)?ultimo:"PENDIENTE_REVISION";
    }
    static boolean itemCorregible(Item a, Item b) {
        return a != null && b != null && (a.estado() == Estado.OBSERVADO || a.estado() == Estado.NO_CUMPLE) && Checklist.todas().stream().anyMatch(t -> t.nombre().equals(a.nombre()) && !t.critico()) && b.estado() == Estado.CUMPLE && Objects.equals(a.nombre(),
            b.nombre()) && Objects.equals(a.participanteId(), b.participanteId()) && Objects.equals(a.evidenciaId(),
            b.evidenciaId()) && b.observacion() != null && b.observacion().trim().length() >= 5;
    }
    static boolean corregible(Faena f, String ultimo) {
        return !f.cerrado() && f.evaluacion() != null && f.evaluacion().resultado() == Resultado.OBSERVADO && "CORRECCION_SOLICITADA".equals(ultimo);
    }
}
