package cl.aquacheck.util

// ARCHIVO: Genera el informe de un pre-chequeo en PDF o CSV y lo guarda en Descargas/AquaCheck.

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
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
import cl.aquacheck.model.PreChequeo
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
    fun exportar(context: Context, registro: PreChequeo, items: List<ItemChequeo>, formato: FormatoExport): ArchivoExportado {
        val nombre = "AquaCheck_${slug(registro.centro)}_${registro.fecha}_${registro.hora.replace(":", "")}.${formato.extension}"
        val bytes = when (formato) {
            FormatoExport.PDF -> generarPdf(registro, items)
            FormatoExport.CSV -> generarCsv(registro, items)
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
            val flujo = resolver.openOutputStream(uri) ?: error("No se pudo abrir el archivo")
            flujo.use { it.write(bytes) }
            valores.clear()
            valores.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, valores, null, null)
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

    private fun generarCsv(r: PreChequeo, items: List<ItemChequeo>): ByteArray {
        val sb = StringBuilder("\uFEFF") // BOM para que Excel respete las tildes
        fun fila(vararg columnas: String) {
            sb.append(columnas.joinToString(";") { celda(it) }).append("\r\n")
        }
        fila(
            "Centro", "Fecha", "Hora", "Buzo", "Supervisor", "Resultado del registro",
            "Sección", "Punto revisado", "Resultado", "Observación", "Foto adjunta"
        )
        val base = arrayOf(r.centro, r.fecha, r.hora, r.buzo, r.supervisor, r.resultado?.etiqueta ?: "En proceso")

        if (r.saludRegistrada) {
            val nivel = Reglas.nivelDe(r)?.etiqueta ?: ""
            fila(*base, "Salud del buzo", "Presión arterial", "${r.sistolica}/${r.diastolica} mmHg", "", "")
            fila(*base, "Salud del buzo", "Saturación de oxígeno", "${r.saturacion} %", "", "")
            fila(*base, "Salud del buzo", "Pulso", "${r.pulso} lat/min", "", "")
            fila(*base, "Salud del buzo", "Síntomas", sn(r.sintomas), "", "")
            fila(*base, "Salud del buzo", "Mal descanso", sn(r.malDescanso), "", "")
            fila(*base, "Salud del buzo", "Alcohol o medicamentos", sn(r.medicamentos), "", "")
            fila(*base, "Salud del buzo", "Nivel", nivel, "", "")
        }
        items.forEach { i ->
            fila(*base, i.categoria, i.nombre, i.estado.etiqueta, i.observacion.trim(), sn(i.fotoUri.isNotBlank()))
        }
        if (r.postCompletado) {
            fila(*base, "Post-chequeo", "Condición final", r.postCondicion, r.postObservacion, "")
            r.postSaturacion?.let { fila(*base, "Post-chequeo", "Saturación final", "$it %", "", "") }
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    // ---------------------------------------------------------------- PDF

    private fun generarPdf(r: PreChequeo, items: List<ItemChequeo>): ByteArray {
        val pdf = PdfBuilder("AquaCheck · ${r.centro} · ${r.fecha} ${r.hora}")
        pdf.nueva()
        pdf.titulo("AquaCheck · Registro de pre-chequeo")
        pdf.texto("Checklist TPR-24 · Resultado: ${r.resultado?.etiqueta ?: "En proceso"}", pdf.pSub)
        pdf.espacio(8f)
        pdf.seccion("Datos de la faena")
        pdf.texto("Centro: ${r.centro}")
        pdf.texto("Fecha y hora: ${r.fecha} · ${r.hora}")
        pdf.texto("Buzo: ${r.buzo}")
        pdf.texto("Supervisor: ${r.supervisor}")

        pdf.seccion("Salud del buzo")
        if (!r.saludRegistrada) {
            pdf.texto("Aún no registrada.")
        } else {
            pdf.texto("Presión arterial: ${r.sistolica}/${r.diastolica} mmHg · Saturación: ${r.saturacion} % · Pulso: ${r.pulso} lat/min")
            pdf.texto("Síntomas: ${sn(r.sintomas)} · Mal descanso: ${sn(r.malDescanso)} · Alcohol o medicamentos: ${sn(r.medicamentos)}")
            Reglas.nivelDe(r)?.let { pdf.texto("Nivel: ${it.etiqueta}", pdf.pNegrita) }
        }

        pdf.seccion("Checklist TPR-24")
        var categoria = ""
        items.forEachIndexed { idx, item ->
            if (item.categoria != categoria) {
                categoria = item.categoria
                pdf.subtitulo(categoria)
            }
            val color = when (item.estado) {
                EstadoItem.CUMPLE -> 0xFF15803D.toInt()
                EstadoItem.OBSERVADO -> 0xFFB45309.toInt()
                EstadoItem.NO_CUMPLE -> 0xFFDC2626.toInt()
                else -> 0xFF6B7280.toInt()
            }
            val critico = if (item.critico) " (crítico)" else ""
            pdf.lineaEstado("${idx + 1}. ${item.nombre}$critico", item.estado.etiqueta, color)
            if (item.observacion.isNotBlank() && item.estado != EstadoItem.CUMPLE) {
                pdf.texto("Observación: ${item.observacion.trim()}", sangria = 12f)
            }
            if (item.fotoUri.isNotBlank()) pdf.foto(item.fotoUri)
            pdf.espacio(4f)
        }

        if (r.postCompletado) {
            pdf.seccion("Post-chequeo")
            pdf.texto("Condición final: ${r.postCondicion}", pdf.pNegrita)
            r.postSaturacion?.let { pdf.texto("Saturación final: $it %") }
            if (r.postObservacion.isNotBlank()) pdf.texto("Observaciones: ${r.postObservacion}")
        }
        pdf.espacio(8f)
        pdf.texto("AquaCheck es un MVP académico: este informe no constituye una autorización operacional ni un diagnóstico médico.", pdf.pSub)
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

        private fun paint(tamano: Float, negrita: Boolean = false, colorTexto: Int = 0xFF1F2933.toInt()) =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = tamano
                color = colorTexto
                typeface = if (negrita) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }

        val pNormal = paint(10.5f)
        val pNegrita = paint(10.5f, negrita = true)
        val pSub = paint(10.5f, colorTexto = 0xFF6B7280.toInt())
        private val pTitulo = paint(20f, negrita = true, colorTexto = 0xFF006B8F.toInt())
        private val pSeccion = paint(13f, negrita = true, colorTexto = 0xFF006B8F.toInt())
        private val pSubtitulo = paint(11f, negrita = true, colorTexto = 0xFF00A6A6.toInt())
        private val pPie = paint(8.5f, colorTexto = 0xFF9CA3AF.toInt())
        private val pLinea = Paint().apply { color = 0xFFE5E7EB.toInt(); strokeWidth = 1f }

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
            canvas?.drawText("$pie · Página $numero", margen, alto - 22f, pPie)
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

        fun titulo(texto: String) {
            asegurar(30f)
            canvas!!.drawText(texto, margen, y + 18f, pTitulo)
            y += 28f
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

        fun lineaEstado(nombre: String, estado: String, color: Int) {
            asegurar(20f)
            val c = canvas!!
            c.drawText(nombre, margen, y + 12f, pNegrita)
            val x = margen + pNegrita.measureText(nombre) + 8f
            c.drawText("· $estado", x, y + 12f, paint(10.5f, negrita = true, colorTexto = color))
            y += 18f
        }

        fun foto(fotoUri: String) {
            val caja = 150f
            val altoCaja = 110f
            val bmp = Almacenamiento.cargar(fotoUri, 700) ?: return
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
