package cl.aquacheck.api;
import java.util.*;
import static cl.aquacheck.api.Model.*;
final class PlanInmersion {
    static final String REFERENCIA = "A-42/002; aire, nivel del mar, sin inmersiones previas declaradas en 24 h; revisión profesional requerida.";
    static final String FUENTE = "https://www.directemar.cl/directemar/site/docs/20191011/20191011095847/circular_a_42_002_actualizada_feb_2022.pdf";
    private static final int[][] AMERICANA = {{15,1102}, {18,371}, {21,232}, {24,163}, {27,125}, {30,92}, {33,74}, {36,63}, {42,48}, {48,39}, {54,33}, {60,25}, {66,20}, {72,15}, {78,12}, {84,10}};
    private static final int[][] ESPANOLA = {{21,310}, {24,200}, {30,100}, {36,60}, {42,50}, {48,40}, {54,30}, {60,25}, {66,20}, {72,15}, {78,10}, {84,10}};
    static Integer limite(Integer profundidad, String tabla) {
        if (profundidad == null || profundidad < 1 || profundidad > 40) return null;
        int[][] filas;
        if ("AMERICANA".equals(tabla) && profundidad > 6) filas = AMERICANA;
        else if ("ESPANOLA".equals(tabla) && profundidad > 9) filas = ESPANOLA;
        else return null;
        for (var fila : filas) if (profundidad * 2 <= fila[0]) return fila[1];
        return null;
    }
    static List<String> desviaciones(Bitacora b, DatosFaena f) {
        var a = new ArrayList<String>();
        if (b.postProfundidad() == null || b.postTiempo() == null) return a;
        var p = f.plan();
        Integer max = p == null ? null : limite(b.postProfundidad(), p.tabla());
        if (max == null) a.add("Fuera del alcance de la referencia automática; requiere revisión profesional");
        else if (b.postTiempo() > max) a.add("Tiempo de fondo superior al límite tabulado sin descompresión");
        if (p != null && p.tiempoPrevisto() != null && b.postTiempo() > p.tiempoPrevisto()) a.add("Tiempo superior al plan");
        if (b.postVelAscenso() != null && b.postVelAscenso() != 9) a.add("Ascenso distinto de la referencia nominal de 9 m/min; revisar perfil");
        if ((b.numero() != null && b.numero() > 1) || b.intervaloSuperficieMin() != null) a.add("Inmersión adicional: requiere revisión de nitrógeno residual e intervalo en superficie");
        if (b.postCondicion() != null && !List.of("Sin novedad", "No realizó inmersión").contains(b.postCondicion())) a.add("Novedad de salud posterior a la inmersión");
        return a;
    }
}
