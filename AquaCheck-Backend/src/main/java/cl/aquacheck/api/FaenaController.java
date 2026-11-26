package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import static cl.aquacheck.api.Reglas.*;
import static cl.aquacheck.api.CatalogoController.exigir;
import java.time.Instant;
import java.util.*;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
@org.springframework.context.annotation.Profile("!catalogo")
@RestController
@RequestMapping("/api/v1/faenas")
public class FaenaController {
    private final DatosService db; private final AccesoFaena acceso; private final Reglas reglas; private final CatalogoGateway catalogo;
    FaenaController(DatosService db,CatalogoGateway catalogo,AccesoFaena acceso,@Value("${aquacheck.imc.min}") double min,@Value("${aquacheck.imc.max}") double max){this.db=db;this.acceso=acceso;this.catalogo=catalogo;this.reglas=new Reglas(min,max);}
    public record Crear(UUID id,DatosFaena datos){}
    public record Actualizar(Long version,DatosFaena datos){}
    public record Cerrar(Long version){}
    public record Post(Long version,List<Bitacora> bitacoras){}
    @GetMapping public List<Faena> todas(){return db.todos("faena",Faena.class).stream().filter(acceso::visible).toList();}
    @GetMapping("/{id}") public Faena una(@PathVariable UUID id){var f=db.obtener("faena",id,Faena.class);acceso.exigir(f);return f;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional public synchronized Faena crear(@RequestBody Crear req,Principal p){
        exigir(req.id()!=null&&req.datos()!=null,"ID de operación y datos obligatorios");
        if(db.existe("faena",req.id())){var existente=una(req.id());if(!Objects.equals(existente.supervisor(),p.getName())||!Objects.equals(existente.datos(),req.datos()))throw new ResponseStatusException(HttpStatus.CONFLICT,"ID de faena ya utilizado");return existente;}
        validarCentro(req.datos());return guardar(new Faena(req.id(),0L,req.datos(),p.getName(),Instant.now(),false,null,null,List.of()));
    }
    @PutMapping("/{id}") @Transactional public Faena editar(@PathVariable UUID id,@RequestBody Actualizar req,Principal p){var f=abierta(id,p);version(f,req.version());exigir(f.evaluacion()==null,"Usa el flujo de corrección para faenas evaluadas");exigir(req.datos()!=null,"Datos obligatorios");validarCentro(req.datos());return guardar(new Faena(id,f.version()+1,req.datos(),f.supervisor(),f.creada(),false,null,null,List.of()));}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void eliminar(@PathVariable UUID id,Principal p){abierta(id,p);exigir(db.asociados("intento",id,Intento.class).isEmpty()&&db.asociados("evidencia",id,Evidencia.class).isEmpty()&&db.asociados("revision",id,EventoRevision.class).isEmpty(),"Conservar registros con auditoría o evidencias");db.borrar("faena",id);}
    @GetMapping("/{id}/evaluacion") public Evaluacion evaluar(@PathVariable UUID id){var f=una(id);return f.cerrado()?f.evaluacion():calcular(f);}
    @PostMapping("/{id}/cierre") @Transactional public ResponseEntity<Evaluacion> cerrar(@PathVariable UUID id,@RequestBody Cerrar req,Principal p){
        var f=db.bloquear("faena",id,Faena.class);responsable(f,p);if(f.cerrado())return ResponseEntity.ok(f.evaluacion());version(f,req.version());if(f.evaluacion()!=null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Faena evaluada; requiere revisión");
        var e=calcular(f);var intento=new Intento(UUID.randomUUID(),id,Instant.now(),p.getName(),e);db.guardar("intento",intento.id(),id,intento,null);
        if(!e.aprobado()){for(var motivo:e.motivos())alerta(id,motivo,p.getName());guardar(new Faena(id,f.version()+1,f.datos(),f.supervisor(),f.creada(),false,e,null,List.of()));return ResponseEntity.status(HttpStatus.CONFLICT).body(e);}
        guardar(new Faena(id,f.version()+1,f.datos(),f.supervisor(),f.creada(),true,e,Instant.now(),List.of()));return ResponseEntity.ok(e);
    }
    @GetMapping("/{id}/intentos") public List<Intento> intentos(@PathVariable UUID id){una(id);return db.asociados("intento",id,Intento.class);}
    @GetMapping("/{id}/evidencias") public List<Evidencia> evidencias(@PathVariable UUID id){una(id);return db.asociados("evidencia",id,Evidencia.class);}
    @PostMapping(value="/{id}/evidencias",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Evidencia foto(@PathVariable UUID id,@RequestParam UUID evidenciaId,@RequestParam(required=false) Equipo equipo,@RequestParam(required=false) String nombreItem,@RequestParam(required=false) Long participanteId,@RequestParam(required=false) UUID referenciaId,@RequestParam(defaultValue="") String observaciones,@RequestPart("archivo") MultipartFile archivo,Principal p) throws java.io.IOException {
        var f=abierta(id,p);exigir(equipo!=null||texto(nombreItem),"Identifica el equipo o ítem");
        if(texto(nombreItem))exigir((participanteId==null&&List.of("Equipo de buceo","Buzos equipados","Check pre-buceo firmado").contains(nombreItem))||Checklist.ITEMS.stream().anyMatch(t->t.nombre().equals(nombreItem)&&t.porBuzo()==(participanteId!=null))&&(participanteId==null||lista(f.datos().participantes()).stream().filter(Objects::nonNull).anyMatch(x->Objects.equals(x.buzoId(),participanteId))),"Ítem o participante inválido");
        byte[] bytes=archivo.getBytes();exigir(bytes.length>8&&bytes.length<=5*1024*1024,"Archivo inválido");
        String tipo;if(bytes[0]==(byte)0xff&&bytes[1]==(byte)0xd8&&bytes[2]==(byte)0xff)tipo="image/jpeg";else if(Arrays.equals(Arrays.copyOf(bytes,8),new byte[]{(byte)137,80,78,71,13,10,26,10}))tipo="image/png";else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Solo JPEG o PNG");
        if(db.existe("evidencia",evidenciaId)){var e=db.obtener("evidencia",evidenciaId,Evidencia.class);if(e.faenaId().equals(id)&&Objects.equals(e.equipo(),equipo)&&Objects.equals(e.nombreItem(),nombreItem)&&Objects.equals(e.participanteId(),participanteId)&&(referenciaId==null||Objects.equals(e.referenciaId(),referenciaId))&&Objects.equals(e.observaciones(),observaciones)&&Arrays.equals(db.fila("evidencia",evidenciaId).foto,bytes))return e;throw new ResponseStatusException(HttpStatus.CONFLICT,"ID de evidencia en uso");}
        if(referenciaId==null&&equipo!=null){referenciaId=db.todos("evidencia",Evidencia.class).stream().filter(x->x.equipo()==equipo&&!x.faenaId().equals(id)&&Objects.equals(db.obtener("faena",x.faenaId(),Faena.class).datos().centroId(),f.datos().centroId())).max(Comparator.comparing(Evidencia::fecha)).map(Evidencia::id).orElse(null);}
        if(referenciaId!=null){var ref=db.obtener("evidencia",referenciaId,Evidencia.class);exigir(equipo!=null&&equipo==ref.equipo()&&!ref.faenaId().equals(id)&&Objects.equals(db.obtener("faena",ref.faenaId(),Faena.class).datos().centroId(),f.datos().centroId()),"Referencia debe corresponder al mismo equipo de otra faena");}
        var e=new Evidencia(evidenciaId,id,equipo,nombreItem,participanteId,Instant.now(),p.getName(),"REGISTRADA",tipo,referenciaId,observaciones);return db.guardar("evidencia",evidenciaId,id,e,bytes);
    }
    @GetMapping("/{id}/evidencias/{fotoId}/archivo") public ResponseEntity<byte[]> archivo(@PathVariable UUID id,@PathVariable UUID fotoId){una(id);var r=db.fila("evidencia",fotoId);var e=db.leer(r,Evidencia.class);if(!e.faenaId().equals(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return ResponseEntity.ok().contentType(MediaType.parseMediaType(e.tipo())).body(r.foto);}
    @GetMapping("/{id}/evidencias/{fotoId}/referencia") public ResponseEntity<byte[]> referencia(@PathVariable UUID id,@PathVariable UUID fotoId){una(id);var e=db.obtener("evidencia",fotoId,Evidencia.class);if(!e.faenaId().equals(id)||e.referenciaId()==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);var r=db.fila("evidencia",e.referenciaId());var ref=db.leer(r,Evidencia.class);una(ref.faenaId());return ResponseEntity.ok().contentType(MediaType.parseMediaType(ref.tipo())).body(r.foto);}
    @GetMapping("/{id}/bitacora") public RegistroPost consultarPost(@PathVariable UUID id){una(id);return db.obtener("post",id,RegistroPost.class);}
    @PostMapping("/{id}/bitacora") @Transactional public Faena post(@PathVariable UUID id,@RequestBody Post req,Principal p){
        var f=db.bloquear("faena",id,Faena.class);responsable(f,p);exigir(f.cerrado(),"Pre-chequeo no aprobado");
        if(!f.bitacoras().isEmpty()){if(f.bitacoras().equals(req.bitacoras()))return f;throw new ResponseStatusException(HttpStatus.CONFLICT,"Bitácora ya registrada");}version(f,req.version());
        var bs=lista(req.bitacoras());exigir(bs.size()==2&&bs.stream().noneMatch(Objects::isNull)&&bs.stream().map(Bitacora::buzoId).distinct().count()==2,"Registra ambos buzos");
        for(var b:bs){var participante=f.datos().participantes().stream().filter(x->Objects.equals(x.buzoId(),b.buzoId())).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Buzo ajeno a faena"));exigir(List.of("Sin novedad","Molestias leves","Requiere atención").contains(Objects.toString(b.postCondicion(),""))&&List.of("CENSUS","SIMULACION").contains(Objects.toString(b.origen(),"")),"Condición u origen inválido");if(!"Sin novedad".equals(b.postCondicion()))exigir(texto(b.observaciones())&&b.observaciones().trim().length()>=5,"Describe la novedad");if(participante.funcion()==Funcion.OPERATIVO)exigir(rango(b.postProfundidad(),1,100)&&rango(b.postTiempo(),1,600)&&rango(b.postVelDescenso(),0,100)&&rango(b.postVelAscenso(),0,100),"Datos de inmersión incompletos");var buzo=catalogo.buzo(b.buzoId());for(var motivo:reglas.alarmas(b,f.datos().profundidad(),buzo.categoria()))alerta(id,motivo+" (buzo "+b.buzoId()+")",p.getName());}
        db.guardar("post",id,id,new RegistroPost(id,Instant.now(),p.getName(),List.copyOf(bs)),null);
        return guardar(new Faena(id,f.version()+1,f.datos(),f.supervisor(),f.creada(),true,f.evaluacion(),f.cierre(),List.copyOf(bs)));
    }
    public record EventoRevision(UUID id,UUID faenaId,String accion,String comentario,Instant fecha,String responsable){}
    public record Revision(String estado,List<EventoRevision> eventos){}
    public record SolicitudRevision(Long version,String comentario){}
    public record Correccion(Long version,List<Item> items,String comentario){}
    private List<EventoRevision> eventos(UUID id){return db.asociados("revision",id,EventoRevision.class).stream().sorted(Comparator.comparing(EventoRevision::fecha)).toList();}
    private String ultimo(UUID id){var e=eventos(id);return e.isEmpty()?"":e.get(e.size()-1).accion();}
    private void evento(UUID id,String accion,String comentario,Principal p){var e=new EventoRevision(UUID.randomUUID(),id,accion,comentario,Instant.now(),p.getName());db.guardar("revision",e.id(),id,e,null);}
    @GetMapping("/{id}/revision") public Revision revision(@PathVariable UUID id){var f=una(id);return new Revision(RevisionPolicy.estado(f,ultimo(id)),eventos(id));}
    @PostMapping("/{id}/revision") @Transactional public Revision solicitar(@PathVariable UUID id,@RequestBody SolicitudRevision req,Principal p){
        var f=db.bloquear("faena",id,Faena.class);acceso.exigir(f);version(f,req.version());
        exigir("PENDIENTE_REVISION".equals(RevisionPolicy.estado(f,ultimo(id))),"Solo faenas amarillas pendientes");
        exigir(texto(req.comentario())&&req.comentario().trim().length()>=5&&req.comentario().length()<=1000,"Comentario de 5 a 1000 caracteres");
        evento(id,"CORRECCION_SOLICITADA",req.comentario().trim(),p);
        alerta(id,"Corrección solicitada: "+req.comentario().trim(),p.getName());
        guardar(new Faena(id,f.version()+1,f.datos(),f.supervisor(),f.creada(),false,f.evaluacion(),null,List.of()));
        return revision(id);
    }
    @PostMapping("/{id}/correccion") @Transactional public Faena corregir(@PathVariable UUID id,@RequestBody Correccion req,Principal p){
        var f=abierta(id,p);version(f,req.version());exigir(RevisionPolicy.corregible(f,ultimo(id)),"No hay corrección solicitada");
        exigir(texto(req.comentario())&&req.comentario().trim().length()>=5&&req.comentario().length()<=1000,"Describe la corrección");
        var antes=lista(f.datos().items());var despues=lista(req.items());exigir(antes.size()==despues.size(),"No se pueden eliminar ítems");
        boolean cambio=false;var cambios=new ArrayList<String>();
        for(int i=0;i<antes.size();i++){var a=antes.get(i);var b=despues.get(i);exigir(b!=null,"Ítem inválido");if(a.equals(b))continue;exigir(RevisionPolicy.itemCorregible(a,b),"Solo se corrigen observaciones no críticas sin alterar evidencias");cambio=true;cambios.add(a.nombre()+" (buzo "+Objects.toString(a.participanteId(),"común")+"): "+a.estado()+" — "+a.observacion()+" → "+b.estado()+" — "+b.observacion());}
        exigir(cambio,"Selecciona al menos una observación corregida");
        var d=f.datos();var nuevo=new DatosFaena(d.centroId(),d.empresaBuceo(),d.supervisorBuceo(),d.profundidad(),d.tipoFaena(),d.astEntiende(),d.astPermisos(),d.pasos(),d.participantes(),despues);
        var borrador=new Faena(id,f.version()+1,nuevo,f.supervisor(),f.creada(),false,null,null,List.of());var e=calcular(borrador);
        evento(id,"REEVALUADA",req.comentario().trim()+"\n"+String.join("\n",cambios),p);
        for(var a:db.asociados("alerta",id,Alerta.class))if(a.motivo().startsWith("Corrección solicitada:")&&"PENDIENTE".equals(a.estado()))db.guardar("alerta",a.id(),id,new Alerta(a.id(),id,a.motivo(),a.fecha(),a.responsable(),"REVISADA",Instant.now(),p.getName()),null);var intento=new Intento(UUID.randomUUID(),id,Instant.now(),p.getName(),e);db.guardar("intento",intento.id(),id,intento,null);
        if(!e.aprobado())for(var motivo:e.motivos())alerta(id,motivo,p.getName());
        return guardar(new Faena(id,borrador.version(),nuevo,f.supervisor(),f.creada(),e.aprobado(),e,e.aprobado()?Instant.now():null,List.of()));
    }
    private Faena guardar(Faena f){return db.guardar("faena",f.id(),f.id(),f,null);}
    private Faena abierta(UUID id,Principal p){var f=db.bloquear("faena",id,Faena.class);responsable(f,p);if(f.cerrado())throw new ResponseStatusException(HttpStatus.CONFLICT,"Faena cerrada");return f;}
    private void responsable(Faena f,Principal p){if(!f.supervisor().equals(p.getName())&&!"admin".equals(p.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
    private void version(Faena f,Long v){if(!Objects.equals(f.version(),v))throw new ResponseStatusException(HttpStatus.CONFLICT,"Versión desactualizada: "+f.version());}
    private void validarCentro(DatosFaena f){exigir(f.centroId()!=null&&catalogo.centros().stream().anyMatch(c->Objects.equals(c.id(),f.centroId())),"Centro inválido");}
    private Evaluacion calcular(Faena f){Map<Long,Buzo> buzos=new HashMap<>();for(var b:catalogo.buzos())buzos.put(b.id(),b);return reglas.evaluar(f.datos(),buzos,evidencias(f.id()));}
    private void alerta(UUID id,String motivo,String usuario){var a=new Alerta(UUID.randomUUID(),id,motivo,Instant.now(),usuario,"PENDIENTE",null,null);db.guardar("alerta",a.id(),id,a,null);}
}
