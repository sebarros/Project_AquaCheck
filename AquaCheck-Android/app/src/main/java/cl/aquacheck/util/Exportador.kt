package cl.aquacheck.util

// ARCHIVO: Genera el informe de un pre-chequeo en PDF o CSV y lo guarda en Descargas/AquaCheck.

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.R
import cl.aquacheck.model.PasoAst
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

enum class FormatoExport(val extension: String, val mime: String) {
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv")
}

data class ArchivoExportado(val uri: Uri, val nombre: String, val mime: String)

object Exportador {

    private const val CARPETA = "AquaCheck"

    /** Genera el archivo y lo guarda en Descargas/AquaCheck. Debe llamarse fuera del hilo principal. */
    fun exportar(
        context: Context, registro: PreChequeo, items: List<ItemChequeo>, participantes: List<Participante>,
        pasos: List<PasoAst>, formato: FormatoExport, sufijo: String = ""
    ): ArchivoExportado {
        val nombre = "AquaCheck_${slug(registro.centro)}_${registro.fecha}_${registro.hora.replace(":", "")}$sufijo.${formato.extension}"
        val bytes = when (formato) {
            FormatoExport.PDF -> generarPdf(context, registro, items, participantes, pasos)
            FormatoExport.CSV -> generarCsv(registro, items, participantes, pasos)
        }
        return ArchivoExportado(guardarEnDescargas(context, nombre, formato.mime, bytes), nombre, formato.mime)
    }

    fun abrir(context: Context, archivo: ArchivoExportado) {
        val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(archivo.uri, archivo.mime)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una app para abrir este archivo", Toast.LENGTH_LONG).show()
        }
    }

    /** Abre el selector de apps de correo con el informe adjunto. */
    fun enviarPorCorreo(context: Context, archivo: ArchivoExportado, asunto: String, cuerpo: String) {
        val intent = Intent(Intent.ACTION_SEND)
        .setType(archivo.mime)
        .putExtra(Intent.EXTRA_EMAIL, Respaldo.DESTINATARIOS)
        .putExtra(Intent.EXTRA_SUBJECT, asunto)
        .putExtra(Intent.EXTRA_TEXT, cuerpo)
        .putExtra(Intent.EXTRA_STREAM, archivo.uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(Intent.createChooser(intent, "Enviar respaldo por correo"))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una app de correo instalada", Toast.LENGTH_LONG).show()
        }
    }

    private fun slug(texto: String): String =
    texto.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifEmpty { "registro" }

    private fun guardarEnDescargas(context: Context, nombre: String, mime: String, bytes: ByteArray): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val valores = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, nombre)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$CARPETA")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
            ?: error("No se pudo crear el archivo")
            try {
                val flujo = resolver.openOutputStream(uri) ?: error("No se pudo abrir el archivo")
                flujo.use { it.write(bytes) }
                valores.clear()
                valores.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, valores, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)   // no dejar un archivo "pendiente" a medias en Descargas
                throw e
            }
            return uri
        }
        // Android 8 y 9: carpeta propia de la app (no requiere permisos de almacenamiento).
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val dir = File(base, CARPETA).apply { mkdirs() }
        val archivo = File(dir, nombre)
        archivo.writeBytes(bytes)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
    }

    private fun sn(v: Boolean) = if (v) "Sí" else "No"

    // ---------------------------------------------------------------- CSV

    private fun celda(valor: String): String {
        val limpio = valor.replace("\r", " ").replace("\n", " ")
        // Evita que Excel interprete texto escrito por el usuario como fórmula.
        val seguro = if (limpio.isNotEmpty() && limpio[0] in "=+-@") "'$limpio" else limpio
        return "\"" + seguro.replace("\"", "\"\"") + "\""
    }

    private fun generarCsv(r: PreChequeo, items: List<ItemChequeo>, participantes: List<Participante>,
        pasos: List<PasoAst>): ByteArray {
        val sb = StringBuilder("\uFEFF") // BOM para que Excel respete las tildes
        fun fila(vararg columnas: String) {
            sb.append(columnas.joinToString(";") { celda(it) }).append("\r\n")
        }
        fila(
            "Folio", "Centro", "Empresa de buceo", "Supervisor de buceo", "Profundidad prevista (m)",
            "Fecha", "Hora",
            "Buzos", "Responsable", "Resultado de la faena", "Sección", "Punto revisado", "Resultado",
            "Observación", "Foto adjunta"
        )
        val base = arrayOf(
            "AC-%05d".format(r.id), r.centro, r.empresaBuceo, r.supervisorBuceo, r.profundidad.toString(),
            r.fecha, r.hora, r.buzo, r.supervisor, r.resultado?.etiqueta ?: "En proceso"
        )
        fun dato(seccion: String, punto: String, valor: String, obs: String = "", foto: String = "") =
        fila(*base, seccion, punto, valor, obs, foto)

        if (r.cierreFecha != null) dato("Registro", "Pre-chequeo registrado el", "${r.cierreFecha} ${r.cierreHora.orEmpty()}")

        // Análisis seguro del trabajo
        if (r.astCompletado) {
            dato("AST", "Tipo de faena", r.tipoFaena)
            pasos.forEach {
                dato("AST", "Paso ${it.orden + 1}: ${it.descripcion}", "Medida de control", it.medidaControl)
            }
        }

        // Buzos: ficha de la faena, salud y post-chequeo
        participantes.forEach {
            p ->
            val sec = "${p.funcion.etiqueta}: ${p.nombre}"
            dato(sec, "Categoría", p.categoria.etiqueta)
            if (p.saludRegistrada) {
                dato(sec, "Temperatura", "${p.temperatura} °C")
                dato(sec, "Presión arterial", "${p.sistolica}/${p.diastolica} mmHg")
                dato(sec, "Saturación de oxígeno", "${p.saturacion} %")
                dato(sec, "Pulso", "${p.pulso} lat/min")
                p.glicemia?.let { dato(sec, "Glicemia", "$it mg/dL") }
                dato(sec, "Síntomas", sn(p.sintomas))
                dato(sec, "Mal descanso", sn(p.malDescanso))
                dato(sec, "Alcohol o medicamentos", sn(p.medicamentos))
                dato(sec, "Hálito alcohólico o sustancias", sn(p.halito))
                dato(sec, "Nivel de salud", Reglas.nivelDe(p)?.etiqueta ?: "", Reglas.motivosDe(p).joinToString("; ") { it.texto })
            }
            if (p.postRegistrado) {
                dato(sec, "Condición final", p.postCondicion)
                p.postProfundidad?.let { dato(sec, "Profundidad máxima", "$it m") }
                p.postTiempo?.let { dato(sec, "Tiempo de fondo", "$it min") }
                p.postVelDescenso?.let { dato(sec, "Velocidad de descenso", "$it m/min") }
                p.postVelAscenso?.let { dato(sec, "Velocidad de ascenso", "$it m/min") }
                val alarmas = Reglas.alarmasInmersion(p, r.profundidad)
                if (alarmas.isNotEmpty()) dato(sec, "Alarmas de inmersión", "Sí", alarmas.joinToString("; "))
            }
        }

        // Checklist
        val nombres = participantes.associate { it.id to it.nombre }
        items.forEach {
            i ->
            val seccion = i.participanteId?.let { id -> "${i.categoria} · ${nombres[id].orEmpty()}" } ?: i.categoria
            dato(seccion, i.nombre + if (i.critico) " [CRÍTICO]" else "", i.estado.etiqueta, i.observacion.trim(),
                sn(i.fotoUri.isNotBlank()))
        }

        // Evidencias generales y cierre
        dato("Evidencia general", "Equipo de buceo", "", "", sn(r.fotoEquipo.isNotBlank()))
        dato("Evidencia general", "Buzos equipados", "", "", sn(r.fotoBuzos.isNotBlank()))
        dato("Evidencia general", "Check pre-buceo firmado", "", "", sn(r.fotoCheck.isNotBlank()))
        if (r.postCompletado) {
            dato("Post-chequeo", "Observaciones de cierre", "", r.postObservacion)
            if (r.postFecha != null) dato("Post-chequeo", "Registrado el", "${r.postFecha} ${r.postHora.orEmpty()}")
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    // ---------------------------------------------------------------- PDF

    private const val AZUL = 0xFF0A3D7C.toInt()
    private const val OCEANO = 0xFF0B8FCB.toInt()
    private const val VERDE = 0xFF15803D.toInt()
    private const val AMBAR = 0xFFB45309.toInt()
    private const val ROJO = 0xFFC81E1E.toInt()
    private const val GRIS = 0xFF5B6B7F.toInt()

    private fun generarPdf(
        context: Context, r: PreChequeo, items: List<ItemChequeo>, participantes: List<Participante>,
        pasos: List<PasoAst>
    ): ByteArray {
        val folio = "AC-%05d".format(r.id)
        val pdf = PdfBuilder("AquaCheck · $folio · ${r.centro} · ${r.fecha} ${r.hora}")
        pdf.nueva()
        pdf.encabezado(BitmapFactory.decodeResource(context.resources, R.drawable.logo_aquacheck_mark))
        pdf.titulo("Informe de pre-chequeo de seguridad")
        val (fechaInforme, horaInforme) = Reglas.marcaTiempo()
        pdf.texto("Checklist TPR-24 · Folio $folio · Emitido el $fechaInforme a las $horaInforme", pdf.pSub)
        pdf.espacio(6f)

        val colorResultado = when (r.resultado) {
            Resultado.CUMPLE -> VERDE
            Resultado.OBSERVADO -> AMBAR
            Resultado.REQUIERE_REVISION -> ROJO
            null -> GRIS
        }
        pdf.recuadro("Resultado: ${r.resultado?.etiqueta ?: "En proceso"}", colorResultado)
        r.resultado?.let { pdf.texto(it.indicacion, pdf.pNegrita) }

        pdf.seccion("Datos de la faena")
        pdf.texto("Centro: ${r.centro}")
        pdf.texto("Empresa de buceo: ${r.empresaBuceo} · Supervisor de buceo: ${r.supervisorBuceo}")
        pdf.texto("Profundidad prevista: ${r.profundidad} m")
        pdf.texto("Inicio del registro: ${r.fecha} · ${r.hora}")
        if (r.cierreFecha != null) pdf.texto("Pre-chequeo registrado: ${r.cierreFecha} · ${r.cierreHora.orEmpty()}")
        pdf.texto("Responsable del registro: ${r.supervisor}")

        if (r.astCompletado) {
            pdf.seccion("Análisis seguro del trabajo (AST)")
            pdf.texto("Tipo de faena: ${r.tipoFaena}", pdf.pNegrita)
            pasos.forEach {
                pdf.texto("${it.orden + 1}. ${it.descripcion}", sangria = 6f)
                pdf.texto("Medida de control: ${it.medidaControl}", pdf.pSub, sangria = 18f)
            }
            pdf.texto("Se confirma que el equipo entiende la tarea y que se cuenta con los permisos necesarios.",
                pdf.pSub)
        }

        pdf.seccion("Buzos y salud")
        participantes.forEach {
            p ->
            pdf.subtitulo("${p.funcion.etiqueta}: ${p.nombre} (${p.categoria.etiqueta})")
            if (!p.saludRegistrada) {
                pdf.texto("Salud aún no registrada.")
            } else {
                pdf.texto("Temperatura: ${p.temperatura} °C · Presión: ${p.sistolica}/${p.diastolica} mmHg · Saturación: ${p.saturacion} % · Pulso: ${p.pulso} lat/min" +
                    (p.glicemia?.let { " · Glicemia: $it mg/dL" } ?: ""))
                pdf.texto("Síntomas: ${sn(p.sintomas)} · Mal descanso: ${sn(p.malDescanso)} · Alcohol o medicamentos: ${sn(p.medicamentos)} · Hálito alcohólico o sustancias: ${sn(p.halito)}")
                Reglas.nivelDe(p)?.let {
                    pdf.texto("Nivel de salud: ${it.etiqueta}", pdf.pNegrita)
                }
                Reglas.motivosDe(p).forEach { pdf.texto("• ${it.texto}", sangria = 12f) }
            }
        }

        pdf.seccion("Checklist TPR-24")
        val nombres = participantes.associate { it.id to it.nombre }
        var grupo = ""
        items.forEachIndexed {
            idx, item ->
            val titulo = item.participanteId?.let { id -> "${item.categoria} · ${nombres[id].orEmpty()}" } ?: item.categoria
            if (titulo != grupo) {
                grupo = titulo
                pdf.subtitulo(titulo)
            }
            val color = when (item.estado) {
                EstadoItem.CUMPLE -> VERDE
                EstadoItem.OBSERVADO -> AMBAR
                EstadoItem.NO_CUMPLE -> ROJO
                else -> GRIS
            }
            val critico = if (item.critico) "  [PUNTO CRÍTICO]" else ""
            pdf.lineaEstado("${idx + 1}. ${item.nombre}$critico", item.estado.etiqueta, color)
            if (item.observacion.isNotBlank() && item.estado != EstadoItem.CUMPLE) {
                pdf.texto("Observación: ${item.observacion.trim()}", sangria = 12f)
            }
            if (item.fotoUri.isNotBlank()) pdf.foto(item.fotoUri)
            pdf.espacio(4f)
        }

        pdf.seccion("Evidencia fotográfica general")
        listOf("Equipo de buceo" to r.fotoEquipo, "Buzos equipados" to r.fotoBuzos, "Check pre-buceo firmado" to r.fotoCheck).forEach {
            (titulo, foto) ->
            pdf.texto(titulo, pdf.pNegrita)
            if (foto.isBlank()) pdf.texto("Sin fotografía.", pdf.pSub) else pdf.foto(foto)
        }

        if (r.postCompletado) {
            pdf.seccion("Post-chequeo")
            participantes.forEach {
                p ->
                pdf.subtitulo("${p.funcion.etiqueta}: ${p.nombre}")
                pdf.texto("Condición final: ${p.postCondicion}" + (p.postSaturacion?.let { " · Saturación final: $it %" } ?: ""),
                    pdf.pNegrita)
                if (p.postProfundidad != null) {
                    pdf.texto("Profundidad máxima: ${p.postProfundidad} m · Tiempo de fondo: ${p.postTiempo} min · " +
                        "Descenso: ${p.postVelDescenso} m/min · Ascenso: ${p.postVelAscenso} m/min")
                }
                Reglas.alarmasInmersion(p, r.profundidad).forEach { pdf.texto("ALARMA: $it", pdf.pNegrita,
                        sangria = 12f) }
            }
            if (r.postObservacion.isNotBlank()) pdf.texto("Observaciones de cierre: ${r.postObservacion}")
            if (r.postFecha != null) pdf.texto("Registrado: ${r.postFecha} · ${r.postHora.orEmpty()}",
                pdf.pSub)
        }
        pdf.espacio(10f)
        pdf.texto(
            "Documento generado por AquaCheck. Constituye un registro de verificación previa a la inmersión y no reemplaza " +
            "el criterio del supervisor ni los procedimientos de la empresa.",
            pdf.pSub
        )
        return pdf.terminar()
    }

    private class PdfBuilder(private val pie: String) {
        private val documento = PdfDocument()
        private val ancho = 595
        private val alto = 842
        private val margen = 40f
        private var pagina: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = 0f
        private var numero = 0

        private fun paint(tamano: Float, negrita: Boolean = false, colorTexto: Int = 0xFF0E1F36.toInt()) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tamano
            color = colorTexto
            typeface = if (negrita) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        val pNormal = paint(10.5f)
        val pNegrita = paint(10.5f, negrita = true)
        val pSub = paint(10f, colorTexto = GRIS)
        private val pTitulo = paint(19f, negrita = true, colorTexto = AZUL)
        private val pMarca = paint(22f, negrita = true, colorTexto = AZUL)
        private val pSeccion = paint(13f, negrita = true, colorTexto = AZUL)
        private val pSubtitulo = paint(11f, negrita = true, colorTexto = OCEANO)
        private val pPie = paint(8.5f, colorTexto = 0xFF9AA7B6.toInt())
        private val pLinea = Paint().apply {
            color = 0xFFE3EAF2.toInt();
            strokeWidth = 1f
        }

        fun nueva() {
            cerrarPagina()
            numero++
            val p = documento.startPage(PdfDocument.PageInfo.Builder(ancho, alto, numero).create())
            pagina = p
            canvas = p.canvas
            y = margen
        }

        private fun cerrarPagina() {
            val p = pagina ?: return
            canvas?.drawLine(margen, alto - 34f, ancho - margen, alto - 34f, pLinea)
            canvas?.drawText("$pie · Página $numero", margen, alto - 20f, pPie)
            documento.finishPage(p)
            pagina = null
            canvas = null
        }

        fun terminar(): ByteArray {
            cerrarPagina()
            val salida = ByteArrayOutputStream()
            documento.writeTo(salida)
            documento.close()
            return salida.toByteArray()
        }

        private fun asegurar(altoNecesario: Float) {
            if (y + altoNecesario > alto - margen - 20f) nueva()
        }

        fun espacio(h: Float) { y += h }

        /** Emblema de AquaCheck con el nombre al lado y una línea de color debajo. */
        fun encabezado(emblema: android.graphics.Bitmap?) {
            val c = canvas!!
            val h = 46f
            var x = margen
            if (emblema != null) {
                val w = h * emblema.width / emblema.height
                c.drawBitmap(emblema, null, RectF(x, y, x + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
                x += w + 10f
                emblema.recycle()
            }
            c.drawText("AquaCheck", x, y + h * 0.66f, pMarca)
            y += h + 8f
            val linea = Paint().apply {
                color = OCEANO;
                strokeWidth = 2f
            }
            c.drawLine(margen, y, ancho - margen, y, linea)
            y += 16f
        }

        fun titulo(texto: String) {
            asegurar(30f)
            canvas!!.drawText(texto, margen, y + 16f, pTitulo)
            y += 26f
        }

        /** Franja de color con el resultado general. */
        fun recuadro(texto: String, color: Int) {
            asegurar(34f)
            val c = canvas!!
            val fondo = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = (color and 0x00FFFFFF) or 0x1A000000 }
            val borde = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            c.drawRoundRect(RectF(margen, y, ancho - margen, y + 30f), 6f, 6f, fondo)
            c.drawRect(margen, y, margen + 5f, y + 30f, borde)
            c.drawText(texto, margen + 16f, y + 20f, paint(12.5f, negrita = true, colorTexto = color))
            y += 38f
        }

        fun seccion(texto: String) {
            asegurar(40f)
            y += 10f
            canvas!!.drawText(texto, margen, y + 12f, pSeccion)
            y += 18f
            canvas!!.drawLine(margen, y, ancho - margen, y, pLinea)
            y += 8f
        }

        fun subtitulo(texto: String) {
            asegurar(26f)
            y += 4f
            canvas!!.drawText(texto, margen, y + 11f, pSubtitulo)
            y += 18f
        }

        fun texto(texto: String, paint: TextPaint = pNormal, sangria: Float = 0f) {
            val anchoUtil = (ancho - 2 * margen - sangria).toInt()
            val layout = StaticLayout.Builder.obtain(texto, 0, texto.length, paint, anchoUtil).build()
            asegurar(layout.height.toFloat())
            val c = canvas!!
            c.save()
            c.translate(margen + sangria, y)
            layout.draw(c)
            c.restore()
            y += layout.height + 4f
        }

        /** Nombre del punto y su estado; si no caben en una línea, el estado pasa a la siguiente. */
        fun lineaEstado(nombre: String, estado: String, color: Int) {
            val etiqueta = "· $estado"
            val paintEstado = paint(10.5f, negrita = true, colorTexto = color)
            val anchoNombre = pNegrita.measureText(nombre)
            val cabeEnUnaLinea = anchoNombre + 8f + paintEstado.measureText(etiqueta) <= ancho - 2 * margen
            if (cabeEnUnaLinea) {
                asegurar(20f)
                val c = canvas!!
                c.drawText(nombre, margen, y + 12f, pNegrita)
                c.drawText(etiqueta, margen + anchoNombre + 8f, y + 12f, paintEstado)
                y += 18f
            } else {
                texto(nombre, pNegrita)
                asegurar(18f)
                canvas!!.drawText(etiqueta, margen, y + 11f, paintEstado)
                y += 16f
            }
        }

        fun foto(fotoUri: String) {
            val caja = 190f
            val altoCaja = 130f
            val bmp = Almacenamiento.cargar(fotoUri, 800) ?: return
            asegurar(altoCaja + 6f)
            val escala = min(caja / bmp.width, altoCaja / bmp.height)
            val w = bmp.width * escala
            val h = bmp.height * escala
            canvas!!.drawBitmap(bmp, null, RectF(margen + 12f, y, margen + 12f + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
            bmp.recycle()
            y += altoCaja + 6f
        }
    }
}
