package cl.aquacheck.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integration tests with an isolated H2 database; no calls to Render. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:gestion_cuentas;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "aquacheck.supervisor.password=clave-test-super",
    "aquacheck.admin.password=clave-test-admin",
    "aquacheck.jefe.password=clave-test-jefe"
})
@AutoConfigureMockMvc
class GestionCuentasTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired DatosService db;
    @Autowired CuentaService cuentas;
    static final String PANEL = "/api/v1/panel/gestion";
    static final String USUARIOS = "/api/v1/usuarios";
    static final String SESION = "/api/v1/sesion";
    static final String CLAVE = "Prueba-segura-123";
    private String json(Object o) throws Exception { return mapper.writeValueAsString(o); }
    private CuentaService.Cambio cambio(String usuario, String nombre, String rol, Long centro, Boolean activo, String clave) {
        return new CuentaService.Cambio(usuario, nombre, rol, centro, activo, clave);
    }
    @Test void altaEdicionAutenticacionAuditoriaYPermisos() throws Exception {
        var admin = httpBasic("admin", "clave-test-admin");
        var sup = httpBasic("supervisor", "clave-test-super");
        var alta = cambio("  JEFA.TEST  ", "  Jefa ficticia  ", "JEFE_CENTRO", 2L, null, CLAVE);
        mvc.perform(get(PANEL + "/usuarios").with(sup)).andExpect(status().isForbidden());
        mvc.perform(post(PANEL + "/usuarios").with(admin).header("X-AquaCheck-Panel", "0")
                .contentType(MediaType.APPLICATION_JSON).content(json(alta))).andExpect(status().isForbidden());
        mvc.perform(post(PANEL + "/usuarios").with(admin).header("X-AquaCheck-Panel", "1")
                .contentType(MediaType.APPLICATION_JSON).content(json(alta))).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("jefa.test"))
                .andExpect(jsonPath("$.nombre").value("Jefa ficticia"))
                .andExpect(jsonPath("$.centroId").value(2)).andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.hash").doesNotExist()).andExpect(jsonPath("$.clave").doesNotExist());
        mvc.perform(get(SESION).with(httpBasic("jefa.test", CLAVE))).andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("JEFE_CENTRO")).andExpect(jsonPath("$.centroId").value("2"));
        mvc.perform(get(SESION).with(httpBasic("jefa.test", "incorrecta"))).andExpect(status().isUnauthorized());
        mvc.perform(get(SESION).with(httpBasic("inexistente.test", CLAVE))).andExpect(status().isUnauthorized());
        mvc.perform(get(PANEL + "/usuarios").with(httpBasic("jefa.test", CLAVE))).andExpect(status().isForbidden());
        var guardada = db.obtener("cuenta", "jefa.test", CuentaService.Cuenta.class);
        assertNotEquals(CLAVE, guardada.hash());
        assertEquals("jefa.test", guardada.perfil().getName());
        mvc.perform(post(USUARIOS).with(admin).contentType(MediaType.APPLICATION_JSON).content(json(alta)))
                .andExpect(status().isConflict());
        var editar = cambio("otro", "Jefa actualizada", "JEFE_CENTRO", 2L, false, "");
        mvc.perform(put(PANEL + "/usuarios/jefa.test").with(admin).header("X-AquaCheck-Panel", "1")
                .contentType(MediaType.APPLICATION_JSON).content(json(editar))).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("jefa.test")).andExpect(jsonPath("$.activo").value(false));
        assertEquals(guardada.hash(), db.obtener("cuenta", "jefa.test", CuentaService.Cuenta.class).hash());
        mvc.perform(get(SESION).with(httpBasic("jefa.test", CLAVE))).andExpect(status().isUnauthorized());
        var nuevo = cambio("jefa.test", "Supervisora de prueba", "SUPERVISOR", 2L, true, "Clave-nueva-123");
        mvc.perform(put(USUARIOS + "/jefa.test").with(admin).contentType(MediaType.APPLICATION_JSON).content(json(nuevo)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("SUPERVISOR"));
        assertNull(cuentas.autenticar("jefa.test", CLAVE));
        assertNull(cuentas.autenticar("jefa.test", "Clave-nueva-123").centroId());
        mvc.perform(get(USUARIOS).with(admin)).andExpect(status().isOk());
        mvc.perform(get(PANEL + "/usuarios").with(admin)).andExpect(status().isOk());
        var eventos = db.todos("cuenta_evento", CuentaService.Evento.class).stream()
                .filter(e -> e.usuario().equals("jefa.test")).toList();
        assertEquals(3, eventos.size());
        assertTrue(eventos.stream().allMatch(e -> e.responsable().equals("admin") && e.fecha() != null));
        assertEquals(1, eventos.stream().filter(e -> e.accion().equals("CREADA")).count());
        assertEquals(2, eventos.stream().filter(e -> e.accion().equals("ACTUALIZADA")).count());
    }
    @Test void rechazaDatosInvalidosYGestionaCentros() throws Exception {
        var admin = httpBasic("admin", "clave-test-admin");
        for (var c : List.of(
                cambio("admin", "Nombre valido", "ADMIN", null, true, CLAVE),
                cambio("a", "Nombre valido", "ADMIN", null, true, CLAVE),
                cambio("test.mal", "abc", "ADMIN", null, true, CLAVE),
                cambio("test.mal", "Nombre valido", "OTRO", null, true, CLAVE),
                cambio("test.mal", "Nombre valido", "JEFE_CENTRO", null, true, CLAVE),
                cambio("test.mal", "Nombre valido", "JEFE_CENTRO", -999L, true, CLAVE),
                cambio("test.mal", "Nombre valido", "ADMIN", null, true, "corta"),
                cambio("test.mal", "Nombre valido", "ADMIN", null, true, "a".repeat(73)))) {
            mvc.perform(post(USUARIOS).with(admin).contentType(MediaType.APPLICATION_JSON).content(json(c)))
                    .andExpect(status().isBadRequest());
        }
        var alta = cambio("admin.test", "Admin de prueba", "ADMIN", null, true, CLAVE);
        mvc.perform(put(USUARIOS + "/no.existe").with(admin).contentType(MediaType.APPLICATION_JSON).content(json(alta)))
                .andExpect(status().isNotFound());
        mvc.perform(post(USUARIOS).with(admin).contentType(MediaType.APPLICATION_JSON).content(json(alta)))
                .andExpect(status().isCreated());
        mvc.perform(get(USUARIOS).with(httpBasic("admin.test", CLAVE))).andExpect(status().isOk());
        mvc.perform(get(PANEL + "/centros").with(admin)).andExpect(status().isOk());
        var centro = new Model.Centro(null, "  Centro de pruebas  ", " Los Lagos ");
        var res = mvc.perform(post(PANEL + "/centros").with(admin).header("X-AquaCheck-Panel", "1")
                .contentType(MediaType.APPLICATION_JSON).content(json(centro))).andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Centro de pruebas")).andReturn();
        long id = mapper.readValue(res.getResponse().getContentAsString(), Model.Centro.class).id();
        mvc.perform(put(PANEL + "/centros/" + id).with(admin).header("X-AquaCheck-Panel", "1")
                .contentType(MediaType.APPLICATION_JSON).content(json(new Model.Centro(id, "Centro actualizado", ""))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Centro actualizado"));
        assertNull(db.obtener("centro", id, Model.Centro.class).region());
        mvc.perform(put(PANEL + "/centros/" + id).with(admin).header("X-AquaCheck-Panel", "1")
                .contentType(MediaType.APPLICATION_JSON).content(json(new Model.Centro(id, "", null))))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/centros/" + id).with(admin)).andExpect(status().isNoContent());
    }
}
