package cl.aquacheck.api;
import java.util.*;
import static cl.aquacheck.api.Model.*;
import static cl.aquacheck.api.CasosReglas.*;
public class CasosLimites {
    public static void main(String[] args) {
        var d = datos(PS, ITEMS);
        for (double[] v:new double[][] {
            { 0, 30 }, { 30, 20 }, { Double.NaN, 30 }, { 18, Double.POSITIVE_INFINITY }
            }) {
            boolean rechazado = false;
            try {
                new Reglas(v[0], v[1]);
            } catch (IllegalArgumentException e) { rechazado = true;
            }comprobar(rechazado, "Rangos IMC inválidos: " + Arrays.toString(v));
        }
        var sinAst = new DatosFaena(null, "", "", 0, "", false, false, null, null, null);
        comprobar(!R.evaluar(sinAst, BUZOS, FOTOS).aprobado(), "Faena y AST vacíos");
        comprobar(!R.evaluar(d, Map.of(), FOTOS).aprobado(), "Buzos ajenos al catálogo");
        var incompleto = new Participante(1L, Funcion.OPERATIVO, false, null, null, null, null, null,
            null, null, null, null, null);
        comprobar(R.evaluar(datos(List.of(incompleto, PS.get(1)), ITEMS), BUZOS, FOTOS).motivos().stream().anyMatch(s -> s.contains("salud o encuesta incompleta")),
            "Encuesta incompleta");
        comprobar(R.evaluar(datos(List.of(persona(1, Funcion.OPERATIVO, false, 90), PS.get(1)), ITEMS),
                BUZOS, FOTOS).motivos().stream().anyMatch(s -> s.contains("parámetros críticos")), "Salud crítica");
        var primera = ITEMS.getFirst();
        for (Estado estado:List.of(Estado.PENDIENTE, Estado.NO_APLICA, Estado.OBSERVADO)) {
            var items = new ArrayList<>(ITEMS);
            items.set(0, new Item(primera.participanteId(), primera.nombre(), estado, "", null));
            comprobar(!R.evaluar(datos(PS, items), BUZOS, FOTOS).aprobado(), "Ítem no completo: " + estado);
        }
        var duplicados = new ArrayList<>(ITEMS);
        duplicados.add(primera);
        comprobar(!R.evaluar(datos(PS, duplicados), BUZOS, FOTOS).aprobado(), "Checklist duplicado");
        comprobar(!R.evaluar(d, BUZOS, FOTOS.stream().filter(e -> !"Equipo de buceo".equals(e.nombreItem())).toList()).aprobado(),
            "Foto general faltante");
        comprobar(R.alarmas(new Bitacora(1L, 21, 30, null, null, "Sin novedad", "", "SIMULACION"), 20,
                Categoria.BASICO).size() == 1, "Profundidad superior al límite");
        comprobar(R.alarmas(new Bitacora(1L, null, null, null, null, "Sin novedad", "", "SIMULACION"),
                20, Categoria.BASICO).isEmpty(), "Bitácora sin velocidad ni profundidad");
        comprobar(Categoria.PROFESIONAL.profundidad() == 40 && Categoria.INTERMEDIO.profundidad() == 36 && Categoria.BASICO.profundidad() == 20,
            "Categorías y límites académicos");
    }
}
