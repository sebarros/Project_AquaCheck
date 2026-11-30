package cl.aquacheck.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.util.*;
import static cl.aquacheck.api.Model.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:catalogo_flujo;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop", "aquacheck.supervisor.password=clave-test-super", "aquacheck.admin.password=clave-test-admin", "aquacheck.jefe.password=clave-test-jefe"
    })
@AutoConfigureMockMvc
class CatalogoFlujoTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Test void centrosCatalogosPanelYSesiones()throws Exception {
        var admin = user("admin").roles("ADMIN");
        var sup = user("supervisor").roles("SUPERVISOR");
        mvc.perform(get("/api/v1/sesion").with (admin)).andExpect(jsonPath("$.rol").value("ADMIN"));
        mvc.perform(get("/api/v1/sesion").with (sup)).andExpect(jsonPath("$.rol").value("SUPERVISOR"));
        mvc.perform(get("/api/v1/catalogos").with (sup)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/centros").with (sup)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/centros/2").with (sup)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/panel/centros").with (admin)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/panel/buzos").with (admin)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/panel/empresas").with (admin)).andExpect(status().isOk());
        mvc.perform(get("/admin").with (admin)).andExpect(status().isOk()).andExpect(forwardedUrl("/admin/index.html"));
        mvc.perform(post("/api/v1/centros").with (admin).contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\"}")).andExpect(status().isBadRequest());
        var resp = mvc.perform(post("/api/v1/centros").with (admin).contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Centro de prueba\"}")).andExpect(status().isCreated()).andReturn();
        long id = mapper.readValue(resp.getResponse().getContentAsByteArray(), Centro.class).id();
        mvc.perform(put("/api/v1/centros/" + id).with (admin).contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Centro actualizado\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Centro actualizado"));
        mvc.perform(delete("/api/v1/centros/" + id).with (sup)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/centros/" + id).with (admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/centros/" + id).with (sup)).andExpect(status().isNotFound());
    }
    @Test void catalogoBuzosValidacionesYEliminacion()throws Exception {
        var admin = user("admin").roles("ADMIN");
        var sup = user("supervisor").roles("SUPERVISOR");
        var b = new Buzo(null, "Buzo temporal test", Categoria.INTERMEDIO, BuzoFicha.EMPRESAS.getFirst(),
            30, true, false, 90, "", 24.0);
        mvc.perform(get("/api/v1/buzos").param("buscar", "MARCELO").with (sup)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/v1/buzos").with (admin).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        var resp = mvc.perform(post("/api/v1/buzos").with (admin).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(b))).andExpect(status().isCreated()).andReturn();
        long id = mapper.readValue(resp.getResponse().getContentAsByteArray(), Buzo.class).id();
        mvc.perform(put("/api/v1/buzos/" + id).with (admin).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/buzos/" + id).with (admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/buzos/" + id).with (sup)).andExpect(status().isNotFound());
    }
}
