package cl.aquacheck.api;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Uses a loopback HTTP server to exercise the real RestClient integration. */
class GestionRemotaTest {
    @Test void panelYAutenticacionContraCatalogo() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var codigo = new AtomicInteger(200);
        var ruta = new AtomicReference<String>();
        var metodo = new AtomicReference<String>();
        var auth = new AtomicReference<String>();
        var enviado = new AtomicReference<String>();
        var sesion = new AtomicReference<>("{\"usuario\":\"jefa.prueba\",\"nombre\":\"Jefa Prueba\",\"rol\":\"JEFE_CENTRO\",\"centroId\":\"2\"}");
        String perfil = "{\"usuario\":\"jefa.prueba\",\"nombre\":\"Jefa Prueba\",\"rol\":\"JEFE_CENTRO\",\"centroId\":2,\"activo\":true}";
        String centro = "{\"id\":2,\"nombre\":\"Centro Prueba\",\"region\":\"Los Lagos\"}";
        server.createContext("/", x -> {
            try {
                ruta.set(x.getRequestURI().getPath()); metodo.set(x.getRequestMethod());
                auth.set(x.getRequestHeaders().getFirst("Authorization"));
                enviado.set(new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                String body;
                if (ruta.get().endsWith("/sesion")) body = sesion.get();
                else {
                    body = ruta.get().contains("/usuarios") ? perfil : centro;
                    if (metodo.get().equals("GET")) body = "[" + body + "]";
                }
                int status = codigo.get();
                byte[] bytes = (status == 200 ? body : "").getBytes(StandardCharsets.UTF_8);
                x.getResponseHeaders().set("Content-Type", "application/json");
                x.sendResponseHeaders(status, bytes.length);
                x.getResponseBody().write(bytes);
            } finally { x.close(); }
        });
        server.start();
        var env = new MockEnvironment().withProperty("CATALOGO_URL", "http://127.0.0.1:" + server.getAddress().getPort())
                .withProperty("aquacheck.admin.password", "clave-admin-prueba");
        env.setActiveProfiles("operaciones");
        var cuentas = mock(CuentaService.class);
        var panel = new PanelGestionController(env, cuentas, mock(DatosService.class), null);
        var provider = new CuentaAuthProvider(cuentas, env);
        var login = UsernamePasswordAuthenticationToken.unauthenticated("jefa.prueba", "clave-jefa-prueba");
        try {
            assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
            assertFalse(provider.supports(org.springframework.security.authentication.AnonymousAuthenticationToken.class));
            assertNull(provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("admin", "x")));
            var result = provider.authenticate(login);
            assertTrue(result.isAuthenticated());
            assertEquals("ROLE_JEFE_CENTRO", result.getAuthorities().iterator().next().getAuthority());
            assertEquals(2L, ((CuentaService.Perfil) result.getPrincipal()).centroId());
            assertEquals(basic("jefa.prueba:clave-jefa-prueba"), auth.get());
            sesion.set("{\"nombre\":\"Supervisor\",\"rol\":\"SUPERVISOR\",\"centroId\":\"\"}");
            assertNull(((CuentaService.Perfil) provider.authenticate(login).getPrincipal()).centroId());
            sesion.set("{\"rol\":\"DESCONOCIDO\"}");
            assertThrows(BadCredentialsException.class, () -> provider.authenticate(login));
            sesion.set("null");
            assertThrows(BadCredentialsException.class, () -> provider.authenticate(login));
            assertEquals("jefa.prueba", panel.usuarios().getFirst().usuario());
            assertEquals(basic("admin:clave-admin-prueba"), auth.get());
            var cambio = new CuentaService.Cambio("jefa.prueba", "Jefa Prueba", "JEFE_CENTRO", 2L, true, "clave-temporal");
            assertEquals("jefa.prueba", panel.crear("1", cambio, () -> "admin").usuario());
            assertEquals("POST", metodo.get()); assertEquals("/api/v1/usuarios", ruta.get());
            assertTrue(enviado.get().contains("jefa.prueba"));
            assertEquals("jefa.prueba", panel.editar("1", "jefa.prueba", cambio, () -> "admin").usuario());
            assertEquals("PUT", metodo.get()); assertEquals("/api/v1/usuarios/jefa.prueba", ruta.get());
            assertEquals(2L, panel.centros().getFirst().id());
            var c = new Model.Centro(2L, "Centro Prueba", "Los Lagos");
            assertEquals(c, panel.crearCentro("1", c));
            assertEquals("POST", metodo.get()); assertEquals("/api/v1/centros", ruta.get());
            assertEquals(c, panel.editarCentro("1", 2L, c));
            assertEquals("PUT", metodo.get()); assertEquals("/api/v1/centros/2", ruta.get());
            codigo.set(409);
            assertEquals(409, assertThrows(ResponseStatusException.class, () -> panel.crearCentro("1", c)).getStatusCode().value());
            for (int estado : new int[]{401, 403}) {
                codigo.set(estado);
                assertThrows(BadCredentialsException.class, () -> provider.authenticate(login));
            }
            codigo.set(500);
            assertThrows(AuthenticationServiceException.class, () -> provider.authenticate(login));
            verifyNoInteractions(cuentas);
        } finally { server.stop(0); }
        assertEquals(503, assertThrows(ResponseStatusException.class, panel::centros).getStatusCode().value());
        assertThrows(AuthenticationServiceException.class, () -> provider.authenticate(login));
    }
    private static String basic(String s) {
        return "Basic " + Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
