package cl.aquacheck.api;
import java.util.*;
import static cl.aquacheck.api.Model.*;
final class PostPolicy {
    static List<String> validar(List<Bitacora> registros, DatosFaena f) {
        var errores = new ArrayList<String>();
        var grupos = new LinkedHashMap<Long,List<Bitacora>>();
        var ids = new HashSet<Long>();
        for (var p : Reglas.lista(f.participantes())) ids.add(p.buzoId());
        if (registros == null || registros.isEmpty() || registros.size() > 500) return List.of("Bitácora vacía o demasiado extensa");
        for (var b : registros) {
            if (b == null || !ids.contains(b.buzoId())) { errores.add("Participante ajeno a la faena"); continue; }
            grupos.computeIfAbsent(b.buzoId(), k -> new ArrayList<>()).add(b);
        }
        for (var p : f.participantes()) {
            var lista = grupos.get(p.buzoId());
            if (lista == null) { errores.add("Falta registrar participación: " + p.buzoId()); continue; }
            for (int i=0; i<lista.size(); i++) {
                var b = lista.get(i);
                boolean superficie = "No realizó inmersión".equals(b.postCondicion());
                boolean legado = b.numero() == null && lista.size() == 1;
                if (!List.of("Sin novedad", "Molestias leves", "Requiere atención", "No realizó inmersión").contains(Objects.toString(b.postCondicion(), ""))) errores.add("Condición inválida");
                if (!Set.of("CENSUS", "SIMULACION", "MANUAL").contains(Objects.toString(b.origen(), ""))) errores.add("Origen inválido");
                if (Objects.toString(b.observaciones(), "").length() > 1000) errores.add("Observación demasiado larga");
                if (superficie) {
                    if (lista.size()!=1 || b.postProfundidad()!=null || b.postTiempo()!=null || b.postVelDescenso()!=null || b.postVelAscenso()!=null || (!legado && b.postSaturacion()!=null) || b.intervaloSuperficieMin()!=null || (!legado && !Objects.equals(b.numero(),0))) errores.add("Quien permaneció en superficie no registra métricas de inmersión");
                    continue;
                }
                if (p.funcion()==Funcion.ASISTENTE) errores.add("El asistente de superficie no debe registrar inmersiones en esta faena");
                if (!legado && !Objects.equals(b.numero(), i+1)) errores.add("Numeración de inmersiones incorrecta");
                if (i>0 && !Reglas.rango(b.intervaloSuperficieMin(), 0, 10080)) errores.add("Falta intervalo en superficie");
                if (i==0 && b.intervaloSuperficieMin()!=null && !Reglas.rango(b.intervaloSuperficieMin(),0,10080)) errores.add("Intervalo inválido");
                if (!Reglas.rango(b.postProfundidad(),1,100) || !Reglas.rango(b.postTiempo(),1,600) || !Reglas.rango(b.postVelDescenso(),0,100) || !Reglas.rango(b.postVelAscenso(),0,100)) errores.add("Datos de inmersión incompletos o fuera del rango de registro");
                if (b.postSaturacion()!=null && !Reglas.rango(b.postSaturacion(),50,100)) errores.add("Saturación inválida");
                if (!"Sin novedad".equals(b.postCondicion()) && Objects.toString(b.observaciones(), "").strip().length()<5) errores.add("Describe la novedad");
            }
        }
        return errores;
    }
}
