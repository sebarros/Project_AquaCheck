package cl.aquacheck.api;
import java.time.*;
import java.util.*;
import static cl.aquacheck.api.Model.*;
 
final class AutorizacionPolicy {
    static final String SITPORT = "https://sitport.directemar.cl/#/general";
    static final String TABLAS = "https://www.directemar.cl/directemar/site/docs/20210827/20210827121836/8330_1_160821_directemar.pdf";
    record Puerto(Long centroId, String estado, String motivo, String responsable, Instant fecha) {}
    static boolean puertoVigente(Puerto p, Instant ahora) {
        return p != null && "SIN_RESTRICCION".equals(p.estado()) && p.fecha() != null && !p.fecha().isAfter(ahora) && p.fecha().plus(Duration.ofHours(4)).isAfter(ahora);
    }
    static boolean autorizar(Faena f, String ultimo, Puerto p, Instant ahora) {
        return f != null && !f.cerrado() && f.evaluacion() != null && f.evaluacion().aprobado() && f.evaluacion().resultado() == Resultado.CUMPLE && !Set.of("RECHAZADA",
            "CORRECCION_SOLICITADA").contains(ultimo) && p != null && Objects.equals(p.centroId(), f.datos().centroId()) && puertoVigente(p,
            ahora);
    }
    static String impedimentoPuerto(Puerto p, Long centroId, Instant ahora) {
        if (p == null || !Objects.equals(p.centroId(), centroId) || "DESCONOCIDO".equals(p.estado())) return "Falta comprobar el estado del puerto en SITPORT";
        if ("RESTRINGIDO".equals(p.estado())) return "El puerto tiene una restricción registrada. Consulta la Autoridad Marítima";
        if (!puertoVigente(p, ahora)) return "La comprobación portuaria no está vigente. Consulta SITPORT nuevamente";
        return null;
    }
    static boolean referenciaValida(String referencia) {
        return referencia != null && referencia.strip().length() >= 8 && referencia.length() <= 1000;
    }
    static Puerto declaracion(Long centroId, String referencia, String responsable, Instant ahora) {
        if (!referenciaValida(referencia)) throw new IllegalArgumentException("Indica la referencia de la consulta oficial");
        return new Puerto(centroId, "SIN_RESTRICCION", referencia.strip(), responsable, ahora);
    }
    static String nombre(String s) {
        return s == null?"":s.strip().toLowerCase(Locale.ROOT);
    }
    static List<String> validarPlan(DatosFaena f, Map<Long, Buzo> buzos) {
        var errores = new ArrayList<String>();
        var p = f.plan();
        if (p == null) {
            return List.of("Falta planificación y dotación V2; usa la APK actualizada");
        }
        var participantes = Reglas.lista(f.participantes());
        var nombres = new HashSet<String>();
        nombres.add(nombre(f.supervisorBuceo()));
        boolean v5 = List.of(List.of("EQUIPO_CONFIRMADO_V5"), List.of("EQUIPO_CONFIRMADO_V6")).contains(Reglas.lista(p.confirmaciones()));
        if (!v5) nombres.add(nombre(p.asistente()));
        if (nombres.size() != (v5 ? 1 : 2) || nombres.contains("") || participantes.stream().filter(Objects::nonNull).filter(x -> x.funcion() == Funcion.OPERATIVO).count()<2 || participantes.stream().filter(Objects::nonNull).filter(x -> x.funcion() == Funcion.EMERGENCIA).count() != 1 || participantes.stream().filter(Objects::nonNull).map(Participante::buzoId).distinct().count() != participantes.size())errores.add("Dotación mínima: supervisor, asistente, dos operativos y un buzo de emergencia distintos");
        for (var persona:participantes) {
            if (persona == null || persona.funcion() == null || persona.buzoId() == null || !buzos.containsKey(persona.buzoId()) || !nombres.add(nombre(buzos.get(persona.buzoId()).nombre())))errores.add("Integrantes repetidos o no registrados");
        }
        if (v5 && (participantes.stream().filter(Objects::nonNull).filter(x -> x.funcion() == Funcion.ASISTENTE && buzos.containsKey(x.buzoId()) && nombre(buzos.get(x.buzoId()).nombre()).equals(nombre(p.asistente()))).count() != 1 || participantes.stream().filter(Objects::nonNull).filter(x -> x.funcion() == Funcion.ASISTENTE).count() != 1)) errores.add("Asistente de superficie no coincide con la dotación");
        if (!v5 && participantes.stream().filter(Objects::nonNull).anyMatch(x -> x.funcion() == Funcion.ASISTENTE)) errores.add("Actualiza plantilla de dotación");
        var confirmaciones = Reglas.lista(p.confirmaciones());
        if (confirmaciones.equals(List.of("EQUIPO_CONFIRMADO_V4")) && buzos.values().stream().noneMatch(x -> nombre(x.nombre()).equals(nombre(p.asistente())) && Objects.equals(x.empresa(), f.empresaBuceo()))) errores.add("Asistente de superficie no registrado en la empresa");
        var confirmados = new HashSet<String>();
        confirmaciones.forEach(x -> confirmados.add(nombre(x)));
        if (!v5 && !confirmaciones.equals(List.of("EQUIPO_CONFIRMADO_V3")) && !confirmaciones.equals(List.of("EQUIPO_CONFIRMADO_V4")) && (!nombres.equals(confirmados) || confirmaciones.size() != nombres.size()))errores.add("Falta confirmación del equipo en el AST");
        if (!Reglas.rango(p.tiempoPrevisto(), 1, 600) || !Set.of("ESPANOLA", "AMERICANA").contains(Objects.toString(p.tabla(),
                "")) || !Reglas.texto(p.referencia()) || p.referencia().strip().length()<8 || !Reglas.si(p.revisada()) || !Reglas.rango(p.limiteReferencia(),
                1, v5 ? 1102 : 600) || p.tiempoPrevisto() == null || p.limiteReferencia() == null || p.tiempoPrevisto()>p.limiteReferencia())errores.add("Planificación incompleta: tiempo, tabla y revisión documentada");
        if (v5) {
            Integer limite = PlanInmersion.limite(f.profundidad(), p.tabla());
            if (limite == null || !Objects.equals(limite, p.limiteReferencia()) || !PlanInmersion.REFERENCIA.equals(p.referencia()) || p.tiempoPrevisto() == null || p.tiempoPrevisto() > limite) errores.add("Plan fuera de referencia oficial o revisión no declarada");
        }
        return errores;
    }
    static boolean superaPlan(Bitacora b, Plan p) {
        return p != null && p.tiempoPrevisto() != null && b.postTiempo() != null && b.postTiempo()>p.tiempoPrevisto();
    }
    private AutorizacionPolicy() {}
}
