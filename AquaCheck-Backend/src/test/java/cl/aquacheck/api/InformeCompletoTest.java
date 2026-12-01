package cl.aquacheck.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import static cl.aquacheck.api.Model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InformeCompletoTest {
    @Test void informeConMultiplesPaginasEvidenciasYBitacora() throws Exception {
        var db = mock(DatosService.class);
        var id = UUID.randomUUID();
        var actual = UUID.randomUUID();
        var referencia = UUID.randomUUID();
        var corrupta = UUID.randomUUID();
        var sinArchivo = UUID.randomUUID();
        var ahora = Instant.parse("2026-11-01T12:00:00Z");
        var evaluacion = new Evaluacion(Resultado.OBSERVADO, false, List.of("Revision pendiente"));
        // Exercise wrapping, long unbroken tokens, Unicode fallback, and new pages.
        var detalle = "Observacion de prueba ".repeat(40) + "X".repeat(140) + "\nRegistro\tposterior 🚧";
        var inmersion = new Bitacora(1L, 12, 15, 6, 5, "Sin novedad", detalle, "MANUAL", 97, 1, 60);
        var superficie = new Bitacora(2L, null, null, null, null, "No realizó inmersión", "Apoyo en superficie", "MANUAL", null, 0, null);
        var plan = new Plan("Asistente de prueba", 15, "AMERICANA", PlanInmersion.REFERENCIA, true, List.of("EQUIPO_CONFIRMADO_V6"), 100);
        var datos = new DatosFaena(2L, "Empresa prueba", "Supervisor prueba", 12, "Inspeccion", true, true,
                List.of(new Paso("Preparacion", "Control del area", "Interferencia")),
                List.of(new Participante(1L, Funcion.OPERATIVO, true, 36.5, 120, 80, 97, 70, null, false, false, false, false)),
                List.of(new Item(1L, "Regulador", Estado.CUMPLE, "Revisado", actual)), plan);
        var faena = new Faena(id, 1L, datos, "supervisor", ahora, true, evaluacion, ahora, List.of(inmersion, superficie), "FINALIZADA");
        byte[] png;
        try (var salida = new ByteArrayOutputStream()) {
            assertTrue(ImageIO.write(new BufferedImage(100, 80, BufferedImage.TYPE_INT_RGB), "png", salida));
            png = salida.toByteArray();
        }
        when(db.asociados("revision", id, FaenaController.EventoRevision.class)).thenReturn(List.of(
                new FaenaController.EventoRevision(UUID.randomUUID(), id, "AUTORIZAR", "Revision registrada", ahora, "jefa")));
        when(db.asociados("intento", id, Intento.class)).thenReturn(List.of(new Intento(UUID.randomUUID(), id, ahora, "supervisor", evaluacion)));
        when(db.asociados("alerta", id, Alerta.class)).thenReturn(List.of(new Alerta(UUID.randomUUID(), id, "Alerta de prueba", ahora, "supervisor", "PENDIENTE", null, null)));
        when(db.asociados("evidencia", id, Evidencia.class)).thenReturn(List.of(
                new Evidencia(actual, id, Equipo.ALETAS, "Aletas", 1L, ahora, "supervisor", "REGISTRADA", "image/png", referencia, ""),
                new Evidencia(corrupta, id, Equipo.CENSUS, null, null, ahora, "supervisor", "REGISTRADA", "image/png", null, ""),
                new Evidencia(sinArchivo, id, null, "Sin foto", null, ahora, "supervisor", "REGISTRADA", "image/png", null, "")));
        when(db.fila("evidencia", actual)).thenReturn(new Registro("evidencia:"+actual, "evidencia", id.toString(), "{}", png));
        when(db.fila("evidencia", referencia)).thenReturn(new Registro("evidencia:"+referencia, "evidencia", id.toString(), "{}", png));
        when(db.fila("evidencia", corrupta)).thenReturn(new Registro("evidencia:"+corrupta, "evidencia", id.toString(), "{}", new byte[]{1,2,3}));
        when(db.fila("evidencia", sinArchivo)).thenReturn(new Registro("evidencia:"+sinArchivo, "evidencia", id.toString(), "{}", null));
        when(db.existe("evidencia", referencia)).thenReturn(true);
        when(db.existe("post", id)).thenReturn(true);
        when(db.obtener("post", id, RegistroPost.class)).thenReturn(new RegistroPost(id, ahora, "supervisor", faena.bitacoras(), "Cierre de prueba"));
        var informe = new InformeFaena(db, new ObjectMapper());
        byte[] pdf = informe.obtener(faena, "supervisor");
        try (var doc = Loader.loadPDF(pdf)) {
            assertTrue(doc.getNumberOfPages() > 1);
            var texto = new PDFTextStripper().getText(doc);
            assertTrue(texto.contains("Regulador"));
            assertTrue(texto.contains("Intervalo de superficie: 60 min"));
            assertTrue(texto.contains("Saturación posterior: 97%"));
            assertTrue(texto.contains("Cierre de prueba"));
            assertTrue(texto.contains("Alerta de prueba"));
            assertTrue(texto.contains("Fotografía de referencia histórica"));
            assertTrue(texto.contains("Archivo no decodificable"));
            assertTrue(texto.contains("Sin archivo"));
        }
        verify(db).guardar(eq("informe"), eq(id), eq(id), any(InformeFaena.Informe.class), org.mockito.AdditionalMatchers.aryEq(pdf));
        when(db.existe("informe", id)).thenReturn(true);
        when(db.fila("informe", id)).thenReturn(new Registro("informe:"+id, "informe", id.toString(), "{}", pdf));
        assertArrayEquals(pdf, informe.obtener(faena, "supervisor"));
    }
}
