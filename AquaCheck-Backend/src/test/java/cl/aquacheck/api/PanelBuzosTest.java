package cl.aquacheck.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static cl.aquacheck.api.Model.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:panel_buzos;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","aquacheck.supervisor.password=clave-test-super","aquacheck.admin.password=clave-test-admin","aquacheck.jefe.password=clave-test-jefe"})
@AutoConfigureMockMvc
class PanelBuzosTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Test void altaEdicionYPermisos() throws Exception {
        String empresa=BuzoFicha.EMPRESAS.getFirst();
        var ficha=new Buzo(null,"Buzo ficticio de prueba",Categoria.INTERMEDIO,empresa,35,true,false,90,"",24.0);
        String json=mapper.writeValueAsString(ficha);
        mvc.perform(post("/api/v1/panel/buzos").with(httpBasic("supervisor","clave-test-super")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/panel/buzos").with(httpBasic("jefe","clave-test-jefe")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/panel/buzos").with(httpBasic("admin","clave-test-admin")).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        var response=mvc.perform(post("/api/v1/panel/buzos").with(httpBasic("admin","clave-test-admin")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated()).andReturn();
        Long id=mapper.readValue(response.getResponse().getContentAsString(),Buzo.class).id();
        mvc.perform(get("/api/v1/buzos/"+id).with(httpBasic("supervisor","clave-test-super"))).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value(ficha.nombre()));
        mvc.perform(post("/api/v1/panel/buzos").with(httpBasic("admin","clave-test-admin")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isConflict());
        var editado=new Buzo(id,ficha.nombre(),Categoria.PROFESIONAL,empresa,46,false,false,95,"Restricción simulada",25.0);
        mvc.perform(put("/api/v1/panel/buzos/"+id).with(httpBasic("admin","clave-test-admin")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(editado))).andExpect(status().isOk()).andExpect(jsonPath("$.edad").value(46)).andExpect(jsonPath("$.examenVigente").value(false));
        mvc.perform(put("/api/v1/panel/buzos/"+id).with(httpBasic("jefe","clave-test-jefe")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(editado))).andExpect(status().isForbidden());
        var renombrado=new Buzo(id,"Otro nombre ficticio",Categoria.PROFESIONAL,empresa,46,false,false,95,"",25.0);
        mvc.perform(put("/api/v1/panel/buzos/"+id).with(httpBasic("admin","clave-test-admin")).header("X-AquaCheck-Panel","1").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(renombrado))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/buzos/"+id).with(httpBasic("jefe","clave-test-jefe"))).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value(ficha.nombre())).andExpect(jsonPath("$.edad").value(46));
    }
}
