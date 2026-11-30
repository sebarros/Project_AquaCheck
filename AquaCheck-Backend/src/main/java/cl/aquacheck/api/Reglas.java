package cl.aquacheck.api;
import java.util.*;
import static cl.aquacheck.api.Model.*;
public final class Reglas {
    private final double imcMin, imcMax;
    public Reglas(double min, double max) {
        if (!Double.isFinite(min) || !Double.isFinite(max) || min <= 0 || max <= min)throw new IllegalArgumentException("Rangos IMC inválidos");
        imcMin = min;
        imcMax = max;
    }
    static boolean si(Boolean b) {
        return Boolean.TRUE.equals(b);
    }
    static boolean texto(String s) {
        return s != null && !s.isBlank();
    }
    static boolean rango(Integer n, int min, int max) {
        return n != null && n >= min && n <= max;
    }
    static <T> List<T> lista(List<T> l) {
        return l == null?List.of():l;
    }
    public Evaluacion evaluar(DatosFaena f, Map<Long, Buzo> buzos, List<Evidencia> fotos) {
        List<String> rojos = new ArrayList<>(), amarillos = new ArrayList<>();
        if (f.centroId() == null || !texto(f.empresaBuceo()) || !texto(f.supervisorBuceo()) || !rango(f.profundidad(),
                1, 40)) rojos.add("Datos de faena incompletos");
        if (!texto(f.tipoFaena()) || !si(f.astEntiende()) || !si(f.astPermisos()) || lista(f.pasos()).size()<3 || lista(f.pasos()).size()>8 || lista(f.pasos()).stream().anyMatch(p -> p == null || !texto(p.descripcion()) || !texto(p.medidaControl()) || p.descripcion().trim().length()<5 || p.medidaControl().trim().length()<5)) rojos.add("AST incompleto");
        var ps = lista(f.participantes());
        if (f.plan() == null && (ps.size() != 2 || ps.stream().filter(p -> p != null && p.funcion() == Funcion.OPERATIVO).count() != 1 || ps.stream().filter(p -> p != null && p.funcion() == Funcion.EMERGENCIA).count() != 1 || ps.stream().filter(Objects::nonNull).map(Participante::buzoId).distinct().count() != 2)) rojos.add("Se requieren dos buzos distintos: operativo y emergencia");
        if (f.plan() != null) {
            rojos.addAll(AutorizacionPolicy.validarPlan(f, buzos));
            if (lista(f.pasos()).stream().anyMatch(p -> p == null || !texto(p.riesgo()) || p.riesgo().strip().length()<5))rojos.add("Falta identificación del riesgo en AST");
        }
        for (var p:ps) {
            if (p == null) {
                rojos.add("Participante inválido");
                continue;
            }
            var b = p.buzoId() == null?null:buzos.get(p.buzoId());
            if (b == null) {
                rojos.add("Buzo no registrado");
                continue;
            }
            String n = b.nombre() + ": ";
            if (!rango(b.edad(), 18, 70) || !si(b.examenVigente()) || !rango(b.notaEscuela(), 60, 100) || texto(b.restriccion())) rojos.add(n + "antecedentes no habilitados");
            if (b.edad() != null && b.edad()>45 && !si(b.testEsfuerzo())) rojos.add(n + "test de esfuerzo no vigente");
            if (b.imc() == null || !Double.isFinite(b.imc()) || b.imc()<imcMin || b.imc()>imcMax) rojos.add(n + "IMC fuera de parámetros configurados o faltante");
            if (!Objects.equals(b.empresa(), f.empresaBuceo()) || b.categoria() == null || f.profundidad() == null || (p.funcion() != Funcion.ASISTENTE && f.profundidad()>b.categoria().profundidad())) rojos.add(n + "empresa o categoría incompatible");
            salud(p, n, rojos, amarillos);
        }
        for (var t:Checklist.para(f)) {
            if (t.porBuzo()) {
                for (var p:ps) if (p != null && p.funcion() != Funcion.ASISTENTE) item(t, p.buzoId(), f, fotos, rojos, amarillos);
            }
            else item(t, null, f, fotos, rojos, amarillos);
        }
        for (var e:Equipo.values()) if (fotos.stream().noneMatch(x -> x.equipo() == e)) rojos.add("Falta evidencia obligatoria: " + e);
        for (var nombre:List.of("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado")) if (fotos.stream().noneMatch(x -> Objects.equals(x.nombreItem(),
                nombre))) rojos.add("Falta evidencia general: " + nombre);
        var resultado = !rojos.isEmpty()?Resultado.REQUIERE_REVISION:!amarillos.isEmpty()?Resultado.OBSERVADO:Resultado.CUMPLE;
        rojos.addAll(amarillos);
        return new Evaluacion(resultado, resultado == Resultado.CUMPLE, List.copyOf(rojos));
    }
    private void item(Checklist.Plantilla t, Long buzo, DatosFaena f, List<Evidencia> fotos, List<String> r,
        List<String> a) {
        var encontrados = lista(f.items()).stream().filter(Objects::nonNull).filter(i -> Objects.equals(i.nombre(),
                t.nombre()) && Objects.equals(i.participanteId(), buzo)).toList();
        String n = t.nombre() + (buzo == null?"":" (buzo " + buzo + ")");
        if (encontrados.size() != 1) {
            r.add("Ítem faltante o duplicado: " + n);
            return;
        }
        var i = encontrados.getFirst();
        if (i.estado() == null || i.estado() == Estado.PENDIENTE || i.estado() == Estado.NO_APLICA) {
            r.add("Ítem sin evaluar: " + n);
            return;
        }
        if (i.estado() == Estado.NO_CUMPLE && t.critico())r.add("Incumplimiento crítico: " + n);
        else if (i.estado() != Estado.CUMPLE)a.add("Revisión: " + n);
        if (i.estado() != Estado.CUMPLE && (!texto(i.observacion()) || i.observacion().trim().length()<5))r.add("Falta observación: " + n);
        if ((t.critico() || i.estado() != Estado.CUMPLE) && fotos.stream().noneMatch(e -> Objects.equals(e.id(),
                i.evidenciaId()) && Objects.equals(e.nombreItem(), t.nombre()) && Objects.equals(e.participanteId(),
                buzo)))r.add("Falta foto del ítem: " + n);
    }
    private void salud(Participante p, String n, List<String> r, List<String> a) {
        if (!si(p.saludRegistrada()) || p.temperatura() == null || !Double.isFinite(p.temperatura()) || p.temperatura()<33 || p.temperatura()>43 || !rango(p.sistolica(),
                70, 250) || !rango(p.diastolica(), 40, 150) || p.diastolica() >= p.sistolica() || !rango(p.saturacion(),
                50, 100) || !rango(p.pulso(), 30, 220) || p.sintomas() == null || p.malDescanso() == null || p.medicamentos() == null || p.halito() == null || (p.glicemia() != null && !rango(p.glicemia(),
                20, 600))) {
            r.add(n + "salud o encuesta incompleta");
            return;
        }
        if (p.saturacion()<92 || p.sistolica() >= 160 || p.diastolica() >= 100 || p.pulso()<45 || p.pulso()>120 || p.temperatura() >= 38 || p.temperatura()<35 || (p.glicemia() != null && (p.glicemia()<70 || p.glicemia() >= 200)) || si(p.halito()) || si(p.sintomas()))r.add(n + "parámetros críticos de salud");
        else if (p.saturacion()<95 || p.sistolica() >= 140 || p.diastolica() >= 90 || p.pulso()<55 || p.pulso()>100 || p.temperatura() >= 37.5 || p.temperatura()<35.5 || (p.glicemia() != null && p.glicemia() >= 140))r.add(n + "parámetros configurados alterados");
        if (si(p.malDescanso()) || si(p.medicamentos()))a.add(n + "encuesta preventiva requiere revisión");
    }
    public List<String> alarmas(Bitacora b, int prevista, Categoria categoria) {
        List<String> a = new ArrayList<>();
        if (b.postVelDescenso() != null && b.postVelDescenso()>24)a.add("Descenso superior a 24 m/min");
        if (b.postVelAscenso() != null && b.postVelAscenso()>9)a.add("Ascenso superior a 9 m/min");
        if (b.postProfundidad() != null && (b.postProfundidad()>prevista || b.postProfundidad()>categoria.profundidad()))a.add("Profundidad superior a la prevista o categoría");
        return a;
    }
}
