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
            try (var logo = InformeFaena.class.getResourceAsStream("/static/admin/aquachile-mark.png")) {
                if (logo != null)w.logo(logo.readAllBytes());
            }
            w.titulo("AQUACHILE | Informe de faena");
            w.linea("Registro de apoyo - no sustituye la autorizacion maritima ni profesional");
            w.linea("ID: " + f.id());
            w.linea("Fecha del registro: " + f.creada());
            var d = f.datos();
            w.seccion("1. Datos de la faena");
            w.linea("Centro: " + d.centroId() + " | Empresa: " + d.empresaBuceo());
            w.linea("Tarea: " + d.tipoFaena() + " | Supervisor: " + d.supervisorBuceo());
            w.linea("Profundidad prevista: " + d.profundidad() + " m");
            w.linea("Evaluación: " + (f.evaluacion() == null ? "Pendiente" : f.evaluacion().resultado()));
            if (f.evaluacion() != null) for (var motivo : Reglas.lista(f.evaluacion().motivos())) w.linea(motivo);
            if (d.plan() != null) {
                w.seccion("2. Plan de inmersión");
                w.linea("Asistente: " + d.plan().asistente() + " | Tabla: " + d.plan().tabla());
                w.linea("Tiempo previsto: " + d.plan().tiempoPrevisto() + " min | Referencia tabulada: " + d.plan().limiteReferencia() + " min");
                w.linea(d.plan().referencia());
            }
            w.seccion("3. AST y controles");
            w.linea("Comprensión: " + d.astEntiende() + " | Permisos: " + d.astPermisos());
            for (var paso : Reglas.lista(d.pasos())) {
                w.linea(paso.descripcion()); w.linea("Riesgo: " + paso.riesgo()); w.linea("Control: " + paso.medidaControl());
            }
            w.seccion("4. Participantes y evaluación preventiva");
            for (var persona : Reglas.lista(d.participantes())) {
                w.linea("Participante " + persona.buzoId() + " | " + persona.funcion());
                w.linea("Salud registrada: " + persona.saludRegistrada() + " | Temp.: " + persona.temperatura() + " | Presión: " + persona.sistolica() + "/" + persona.diastolica() + " | SpO2: " + persona.saturacion() + " | Pulso: " + persona.pulso());
                w.linea("Síntomas: " + persona.sintomas() + " | Descanso alterado: " + persona.malDescanso() + " | Medicamentos: " + persona.medicamentos() + " | Hálito: " + persona.halito() + " | Glicemia: " + persona.glicemia());
            }
            w.seccion("5. Checklist DPR-24");
            for (var item : Reglas.lista(d.items())) w.linea(item.nombre().replace(" (evidencia)", "") + " | " + Objects.toString(item.participanteId(), "Común") + " | " + item.estado() + " | " + Objects.toString(item.observacion(), ""));
            w.seccion("6. Decisiones y auditoría");
            for (var rev : db.asociados("revision", f.id(), FaenaController.EventoRevision.class)) w.linea(rev.fecha() + " | " + rev.responsable() + " | " + rev.accion() + " | " + rev.comentario());
            for (var intento : db.asociados("intento", f.id(), Intento.class)) w.linea(intento.fecha() + " | " + intento.evaluacion().resultado() + " | " + String.join("; ", intento.evaluacion().motivos()));
            w.seccion("7. Bitácora posterior");
            for (var b : Reglas.lista(f.bitacoras())) {
                w.linea("Participante " + b.buzoId() + " | " + (Objects.equals(b.numero(),0) ? "Superficie" : "Inmersión " + Objects.toString(b.numero(), "1")) + " | " + b.postCondicion());
                if (b.postProfundidad() != null) w.linea("Profundidad: " + b.postProfundidad() + " m | Fondo: " + b.postTiempo() + " min | Descenso: " + b.postVelDescenso() + " | Ascenso: " + b.postVelAscenso() + " m/min");
                if (b.intervaloSuperficieMin() != null) w.linea("Intervalo de superficie: " + b.intervaloSuperficieMin() + " min");
                if (b.postSaturacion() != null) w.linea("Saturación posterior: " + b.postSaturacion() + "%");
                w.linea("Origen: " + b.origen() + " | Observación: " + Objects.toString(b.observaciones(), ""));
            }
            if (db.existe("post", f.id())) w.linea("Observación del supervisor: " + Objects.toString(db.obtener("post", f.id(), RegistroPost.class).observacionSuperficie(), ""));
            w.seccion("8. Alertas y notificaciones");
            for (var a : db.asociados("alerta", f.id(), Alerta.class)) w.linea(a.fecha() + " | " + a.estado() + " | " + a.motivo());
            w.seccion("9. Evidencias fotográficas");
            for (var foto:db.asociados("evidencia", f.id(), Evidencia.class)) {
                w.seccion(Objects.toString(foto.nombreItem(), Objects.toString(foto.equipo(), "Evidencia")));
                w.linea("Participante: " + Objects.toString(foto.participanteId(), "Común") + " | " + foto.fecha() + " | " + foto.responsable());
                w.linea("Fotografía registrada");
                w.foto(db.fila("evidencia", foto.id()).foto);
                if (foto.referenciaId() != null && db.existe("evidencia", foto.referenciaId())) {
                    w.linea("Fotografía de referencia histórica: " + foto.referenciaId());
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
