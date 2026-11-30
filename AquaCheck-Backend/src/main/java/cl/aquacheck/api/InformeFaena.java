package cl.aquacheck.api;
import java.util.*;
import java.io.*;
import java.time.Instant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import static cl.aquacheck.api.Model.*;
import org.springframework.stereotype.Service;
@Service
class InformeFaena {
    record Informe(UUID id, Instant fecha, String responsable) {}
    private final DatosService db;
    private final ObjectMapper mapper;
    InformeFaena(DatosService db, ObjectMapper mapper) {
        this.db = db;
        this.mapper = mapper;
    }
    byte[] generar(Faena f) {
        try (var doc = new PDDocument(); var out = new ByteArrayOutputStream(); var w = new Paginas(doc)) {
            try (var logo = InformeFaena.class.getResourceAsStream("/static/admin/logo.png")) {
                if (logo != null)w.logo(logo.readAllBytes());
            }
            w.titulo("AQUACHECK | Informe de faena");
            w.linea("Registro de apoyo - no sustituye la autorizacion maritima ni profesional");
            w.linea("ID: " + f.id());
            w.linea("Fecha del registro: " + f.creada());
            w.seccion("Datos, planificación, AST, participantes y evaluación");
            w.nodo("", mapper.valueToTree(f));
            var revisiones = db.asociados("revision", f.id(), FaenaController.EventoRevision.class);
            w.seccion("Decisiones y revisión del jefe de centro");
            w.nodo("", mapper.valueToTree(revisiones));
            w.seccion("Intentos y alertas");
            w.nodo("", mapper.valueToTree(db.asociados("intento", f.id(), Intento.class)));
            w.nodo("", mapper.valueToTree(db.asociados("alerta", f.id(), Alerta.class)));
            w.seccion("Evidencias fotográficas y trazabilidad");
            for (var foto:db.asociados("evidencia", f.id(), Evidencia.class)) {
                w.seccion(Objects.toString(foto.nombreItem(), Objects.toString(foto.equipo(), "Evidencia")));
                w.nodo("", mapper.valueToTree(foto));
                w.foto(db.fila("evidencia", foto.id()).foto);
                if (foto.referenciaId() != null && db.existe("evidencia", foto.referenciaId())) {
                    w.linea("Evidencia de referencia histórica: " + foto.referenciaId());
                    w.foto(db.fila("evidencia", foto.referenciaId()).foto);
                }
            }
            w.terminar();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar informe PDF", e);
        }
    }
    byte[] obtener(Faena f, String responsable) {
        if (db.existe("informe", f.id()))return db.fila("informe", f.id()).foto;
        byte[] pdf = generar(f);
        if (f.bitacoras() != null && !f.bitacoras().isEmpty())db.guardar("informe", f.id(), f.id(), new Informe(f.id(),
                Instant.now(), responsable), pdf);
        return pdf;
    }
    private static class Paginas implements AutoCloseable {
        final PDDocument doc;
        final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA), negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDPageContentStream cs;
        float y;
        Paginas(PDDocument doc)throws IOException {
            this.doc = doc;
            nueva();
        }
        void nueva()throws IOException {
            terminar();
            var page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = 790;
            cs.setNonStrokingColor(18 / 255f, 59 / 255f, 93 / 255f);
            cs.addRect(0, 807, 595, 35);
            cs.fill();
            cs.setNonStrokingColor(0f, 0f, 0f);
        }
        String seguro(String s) {
            var r = new StringBuilder();
            for (char c:Objects.toString(s, "").toCharArray()) {
                if (c == '\n' || c == '\r' || c == '\t') {
                    r.append(' ');
                    continue;
                }
                try {
                    normal.encode(String.valueOf(c));
                    r.append(c);
                } catch (Exception e) { r.append('?');
                }
            }
            return r.toString();
        }
        void texto(String t, PDFont font, float size)throws IOException {
            if (y<54)nueva();
            cs.beginText();
            cs.setFont(font, size);
            cs.newLineAtOffset(42, y);
            cs.showText(seguro(t));
            cs.endText();
            y -= size + 5;
        }
        void titulo(String t)throws IOException { texto(t, negrita, 19);
        }
        void seccion(String t)throws IOException {
            y -= 8;
            texto(t, negrita, 12);
        }
        void linea(String t)throws IOException {
            String linea = "";
            for (String palabra:seguro(t).split(" ")) {
                if (palabra.length()>65) {
                    if (!linea.isEmpty()) {
                        texto(linea, normal, 10);
                        linea = "";
                    }
                    for (int i = 0; i<palabra.length(); i += 65)texto(palabra.substring(i, Math.min(i + 65,
                            palabra.length())), normal, 10);
                    continue;
                }
                String candidata = linea.isEmpty()?palabra:linea + " " + palabra;
                if (normal.getStringWidth(candidata) *.01f>510) {
                    texto(linea, normal, 10);
                    linea = palabra;
                } else linea = candidata;
            }
            if (!linea.isEmpty())texto(linea, normal, 10);
        }
        void nodo(String clave, JsonNode n)throws IOException {
            if (n == null || n.isNull()) {
                if (!clave.isEmpty())linea(clave + ": Sin dato");
                return;
            }
            if (n.isObject()) {
                if (!clave.isEmpty())seccion(clave);
                var it = n.fields();
                while (it.hasNext()) {
                    var e = it.next();
                    nodo(e.getKey(), e.getValue());
                }
            } else if (n.isArray()) {
                if (!clave.isEmpty())seccion(clave);
                int i = 0;
                for (var x:n) {
                    if (x.isContainerNode())linea("Registro " + (++i));
                    nodo("", x);
                }
                if (n.isEmpty())linea("Sin registros");
            } else linea((clave.isEmpty()?"":clave + ": ") + (Set.of("EQUIPO_CONFIRMADO_V3", "EQUIPO_CONFIRMADO_V4").contains(n.asText())?"Comprensión confirmada por el equipo":n.asText()));
        }
        void logo(byte[] bytes)throws IOException {
            try {
                var img = PDImageXObject.createFromByteArray(doc, bytes, "logo");
                float h = 40f;
                cs.drawImage(img, 42, y - h, h * img.getWidth() / img.getHeight(), h);
                y -= h + 12;
            } catch (IOException | IllegalArgumentException e) { linea("AquaCheck");
            }
        }
        void foto(byte[] bytes)throws IOException {
            if (bytes == null) {
                linea("Sin archivo");
                return;
            }
            PDImageXObject img;
            try {
                img = PDImageXObject.createFromByteArray(doc, bytes, "evidencia");
            } catch (Exception e) {
                linea("Archivo no decodificable; consultar evidencia original");
                return;
            }
            float escala = Math.min(470f / img.getWidth(), 300f / img.getHeight()), alto = img.getHeight() * escala;
            if (y - alto<54)nueva();
            cs.drawImage(img, 42, y - alto, img.getWidth() * escala, alto);
            y -= alto + 15;
        }
        void terminar()throws IOException {
            if (cs != null) { cs.close();
                cs = null;
            }
        }
        public void close()throws IOException { terminar();
        }
    }
}
