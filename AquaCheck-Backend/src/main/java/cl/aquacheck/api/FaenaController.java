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
    @org.springframework.beans.factory.annotation.Autowired private InformeFaena informes;
    private final DatosService db;
    private final AccesoFaena acceso;
    private final Reglas reglas;
    private final CatalogoGateway catalogo;
    FaenaController(DatosService db, CatalogoGateway catalogo, AccesoFaena acceso, @Value("${aquacheck.imc.min}") double min,
        @Value("${aquacheck.imc.max}") double max) {
        this.db = db;
        this.acceso = acceso;
        this.catalogo = catalogo;
        this.reglas = new Reglas(min, max);
    }
    public record Crear(UUID id, DatosFaena datos) {}
    public record Actualizar(Long version, DatosFaena datos) {}
    public record Cerrar(Long version) {}
    public record Post(Long version, List<Bitacora> bitacoras, String observacionSuperficie) {
        public Post(Long version, List<Bitacora> bitacoras) { this(version, bitacoras, null); }
    }
    @GetMapping public List<Faena> todas() {
        return db.todos("faena", Faena.class).stream().filter(acceso::visible).map(this::conEstado).toList();
    }
    @GetMapping("/{id}") public Faena una(@PathVariable UUID id) {
        var f = db.obtener("faena", id, Faena.class);
        acceso.exigir(f);
        return conEstado(f);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional public synchronized Faena crear(@RequestBody Crear req,
        Principal p) {
        exigir(req.id() != null && req.datos() != null, "ID de operación y datos obligatorios");
        if (db.existe("faena", req.id())) {
            var existente = una(req.id());
            if (!Objects.equals(existente.supervisor(), p.getName()) || !Objects.equals(existente.datos(),
                    req.datos()))throw new ResponseStatusException(HttpStatus.CONFLICT, "ID de faena ya utilizado");
            return existente;
        }
        validarCentro(req.datos());
        validarSupervisor(req.datos(), p);
        return guardar(new Faena(req.id(), 0L, req.datos(), p.getName(), Instant.now(), false, null, null,
                List.of()));
    }
    @PutMapping("/{id}") @Transactional public Faena editar(@PathVariable UUID id, @RequestBody Actualizar req,
        Principal p) {
        var f = abierta(id, p);
        version(f, req.version());
        exigir(f.evaluacion() == null, "Usa el flujo de corrección para faenas evaluadas");
        exigir(req.datos() != null, "Datos obligatorios");
        validarCentro(req.datos());
        validarSupervisor(req.datos(), p);
        return guardar(new Faena(id, f.version() + 1, req.datos(), f.supervisor(), f.creada(), false,
                null, null, List.of()));
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void eliminar(@PathVariable UUID id,
        Principal p) {
        abierta(id, p);
        exigir(db.asociados("intento", id, Intento.class).isEmpty() && db.asociados("evidencia", id, Evidencia.class).isEmpty() && db.asociados("revision",
                id, EventoRevision.class).isEmpty(), "Conservar registros con auditoría o evidencias");
        db.borrar("faena", id);
    }
    @GetMapping("/{id}/evaluacion") public Evaluacion evaluar(@PathVariable UUID id) {
        var f = una(id);
        return f.evaluacion() != null?f.evaluacion():calcular(f);
    }
    @PostMapping("/{id}/cierre") @Transactional public ResponseEntity<Evaluacion> cerrar(@PathVariable UUID id,
        @RequestBody Cerrar req, Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        responsable(f, p);
        if (f.cerrado())return ResponseEntity.ok(f.evaluacion());
        if (f.evaluacion() != null)return ResponseEntity.status(f.evaluacion().aprobado()?HttpStatus.OK:HttpStatus.CONFLICT).body(f.evaluacion());
        version(f, req.version());
        exigir(f.datos().plan() != null, "Usa la APK V2 para completar la planificación y dotación");
        var e = calcular(f);
        var intento = new Intento(UUID.randomUUID(), id, Instant.now(), p.getName(), e);
        db.guardar("intento", intento.id(), id, intento, null);
        if (!e.aprobado()) {
            for (var motivo:e.motivos())alerta(id, motivo, p.getName());
            guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(), false, e, null,
                    List.of()));
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e);
        }
        guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(), false, e, null,
                List.of()));
        evento(id, "ENVIADA", "Pre-chequeo enviado para autorización interna", p);
        alerta(id, "Faena pendiente de autorización", p.getName());
        return ResponseEntity.ok(e);
    }
    @GetMapping("/{id}/intentos") public List<Intento> intentos(@PathVariable UUID id) {
        una(id);
        return db.asociados("intento", id, Intento.class);
    }
    @GetMapping("/{id}/evidencias") public List<Evidencia> evidencias(@PathVariable UUID id) {
        una(id);
        return db.asociados("evidencia", id, Evidencia.class);
    }
    @PostMapping(value = "/{id}/evidencias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Evidencia foto(@PathVariable UUID id, @RequestParam UUID evidenciaId, @RequestParam(required = false) Equipo equipo,
        @RequestParam(required = false) String nombreItem, @RequestParam(required = false) Long participanteId,
        @RequestParam(required = false) UUID referenciaId, @RequestParam(defaultValue = "") String observaciones,
        @RequestPart("archivo") MultipartFile archivo, Principal p) throws java.io.IOException {
        var f = abierta(id, p);
        exigir(equipo != null || texto(nombreItem), "Identifica el equipo o ítem");
        if (texto(nombreItem))exigir((participanteId == null && List.of("Equipo de buceo", "Buzos equipados",
                "Check pre-buceo firmado").contains(nombreItem)) || Checklist.para(f.datos()).stream().anyMatch(t -> t.nombre().equals(nombreItem) && t.porBuzo() == (participanteId != null)) && (participanteId == null || lista(f.datos().participantes()).stream().filter(Objects::nonNull).anyMatch(x -> Objects.equals(x.buzoId(),
                participanteId))), "Ítem o participante inválido");
        byte[] bytes = archivo.getBytes();
        exigir(bytes.length>8 && bytes.length <= 5 * 1024 * 1024, "Archivo inválido");
        String tipo;
        if (bytes[0] == (byte)0xff && bytes[1] == (byte)0xd8 && bytes[2] == (byte)0xff)tipo = "image/jpeg";
        else if (Arrays.equals(Arrays.copyOf(bytes, 8), new byte[] { (byte)137, 80, 78, 71, 13, 10, 26, 10 }))tipo = "image/png";
        else throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo JPEG o PNG");
        if (db.existe("evidencia", evidenciaId)) {
            var e = db.obtener("evidencia", evidenciaId, Evidencia.class);
            if (e.faenaId().equals(id) && Objects.equals(e.equipo(), equipo) && Objects.equals(e.nombreItem(),
                    nombreItem) && Objects.equals(e.participanteId(), participanteId) && (referenciaId == null || Objects.equals(e.referenciaId(),
                    referenciaId)) && Objects.equals(e.observaciones(), observaciones) && Arrays.equals(db.fila("evidencia",
                    evidenciaId).foto, bytes))return e;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID de evidencia en uso");
        }
        exigir(f.evaluacion() == null, "No se modifican evidencias de una faena evaluada");
        if (referenciaId == null && equipo != null) {
            referenciaId = db.todos("evidencia", Evidencia.class).stream().filter(x -> x.equipo() == equipo && Objects.equals(x.participanteId(), participanteId) && !x.faenaId().equals(id) && Objects.equals(db.obtener("faena",
                    x.faenaId(), Faena.class).datos().centroId(), f.datos().centroId())).max(Comparator.comparing(Evidencia::fecha)).map(Evidencia::id).orElse(null);
        }
        if (referenciaId != null) {
            var ref = db.obtener("evidencia", referenciaId, Evidencia.class);
            exigir(equipo != null && equipo == ref.equipo() && Objects.equals(ref.participanteId(), participanteId) && !ref.faenaId().equals(id) && Objects.equals(db.obtener("faena",
                    ref.faenaId(), Faena.class).datos().centroId(), f.datos().centroId()), "Referencia debe corresponder al mismo equipo de otra faena");
        }
        var e = new Evidencia(evidenciaId, id, equipo, nombreItem, participanteId, Instant.now(), p.getName(),
            "REGISTRADA", tipo, referenciaId, observaciones);
        return db.guardar("evidencia", evidenciaId, id, e, bytes);
    }
    @GetMapping("/{id}/evidencias/{fotoId}/archivo") public ResponseEntity<byte[]> archivo(@PathVariable UUID id,
        @PathVariable UUID fotoId) {
        una(id);
        var r = db.fila("evidencia", fotoId);
        var e = db.leer(r, Evidencia.class);
        if (!e.faenaId().equals(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(e.tipo())).body(r.foto);
    }
    @GetMapping("/{id}/evidencias/{fotoId}/referencia") public ResponseEntity<byte[]> referencia(@PathVariable UUID id,
        @PathVariable UUID fotoId) {
        una(id);
        var e = db.obtener("evidencia", fotoId, Evidencia.class);
        if (!e.faenaId().equals(id) || e.referenciaId() == null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var r = db.fila("evidencia", e.referenciaId());
        var ref = db.leer(r, Evidencia.class);
        una(ref.faenaId());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(ref.tipo())).body(r.foto);
    }
    @PostMapping("/{id}/inicio-operacion") @Transactional public Faena iniciarOperacion(@PathVariable UUID id, Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        responsable(f, p);
        var fase = RevisionPolicy.estado(f, ultimo(id));
        if ("EN_EJECUCION".equals(fase)) return conEstado(f);
        exigir("AUTORIZADA".equals(fase), "La faena debe estar autorizada");
        var puerto = db.existe("puerto", f.datos().centroId()) ? db.bloquear("puerto", f.datos().centroId(), AutorizacionPolicy.Puerto.class) : null;
        var impedimento = AutorizacionPolicy.impedimentoPuerto(puerto, f.datos().centroId(), Instant.now());
        if (impedimento != null) throw new ResponseStatusException(HttpStatus.CONFLICT, impedimento);
        evento(id, "INICIO_OPERACION", "Inicio de operación declarado por el supervisor", p);
        alerta(id, "Faena en ejecución", p.getName());
        return guardar(new Faena(id, f.version()+1, f.datos(), f.supervisor(), f.creada(), true, f.evaluacion(), f.cierre(), f.bitacoras()));
    }
    @PostMapping("/{id}/fin-operacion") @Transactional public Faena terminarOperacion(@PathVariable UUID id, Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        responsable(f, p);
        var fase = RevisionPolicy.estado(f, ultimo(id));
        if ("POST_PENDIENTE".equals(fase)) return conEstado(f);
        exigir("EN_EJECUCION".equals(fase), "Registra primero el inicio de operación");
        evento(id, "FIN_OPERACION", "Fin de operación declarado por el supervisor", p);
        alerta(id, "Operación terminada: post-chequeo pendiente", p.getName());
        return guardar(new Faena(id, f.version()+1, f.datos(), f.supervisor(), f.creada(), true, f.evaluacion(), f.cierre(), f.bitacoras()));
    }
    @GetMapping("/{id}/bitacora") public RegistroPost consultarPost(@PathVariable UUID id) {
        una(id);
        return db.obtener("post", id, RegistroPost.class);
    }
    @PostMapping("/{id}/bitacora") @Transactional public Faena post(@PathVariable UUID id, @RequestBody Post req,
        Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        responsable(f, p);
        exigir(f.cerrado(), "Pre-chequeo no aprobado");
        if (!f.bitacoras().isEmpty()) {
            if (f.bitacoras().equals(req.bitacoras()) && Objects.equals(Objects.toString(db.obtener("post", id, RegistroPost.class).observacionSuperficie(), ""), Objects.toString(req.observacionSuperficie(), "").strip()))return f;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bitácora ya registrada");
        }
        version(f, req.version());
        var bs = lista(req.bitacoras());
        var observacionSuperficie = Objects.toString(req.observacionSuperficie(), "").strip();
        exigir(observacionSuperficie.length() <= 1000, "Observación de superficie demasiado larga");
        var errores = PostPolicy.validar(bs, f.datos());
        exigir(errores.isEmpty(), String.join("; ", errores));
        for (var b : bs) {
            var buzo = catalogo.buzo(b.buzoId());
            var motivos = new LinkedHashSet<String>(reglas.alarmas(b, f.datos().profundidad(), buzo.categoria()));
            motivos.addAll(PlanInmersion.desviaciones(b, f.datos()));
            for (var motivo : motivos) alerta(id, "Desviación post-chequeo: " + motivo + " (" + buzo.nombre() + ", inmersión " + Objects.toString(b.numero(), "1") + ")", p.getName());
        }
        if (f.datos().plan() != null && List.of(List.of("EQUIPO_CONFIRMADO_V5"), List.of("EQUIPO_CONFIRMADO_V6")).contains(lista(f.datos().plan().confirmaciones())) && !"POST_PENDIENTE".equals(RevisionPolicy.estado(f, ultimo(id)))) alerta(id, "Cierre registrado sin todas las etapas operativas declaradas; revisar trazabilidad", p.getName());
        db.guardar("post", id, id, new RegistroPost(id, Instant.now(), p.getName(), List.copyOf(bs), observacionSuperficie), null);
        var finalizada = guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(),
                true, f.evaluacion(), f.cierre(), List.copyOf(bs)));
        alerta(id, "Post-chequeo registrado; consulta la bitácora y sus alertas", p.getName());
        try { informes.obtener(finalizada, p.getName()); } catch (IllegalStateException e) {
            alerta(id, "Informe PDF pendiente de generación; reintentar descarga", p.getName());
        }
        return finalizada;
    }
    @GetMapping("/{id}/informe.pdf") @Transactional public ResponseEntity<byte[]> informe(@PathVariable UUID id,
        Principal p) {
        var f = una(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=faena-" + id + ".pdf").cacheControl(CacheControl.noStore()).body(informes.obtener(f,
                p.getName()));
    }
    public record EventoRevision(UUID id, UUID faenaId, String accion, String comentario, Instant fecha,
        String responsable) {}
    public record Revision(String estado, List<EventoRevision> eventos) {}
    public record SolicitudRevision(Long version, String comentario) {}
    public record Correccion(Long version, List<Item> items, String comentario) {}
    public record Decision(Long version, String accion, String comentario, String consultaPortuaria) {
        public Decision(Long version, String accion, String comentario) { this(version, accion, comentario, null); }
    }
    // Solo exponer motivos de errores de cliente del flujo de faenas, nunca excepciones internas.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> errorOperacion(ResponseStatusException e) {
        String mensaje = e.getStatusCode().is4xxClientError() && e.getReason() != null
            ? e.getReason() : "No se pudo completar la operación";
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", mensaje));
    }
    @PostMapping("/{id}/decision") @Transactional public Faena decidir(@PathVariable UUID id, @RequestBody Decision req,
        Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        acceso.exigir(f);
        version(f, req.version());
        exigir(!f.cerrado() && f.evaluacion() != null && !Set.of("RECHAZADA", "CORRECCION_SOLICITADA").contains(ultimo(id)),
            "Faena no disponible para decisión");
        exigir(Set.of("AUTORIZADA", "RECHAZADA").contains(Objects.toString(req.accion(), "")) && texto(req.comentario()) && req.comentario().strip().length() >= 5 && req.comentario().length() <= 1000,
            "Decisión y comentario obligatorios");
        if ("AUTORIZADA".equals(req.accion())) {
            var puerto = db.existe("puerto", f.datos().centroId())?db.bloquear("puerto", f.datos().centroId(),
                AutorizacionPolicy.Puerto.class):null;
            var ahora = Instant.now();
            if (req.consultaPortuaria() != null) {
                exigir(AutorizacionPolicy.referenciaValida(req.consultaPortuaria()), "Indica la referencia real de la consulta oficial SITPORT");
                puerto = AutorizacionPolicy.declaracion(f.datos().centroId(), req.consultaPortuaria(), p.getName(), ahora);
            }
            var impedimento = AutorizacionPolicy.impedimentoPuerto(puerto, f.datos().centroId(), ahora);
            if (impedimento != null) throw new ResponseStatusException(HttpStatus.CONFLICT, impedimento);
            if (f.datos().plan() == null || !AutorizacionPolicy.autorizar(f, ultimo(id), puerto, ahora)) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La faena requiere un pre-chequeo favorable y un plan válido");
            Integer limiteOficial = PlanInmersion.limite(f.datos().profundidad(), f.datos().plan().tabla());
            exigir(limiteOficial != null && f.datos().plan().tiempoPrevisto() != null && f.datos().plan().tiempoPrevisto() <= limiteOficial && Objects.equals(limiteOficial, f.datos().plan().limiteReferencia()) && PlanInmersion.REFERENCIA.equals(f.datos().plan().referencia()), "El plan debe revisarse con la referencia oficial actualizada. Registra una nueva faena.");
            var e = calcular(f);
            if (!e.aprobado())throw new ResponseStatusException(HttpStatus.CONFLICT, "La reevaluación del servidor no es favorable");
            // La declaración queda en la misma transacción que la decisión; no se guarda si falla la reevaluación.
            if (req.consultaPortuaria() != null) {
                db.guardar("puerto_evento", UUID.randomUUID(), id, puerto, null);
                db.guardar("puerto", f.datos().centroId(), null, puerto, null);
            }
            evento(id, "AUTORIZADA", req.comentario().strip(), p);
            alerta(id, "Autorización interna registrada", p.getName());
            return guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(), true,
                    e, Instant.now(), List.of()));
        }
        evento(id, "RECHAZADA", req.comentario().strip(), p);
        alerta(id, "Faena rechazada: " + req.comentario().strip(), p.getName());
        return guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(), false, f.evaluacion(),
                null, List.of()));
    }
    private List<EventoRevision> eventos(UUID id) {
        return db.asociados("revision", id, EventoRevision.class).stream().sorted(Comparator.comparing(EventoRevision::fecha)).toList();
    }
    private String ultimo(UUID id) {
        var e = eventos(id);
        return e.isEmpty()?"":e.get(e.size() - 1).accion();
    }
    private void evento(UUID id, String accion, String comentario, Principal p) {
        var e = new EventoRevision(UUID.randomUUID(), id, accion, comentario, Instant.now(), p.getName());
        db.guardar("revision", e.id(), id, e, null);
    }
    @GetMapping("/{id}/revision") public Revision revision(@PathVariable UUID id) {
        var f = una(id);
        return new Revision(f.estadoRevision(), eventos(id));
    }
    @PostMapping("/{id}/revision") @Transactional public Revision solicitar(@PathVariable UUID id, @RequestBody SolicitudRevision req,
        Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        acceso.exigir(f);
        version(f, req.version());
        exigir("PENDIENTE_REVISION".equals(RevisionPolicy.estado(f, ultimo(id))) && f.evaluacion().resultado() == Resultado.OBSERVADO,
            "Solo faenas pendientes de revisión");
        exigir(texto(req.comentario()) && req.comentario().trim().length() >= 5 && req.comentario().length() <= 1000,
            "Comentario de 5 a 1000 caracteres");
        evento(id, "CORRECCION_SOLICITADA", req.comentario().trim(), p);
        alerta(id, "Corrección solicitada: " + req.comentario().trim(), p.getName());
        guardar(new Faena(id, f.version() + 1, f.datos(), f.supervisor(), f.creada(), false, f.evaluacion(),
                null, List.of()));
        return revision(id);
    }
    @PostMapping("/{id}/correccion") @Transactional public Faena corregir(@PathVariable UUID id, @RequestBody Correccion req,
        Principal p) {
        var f = abierta(id, p);
        version(f, req.version());
        exigir(RevisionPolicy.corregible(f, ultimo(id)), "No hay corrección solicitada");
        exigir(texto(req.comentario()) && req.comentario().trim().length() >= 5 && req.comentario().length() <= 1000,
            "Describe la corrección");
        var antes = lista(f.datos().items());
        var despues = lista(req.items());
        exigir(antes.size() == despues.size(), "No se pueden eliminar ítems");
        boolean cambio = false;
        var cambios = new ArrayList<String>();
        for (int i = 0; i<antes.size(); i++) {
            var a = antes.get(i);
            var b = despues.get(i);
            exigir(b != null, "Ítem inválido");
            if (a.equals(b))continue;
            exigir(RevisionPolicy.itemCorregible(a, b), "Solo se corrigen observaciones no críticas sin alterar evidencias");
            cambio = true;
            cambios.add(a.nombre() + " (buzo " + Objects.toString(a.participanteId(), "común") + "): " + a.estado() + " — " + a.observacion() + " → " + b.estado() + " — " + b.observacion());
        }
        exigir(cambio, "Selecciona al menos una observación corregida");
        var d = f.datos();
        var nuevo = new DatosFaena(d.centroId(), d.empresaBuceo(), d.supervisorBuceo(), d.profundidad(),
            d.tipoFaena(), d.astEntiende(), d.astPermisos(), d.pasos(), d.participantes(), despues, d.plan());
        var borrador = new Faena(id, f.version() + 1, nuevo, f.supervisor(), f.creada(), false, null,
            null, List.of());
        var e = calcular(borrador);
        evento(id, "REEVALUADA", req.comentario().trim() + "\n" + String.join("\n", cambios), p);
        for (var a:db.asociados("alerta", id, Alerta.class))if (a.motivo().startsWith("Corrección solicitada:") && "PENDIENTE".equals(a.estado()))db.guardar("alerta",
            a.id(), id, new Alerta(a.id(), id, a.motivo(), a.fecha(), a.responsable(), "REVISADA", Instant.now(),
                p.getName()), null);
        var intento = new Intento(UUID.randomUUID(), id, Instant.now(), p.getName(), e);
        db.guardar("intento", intento.id(), id, intento, null);
        if (!e.aprobado())for (var motivo:e.motivos())alerta(id, motivo, p.getName());
        else alerta(id, "Faena reevaluada: pendiente de autorización", p.getName());
        return guardar(new Faena(id, borrador.version(), nuevo, f.supervisor(), f.creada(), false, e,
                null, List.of()));
    }
    private Faena conEstado(Faena f) {
        String estado = RevisionPolicy.estado(f, ultimo(f.id()));
        if ("FINALIZADA".equals(estado) && db.asociados("alerta", f.id(), Alerta.class).stream().anyMatch(a -> a.motivo().startsWith("Desviación post-chequeo:") || a.motivo().startsWith("Cierre registrado sin"))) estado = "FINALIZADA_CON_ALERTAS";
        return new Faena(f.id(), f.version(), f.datos(), f.supervisor(), f.creada(), f.cerrado(), f.evaluacion(),
            f.cierre(), f.bitacoras(), estado);
    }
    private Faena guardar(Faena f) {
        return conEstado(db.guardar("faena", f.id(), f.id(), f, null));
    }
    private Faena abierta(UUID id, Principal p) {
        var f = db.bloquear("faena", id, Faena.class);
        responsable(f, p);
        if (f.cerrado())throw new ResponseStatusException(HttpStatus.CONFLICT, "Faena cerrada");
        return f;
    }
    private void responsable(Faena f, Principal p) {
        if (!f.supervisor().equals(p.getName()) && !"admin".equals(p.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private void version(Faena f, Long v) {
        if (!Objects.equals(f.version(), v))throw new ResponseStatusException(HttpStatus.CONFLICT, "Versión desactualizada: " + f.version());
    }
    private void validarCentro(DatosFaena f) {
        exigir(f.centroId() != null && catalogo.centros().stream().anyMatch(c -> Objects.equals(c.id(),
                f.centroId())), "Centro inválido");
    }
    private void validarSupervisor(DatosFaena datos, Principal principal) {
        if (datos.plan() == null || !List.of(List.of("EQUIPO_CONFIRMADO_V4"), List.of("EQUIPO_CONFIRMADO_V5"), List.of("EQUIPO_CONFIRMADO_V6")).contains(datos.plan().confirmaciones())) return;
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        String nombre = auth != null && auth.getPrincipal() instanceof CuentaService.Perfil perfil
            ? perfil.nombre() : "supervisor".equals(principal.getName()) ? "Rodrigo Soto" : principal.getName();
        exigir(Objects.equals(nombre, datos.supervisorBuceo()), "El supervisor debe coincidir con la sesión autenticada");
    }
    private Evaluacion calcular(Faena f) {
        Map<Long, Buzo> buzos = new HashMap<>();
        for (var b:catalogo.buzos())buzos.put(b.id(), b);
        return reglas.evaluar(f.datos(), buzos, evidencias(f.id()));
    }
    private void alerta(UUID id, String motivo, String usuario) {
        var a = new Alerta(UUID.randomUUID(), id, motivo, Instant.now(), usuario, "PENDIENTE", null, null);
        db.guardar("alerta", a.id(), id, a, null);
    }
}
