package cl.aquacheck.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import java.util.*;
import static cl.aquacheck.api.Model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:flujo_faenas;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop", "aquacheck.supervisor.password=clave-test-super", "aquacheck.admin.password=clave-test-admin", "aquacheck.jefe.password=clave-test-jefe", "aquacheck.jefe.centro=2"
    })
@AutoConfigureMockMvc
class FlujoFaenasTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    private static final String BASE = "/api/v1/faenas";
    private static final byte[] PNG = { (byte)137, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 0 };
    private static final byte[] JPEG = { (byte)255, (byte)216, (byte)255, 0, 0, 0, 0, 0, 0 };
    private record Caso(UUID id, DatosFaena datos, List<Evidencia> fotos) {
        String url() { return BASE + "/" + id;
        }
    }
    private Caso caso(long centro, Estado estado) {
        UUID id = UUID.randomUUID();
        var fotos = new ArrayList<Evidencia>();
        var items = new ArrayList<Item>();
        var ps = List.of(CasosReglas.persona(1, Funcion.OPERATIVO, false, 98), CasosReglas.persona(2,
                Funcion.EMERGENCIA, false, 98), CasosReglas.persona(3, Funcion.OPERATIVO, false, 98));
        var plan = new Plan("Asistente ficticio", 30, "ESPANOLA", PlanInmersion.REFERENCIA, true,
            List.of("Supervisor ficticio", "Asistente ficticio", "Marcelo Andrade", "Cristian Oyarzún",
                "Pablo Vargas"), 50);
        var base = CasosReglas.datos(ps, List.of());
        var inicial = new DatosFaena(centro, "Buceo Austral Ltda.", base.supervisorBuceo(), 20, "Reparación de red pecera",
            true, true, base.pasos().stream().map(s -> new Paso(s.descripcion(), s.medidaControl(), "Riesgo académico registrado")).toList(),
            ps, List.of(), plan);
        boolean cambiado = false;
        for (var t:Checklist.para(inicial)) for (Long participante:t.porBuzo()?List.of(1L, 2L, 3L):Collections.<Long>singletonList(null)) {
            UUID foto = UUID.randomUUID();
            Estado s = !cambiado && !t.critico()?estado:Estado.CUMPLE;
            if (s != Estado.CUMPLE)cambiado = true;
            items.add(new Item(participante, t.nombre(), s, s == Estado.CUMPLE?"":"Observación simulada",
                    foto));
            fotos.add(new Evidencia(foto, id, null, t.nombre(), participante, null, null, null, null,
                    null, ""));
        }
        for (String n:List.of("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado")) fotos.add(new Evidencia(UUID.randomUUID(),
                id, null, n, null, null, null, null, null, null, ""));
        for (Equipo e:Equipo.values()) fotos.add(new Evidencia(UUID.randomUUID(), id, e, null, null, null,
                null, null, null, null, ""));
        return new Caso(id, new DatosFaena(centro, inicial.empresaBuceo(), inicial.supervisorBuceo(),
                inicial.profundidad(), inicial.tipoFaena(), true, true, inicial.pasos(), ps, items, plan),
            fotos);
    }
    private MockHttpServletRequestBuilder sup(MockHttpServletRequestBuilder b) {
        return b.with (user("supervisor").roles("SUPERVISOR"));
    }
    private MockHttpServletRequestBuilder jefe(MockHttpServletRequestBuilder b) {
        return b.with (user("jefe").roles("JEFE_CENTRO"));
    }
    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b) {
        return b.with (user("admin").roles("ADMIN"));
    }
    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, Object dto)throws Exception {
        return b.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(dto));
    }
    private void crear(Caso c)throws Exception {
        mvc.perform(sup(json(post(BASE), new FaenaController.Crear(c.id(), c.datos())))).andExpect(status().isCreated()).andExpect(jsonPath("$.version").value(0));
    }
    private MockMultipartHttpServletRequestBuilder foto(Caso c, Evidencia e, byte[] bytes) {
        var b = multipart(c.url() + "/evidencias").file(new MockMultipartFile("archivo", "foto", "application/octet-stream",
                bytes));
        b.param("evidenciaId", e.id().toString());
        if (e.equipo() != null)b.param("equipo", e.equipo().name());
        if (e.nombreItem() != null)b.param("nombreItem", e.nombreItem());
        if (e.participanteId() != null)b.param("participanteId", e.participanteId().toString());
        return b;
    }
    private void cargarFotos(Caso c)throws Exception {
        for (var e:c.fotos())mvc.perform(sup(foto(c, e, JPEG))).andExpect(status().isCreated());
    }
    private void cerrar(Caso c, long version, int esperado)throws Exception {
        mvc.perform(sup(json(post(c.url() + "/cierre"), new FaenaController.Cerrar(version)))).andExpect(status().is(esperado));
    }
    @Test void crudVersionesYPermisos() throws Exception {
        var c = caso(1, Estado.CUMPLE);
        crear(c);
        mvc.perform(sup(get(c.url()))).andExpect(status().isOk());
        mvc.perform(jefe(get(c.url()))).andExpect(status().isForbidden());
        mvc.perform(admin(get(c.url()))).andExpect(status().isOk());
        mvc.perform(sup(json(post(BASE), new FaenaController.Crear(c.id(), c.datos())))).andExpect(status().isCreated());
        var d = caso(2, Estado.CUMPLE).datos();
        mvc.perform(sup(json(post(BASE), new FaenaController.Crear(c.id(), d)))).andExpect(status().isConflict());
        mvc.perform(sup(json(put(c.url()), new FaenaController.Actualizar(5L, d)))).andExpect(status().isConflict());
        mvc.perform(sup(json(put(c.url()), new FaenaController.Actualizar(0L, d)))).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        mvc.perform(jefe(get(c.url()))).andExpect(status().isOk());
        mvc.perform(sup(delete(c.url()))).andExpect(status().isNoContent());
        mvc.perform(sup(get(c.url()))).andExpect(status().isNotFound());
        mvc.perform(sup(json(post(BASE), new FaenaController.Crear(null, d)))).andExpect(status().isBadRequest());
        var invalido = caso(9999, Estado.CUMPLE);
        mvc.perform(sup(json(post(BASE), new FaenaController.Crear(invalido.id(), invalido.datos())))).andExpect(status().isBadRequest());
    }
    @Test void fotosCierrePostYAlertas()throws Exception {
        var c = caso(2, Estado.CUMPLE);
        crear(c);
        var primera = c.fotos().getFirst();
        mvc.perform(sup(foto(c, primera, new byte[12]))).andExpect(status().isBadRequest());
        cargarFotos(c);
        mvc.perform(sup(foto(c, primera, JPEG))).andExpect(status().isCreated());
        mvc.perform(sup(foto(c, primera, PNG))).andExpect(status().isConflict());
        mvc.perform(sup(get(c.url() + "/evidencias/" + primera.id() + "/archivo"))).andExpect(status().isOk()).andExpect(content().bytes(JPEG));
        mvc.perform(sup(get(c.url() + "/evidencias/" + primera.id() + "/referencia"))).andExpect(status().isNotFound());
        mvc.perform(sup(get(c.url() + "/evaluacion"))).andExpect(jsonPath("$.aprobado").value(true));
        cerrar(c, 0, 200);
        cerrar(c, 0, 200);
        mvc.perform(sup(get(c.url() + "/intentos"))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(sup(get(c.url() + "/evaluacion"))).andExpect(jsonPath("$.resultado").value("CUMPLE"));
        mvc.perform(sup(get(c.url()))).andExpect(jsonPath("$.cerrado").value(false));
        mvc.perform(jefe(json(post("/api/v1/puertos/2"), new PuertoController.Cambio("DESCONOCIDO", "Consulta pendiente")))).andExpect(status().isOk());
        mvc.perform(jefe(json(post(c.url() + "/decision"), new FaenaController.Decision(1L, "AUTORIZADA",
                "Revisión académica")))).andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("Falta comprobar el estado del puerto en SITPORT"));
        mvc.perform(jefe(json(post(c.url() + "/decision"), new FaenaController.Decision(1L, "AUTORIZADA",
                "Revisión académica", "  ")))).andExpect(status().isBadRequest());
        mvc.perform(sup(json(post(c.url() + "/decision"), new FaenaController.Decision(1L, "AUTORIZADA",
                "Revisión académica", "Verificación simulada SITPORT")))).andExpect(status().isForbidden());
        mvc.perform(jefe(json(post(c.url() + "/decision"), new FaenaController.Decision(1L, "AUTORIZADA",
                "Revisión académica", "Verificación simulada SITPORT")))).andExpect(status().isOk()).andExpect(jsonPath("$.cerrado").value(true));
        mvc.perform(jefe(get("/api/v1/puertos/2"))).andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("SIN_RESTRICCION"))
            .andExpect(jsonPath("$.responsable").value("jefe"))
            .andExpect(jsonPath("$.motivo").value("Verificación simulada SITPORT"));
        mvc.perform(sup(delete(c.url()))).andExpect(status().isConflict());
        var postDatos = List.of(new Bitacora(1L, 22, 30, 25, 10, "Sin novedad", "", "SIMULACION"), new Bitacora(2L,
                null, null, null, null, "No realizó inmersión", "", "SIMULACION"), new Bitacora(3L, 20,
                25, 24, 9, "Sin novedad", "", "SIMULACION"));
        var req = new FaenaController.Post(2L, postDatos);
        mvc.perform(sup(json(post(c.url() + "/bitacora"), new FaenaController.Post(2L, List.of())))).andExpect(status().isBadRequest());
        mvc.perform(sup(json(post(c.url() + "/bitacora"), req))).andExpect(status().isOk()).andExpect(jsonPath("$.bitacoras.length()").value(3));
        mvc.perform(sup(json(post(c.url() + "/bitacora"), req))).andExpect(status().isOk());
        mvc.perform(sup(get(c.url() + "/bitacora"))).andExpect(status().isOk());
        mvc.perform(sup(get(c.url() + "/informe.pdf"))).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        var alertas = mapper.readValue(mvc.perform(jefe(get("/api/v1/alertas"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(),
            Alerta[].class);
        var alerta = Arrays.stream(alertas).filter(a -> a.faenaId().equals(c.id())).findFirst().orElseThrow();
        for (int i = 0; i<2; i++)mvc.perform(jefe(put("/api/v1/alertas/" + alerta.id() + "/revision"))).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("REVISADA"));
        var siguiente = caso(2, Estado.CUMPLE);
        crear(siguiente);
        var equipo = siguiente.fotos().stream().filter(e -> e.equipo() == Equipo.MALETA).findFirst().orElseThrow();
        mvc.perform(sup(foto(siguiente, equipo, PNG))).andExpect(status().isCreated()).andExpect(jsonPath("$.referenciaId").isNotEmpty());
        mvc.perform(sup(get(siguiente.url() + "/evidencias/" + equipo.id() + "/referencia"))).andExpect(status().isOk()).andExpect(content().bytes(JPEG));
    }
    @Test void rojoNoPermiteRevision()throws Exception {
        var c = caso(2, Estado.CUMPLE);
        crear(c);
        cerrar(c, 0, 409);
        mvc.perform(jefe(get(c.url() + "/revision"))).andExpect(jsonPath("$.estado").value("BLOQUEADA"));
        mvc.perform(jefe(json(post(c.url() + "/revision"), new FaenaController.SolicitudRevision(1L, "Revisar fotos")))).andExpect(status().isBadRequest());
        mvc.perform(sup(json(post(c.url() + "/bitacora"), new FaenaController.Post(1L, List.of())))).andExpect(status().isBadRequest());
        mvc.perform(sup(delete(c.url()))).andExpect(status().isBadRequest());
    }
    @Test void amarilloCorreccionYReevaluacion()throws Exception {
        var c = caso(2, Estado.OBSERVADO);
        crear(c);
        cargarFotos(c);
        cerrar(c, 0, 409);
        mvc.perform(jefe(get(c.url() + "/revision"))).andExpect(jsonPath("$.estado").value("PENDIENTE_REVISION"));
        mvc.perform(jefe(json(post(c.url() + "/revision"), new FaenaController.SolicitudRevision(1L, "x")))).andExpect(status().isBadRequest());
        mvc.perform(jefe(json(post(c.url() + "/revision"), new FaenaController.SolicitudRevision(1L, "Revisar observación")))).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CORRECCION_SOLICITADA"));
        mvc.perform(sup(json(post(c.url() + "/correccion"), new FaenaController.Correccion(2L, c.datos().items(),
                "Sin cambios")))).andExpect(status().isBadRequest());
        var items = c.datos().items().stream().map(i -> i.estado() == Estado.OBSERVADO?new Item(i.participanteId(),
                i.nombre(), Estado.CUMPLE, "Corrección documentada", i.evidenciaId()):i).toList();
        mvc.perform(sup(json(post(c.url() + "/correccion"), new FaenaController.Correccion(2L, items,
                "Se corrigió el ítem")))).andExpect(status().isOk()).andExpect(jsonPath("$.cerrado").value(false));
        mvc.perform(jefe(get(c.url() + "/revision"))).andExpect(jsonPath("$.estado").value("PENDIENTE_REVISION")).andExpect(jsonPath("$.eventos.length()").value(2));
    }
}
