package cl.aquacheck.api;
import java.util.*;
import java.time.Instant;
import static cl.aquacheck.api.Model.*;
public class CasosV5 {
    static int n;
    static void test(boolean ok, String msg) { if(!ok) throw new AssertionError(msg); n++; System.out.println("OK: " + msg); }
    static Bitacora agua(long id, int numero, Integer intervalo, int prof, int min) { return new Bitacora(id,prof,min,24,9,"Sin novedad","","MANUAL",null,numero,intervalo); }
    static Bitacora superficie(long id) { return new Bitacora(id,null,null,null,null,"No realizó inmersión","Observación opcional","MANUAL",null,0,null); }
    public static void main(String[] args) {
        ejecutar(false);
        ejecutar(true);
    }
    static void ejecutar(boolean compacto) {
        n = 0;
        test(PlanInmersion.limite(20,"AMERICANA")==48,"Tabla americana: redondeo de 20 a 21 m");
        test(PlanInmersion.limite(20,"ESPANOLA")==50,"Tabla española: redondeo de 20 a 21 m");
        test(PlanInmersion.limite(12,"AMERICANA")==163,"Fila de 12 m americana");
        test(PlanInmersion.limite(16,"AMERICANA")==74,"Fila de 16,5 m americana");
        test(PlanInmersion.limite(36,"ESPANOLA")==15,"Fila de 36 m española");
        test(PlanInmersion.limite(40,"AMERICANA")==10,"Fila superior de 42 m para profundidad 40");
        test(PlanInmersion.limite(6,"AMERICANA")==null && PlanInmersion.limite(9,"ESPANOLA")==null,"Sin extrapolar filas no numéricas");
        test(PlanInmersion.limite(41,"AMERICANA")==null && PlanInmersion.limite(20,"OTRA")==null,"Fuera del alcance de la referencia");
        var catalogo = new HashMap<>(CasosV2.B);
        catalogo.put(4L,new Buzo(4L,"Asistente ficticio",Categoria.BASICO,"Empresa",30,true,true,90,"",24.0));
        var ps = new ArrayList<>(CasosV2.PS); ps.add(CasosReglas.persona(4,Funcion.ASISTENTE,false,98));
        var plan = new Plan("Asistente ficticio",25,"AMERICANA",PlanInmersion.REFERENCIA,true,List.of(compacto ? "EQUIPO_CONFIRMADO_V6" : "EQUIPO_CONFIRMADO_V5"),48);
        var d = CasosV2.datos(plan,ps,List.of(),"Reparación de red pecera");
        test(AutorizacionPolicy.validarPlan(d,catalogo).isEmpty(),"Asistente registrado sin duplicar identidad");
        test(!AutorizacionPolicy.validarPlan(CasosV2.datos(plan,CasosV2.PS,List.of(),d.tipoFaena()),catalogo).isEmpty(),"Asistente ausente bloquea");
        var falso = new Plan(plan.asistente(),55,plan.tabla(),plan.referencia(),true,plan.confirmaciones(),90);
        test(!AutorizacionPolicy.validarPlan(CasosV2.datos(falso,ps,List.of(),d.tipoFaena()),catalogo).isEmpty(),"Servidor detecta límite manipulado");
        var fotos = new ArrayList<Evidencia>(); var items = new ArrayList<Item>(); var id=UUID.randomUUID(); var ahora=Instant.now();
        for(var t: Checklist.para(d)) for(Long pid:t.porBuzo()?List.of(1L,2L,3L):Collections.<Long>singletonList(null)) {
            var foto=UUID.randomUUID(); items.add(new Item(pid,t.nombre(),Estado.CUMPLE,"",foto));
            Equipo eq=switch(t.nombre()) { case "Aletas"->Equipo.ALETAS; case "Dispositivo Census"->Equipo.CENSUS; case "Maleta de suministro de aire"->Equipo.MALETA; case "Filtros del compresor"->Equipo.FILTROS; default->null; };
            fotos.add(new Evidencia(foto,id,eq,t.nombre(),pid,ahora,"supervisor","REGISTRADA","image/jpeg",null,""));
        }
        for(var nombre:List.of("Equipo de buceo","Buzos equipados","Check pre-buceo firmado")) fotos.add(new Evidencia(UUID.randomUUID(),id,null,nombre,null,ahora,"supervisor","REGISTRADA","image/jpeg",null,""));
        d=CasosV2.datos(plan,ps,items,d.tipoFaena());
        var e=CasosReglas.R.evaluar(d,catalogo,fotos);
        test(e.aprobado(),"Checklist V5 completo, sin exigir equipo personal al asistente: " + e.motivos());
        test(items.size()==(compacto ? 36 : 52),"Cantidad de verificaciones según versión para tres buzos");
        for (var equipo : Equipo.values()) test(!CasosReglas.R.evaluar(d,catalogo,fotos.stream().filter(x->x.equipo()!=equipo).toList()).aprobado(),"Falta evidencia obligatoria: " + equipo);
        for (var nombre : List.of("Aletas", "Dispositivo Census", "Manifold block")) {
            var item = items.stream().filter(x->nombre.equals(x.nombre()) && Objects.equals(x.participanteId(),1L)).findFirst().orElseThrow();
            test(!CasosReglas.R.evaluar(d,catalogo,fotos.stream().filter(x->!Objects.equals(x.id(),item.evidenciaId())).toList()).aprobado(),"Foto personal obligatoria: " + nombre);
        }
        test(!CasosReglas.R.evaluar(CasosV2.datos(plan,ps,items.stream().filter(x->!x.nombre().equals("Umbilical")).toList(),d.tipoFaena()),catalogo,fotos).aprobado(),"Omisión de equipo crítico bloquea");
        var excedida=agua(1,1,null,20,60);
        test(PlanInmersion.desviaciones(excedida,d).stream().anyMatch(x->x.contains("límite tabulado")),"Detecta tiempo real superior a la tabla");
        var segunda=agua(1,2,45,20,20);
        test(PlanInmersion.desviaciones(segunda,d).stream().anyMatch(x->x.contains("residual")),"Segunda inmersión requiere revisión profesional");
        var bs=List.of(excedida,segunda,superficie(2),agua(3,1,null,20,20),superficie(4));
        test(PostPolicy.validar(bs,d).isEmpty(),"Guarda desviación real y varias inmersiones; superficie sin salud posterior");
        test(!PostPolicy.validar(List.of(excedida,agua(1,2,null,20,20),superficie(2),agua(3,1,null,20,20),superficie(4)),d).isEmpty(),"Intervalo sucesivo obligatorio");
        test(!PostPolicy.validar(List.of(excedida,segunda,superficie(2),agua(3,1,null,20,20),agua(4,1,null,20,20)),d).isEmpty(),"No exige ni admite inmersión para asistente de superficie");
        test(!PostPolicy.validar(List.of(excedida,segunda,superficie(2),agua(3,1,null,20,20)),d).isEmpty(),"Participación de todos registrada");
        var f=new Faena(id,1L,d,"supervisor",ahora,true,e,ahora,List.of());
        test(RevisionPolicy.estado(f,"AUTORIZADA").equals("AUTORIZADA"),"Autorización diferenciada");
        test(RevisionPolicy.estado(f,"INICIO_OPERACION").equals("EN_EJECUCION"),"Ejecución diferenciada");
        test(RevisionPolicy.estado(f,"FIN_OPERACION").equals("POST_PENDIENTE"),"Post pendiente diferenciado");
        test(RevisionPolicy.estado(new Faena(id,2L,d,"supervisor",ahora,true,e,ahora,bs),"FIN_OPERACION").equals("FINALIZADA"),"Finalización diferenciada");
        System.out.println("Total " + (compacto ? "V6" : "V5") + ": "+n);
    }
}
