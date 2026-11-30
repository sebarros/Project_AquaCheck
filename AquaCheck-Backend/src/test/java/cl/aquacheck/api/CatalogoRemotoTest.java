package cl.aquacheck.api;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static cl.aquacheck.api.Model.*;

class CatalogoRemotoTest {
    @Test void consultasEscriturasYFallos() throws Exception {
        var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var codigo = new java.util.concurrent.atomic.AtomicInteger(200);
        var auth = new AtomicReference<String>();
        var ruta = new AtomicReference<String>();
        String ficha = "{\"id\":1,\"nombre\":\"Buzo test\",\"categoria\":\"INTERMEDIO\",\"empresa\":\"Empresa\",\"edad\":30,\"examenVigente\":true,\"testEsfuerzo\":false,\"notaEscuela\":90,\"restriccion\":\"\",\"imc\":24.0}";
        servidor.createContext("/", x -> {
            try {
                auth.set(x.getRequestHeaders().getFirst("Authorization"));
                ruta.set(x.getRequestURI().getPath());
                x.getRequestBody().readAllBytes();
                int c = codigo.get();
                String body = c == 200?(x.getRequestMethod().equals("GET")?(ruta.get().endsWith("centros")?"[{\"id\":2,\"nombre\":\"Centro test\"}]":"[" + ficha + "]"):ficha):"";
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                x.getResponseHeaders().set("Content-Type", "application/json");
                x.sendResponseHeaders(c, c == 204? - 1:bytes.length);
                if (c != 204)x.getResponseBody().write(bytes);
            } finally { x.close();
            }
            });
        servidor.start();
        try {
            var gateway = new CatalogoConfig().remoto("http://127.0.0.1:" + servidor.getAddress().getPort(),
                "sup-test", "admin-test");
            var b = gateway.buzos().getFirst();
            assertEquals("Buzo test", b.nombre());
            assertEquals(basic("supervisor:sup-test"), auth.get());
            assertEquals(2L, gateway.centros().getFirst().id());
            assertEquals(b, gateway.buzo(1L));
            assertEquals(400, assertThrows(ResponseStatusException.class, () -> gateway.buzo(9L)).getStatusCode().value());
            assertEquals(b, gateway.crearBuzo(b));
            assertEquals(basic("admin:admin-test"), auth.get());
            assertEquals(b, gateway.editarBuzo(1L, b));
            assertEquals("/api/v1/buzos/1", ruta.get());
            for (int c:new int[] { 400, 404, 409, 500, 204 }) {
                codigo.set(c);
                assertEquals(c == 204 || c == 500?503:c, assertThrows(ResponseStatusException.class, () -> gateway.crearBuzo(b)).getStatusCode().value());
            }
            codigo.set(204);
            gateway.borrarBuzo(1L);
            assertEquals("/api/v1/buzos/1", ruta.get());
            assertEquals(basic("admin:admin-test"), auth.get());
            for (int c:new int[] { 400, 404, 409, 500 }) {
                codigo.set(c);
                assertEquals(c == 500?503:c, assertThrows(ResponseStatusException.class, () -> gateway.borrarBuzo(1L)).getStatusCode().value());
            }
            codigo.set(500);
            assertEquals(503, assertThrows(ResponseStatusException.class, gateway::buzos).getStatusCode().value());
            codigo.set(204);
            assertEquals(503, assertThrows(ResponseStatusException.class, gateway::centros).getStatusCode().value());
        } finally { servidor.stop(0);
        }
    }
    private static String basic(String s) {
        return "Basic " + Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
