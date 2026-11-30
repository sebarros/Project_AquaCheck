package cl.aquacheck.api;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:pruebas;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop", "aquacheck.supervisor.password=clave-test-super", "aquacheck.admin.password=clave-test-admin", "aquacheck.jefe.password=clave-test-jefe", "aquacheck.jefe.centro=2"
    })
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc mvc;
    @Test void sinCredenciales() throws Exception {
        mvc.perform(get("/api/v1/buzos")).andExpect(status().isUnauthorized());
    }
    @Test void buzosYRoles() throws Exception {
        mvc.perform(get("/api/v1/buzos").with (httpBasic("supervisor", "clave-test-super"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(8));
        mvc.perform(get("/api/v1/alertas").with (httpBasic("supervisor", "clave-test-super"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/alertas").with (httpBasic("admin", "clave-test-admin"))).andExpect(status().isOk());
    }
    @Test void jefeYPermisos() throws Exception {
        mvc.perform(get("/api/v1/sesion").with (httpBasic("jefe", "clave-test-jefe"))).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("JEFE_CENTRO")).andExpect(jsonPath("$.centroId").value("2"));
        mvc.perform(get("/api/v1/faenas").with (httpBasic("jefe", "clave-test-jefe"))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/faenas").with (httpBasic("jefe", "clave-test-jefe"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with (httpBasic("jefe", "clave-test-jefe"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/faenas/00000000-0000-0000-0000-000000000001/revision").with (httpBasic("supervisor",
                "clave-test-super"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/alertas/00000000-0000-0000-0000-000000000001/revision").with (httpBasic("supervisor",
                "clave-test-super"))).andExpect(status().isForbidden());
    }
    @Test void swagger() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
