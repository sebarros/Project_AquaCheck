package cl.aquacheck.api;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static cl.aquacheck.api.Model.*;
class InfraestructuraTest {
    @Test void seguridadCredencialesInvalidas() {
        var c = new SecurityConfig();
        assertThrows(IllegalStateException.class, () -> c.users("corta", "admin-test", ""));
        assertThrows(IllegalStateException.class, () -> c.users("super-test", "super-test", ""));
        assertThrows(IllegalStateException.class, () -> c.users("super-test", "admin-test", "admin-test"));
        assertThrows(IllegalStateException.class, () -> c.users("super-test", "admin-test", "jefe"));
        var u = c.users("super-test", "admin-test", "");
        assertThrows(UsernameNotFoundException.class, () -> u.loadUserByUsername("jefe"));
        assertTrue(c.encoder().matches("super-test", u.loadUserByUsername("supervisor").getPassword()));
    }
    @Test void datosInexistentesYSerializacion() throws Exception {
        var repo = mock(RegistroRepository.class);
        var mapper = mock(ObjectMapper.class);
        var service = new DatosService(repo, mapper);
        when (repo.findById("centro:1")).thenReturn(Optional.empty());
        when (repo.bloquear("centro:1")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.obtener("centro",
                1, Centro.class)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.bloquear("centro",
                1, Centro.class)).getStatusCode().value());
        var fila = new Registro("centro:1", "centro", null, "invalido", null);
        var b = new Centro(1L, "Centro");
        when (mapper.readValue("invalido", Centro.class)).thenThrow(new JsonProcessingException("error") {});
        when (mapper.writeValueAsString(b)).thenThrow(new JsonProcessingException("error") {});
        assertThrows(IllegalStateException.class, () -> service.leer(fila, Centro.class));
        assertThrows(IllegalStateException.class, () -> service.guardar("centro", 1, null, b, null));
    }
    @Test void consultasDeMetadatosSinCargarImagenes() throws Exception {
        var repo = mock(RegistroRepository.class);
        var mapper = new ObjectMapper();
        var service = new DatosService(repo, mapper);
        var centro = new Centro(1L, "Centro");
        String json = mapper.writeValueAsString(centro);
        var id = UUID.randomUUID();
        when(repo.contenidosPorTipo("centro")).thenReturn(List.of(json));
        when(repo.contenidosAsociados("centro", id.toString())).thenReturn(List.of(json));
        assertEquals(List.of(centro), service.todos("centro", Centro.class));
        assertEquals(List.of(centro), service.asociados("centro", id, Centro.class));
        verify(repo).contenidosPorTipo("centro");
        verify(repo).contenidosAsociados("centro", id.toString());
        verifyNoMoreInteractions(repo);
    }
    @Test void sinSesionNoHayAcceso() {
        SecurityContextHolder.clearContext();
        var acceso = new AccesoFaena(2);
        assertFalse(acceso.visible(null));
        assertThrows(ResponseStatusException.class, () -> acceso.exigir(null));
    }
}
