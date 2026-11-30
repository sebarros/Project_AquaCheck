package cl.aquacheck.util

// ARCHIVO: Guarda, reduce y carga las fotos de evidencia en el almacenamiento privado de la app.

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

/** Manejo de las fotos de evidencia: se guardan en filesDir/evidencias (privado de la app). */
object Almacenamiento {

    private const val MAX_LADO = 1280

    fun nuevoArchivo(context: Context): File {
        val carpeta = File(context.filesDir, "evidencias").apply { mkdirs() }
        return File(carpeta, "foto_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg")
    }

    fun comoTexto(archivo: File): String = Uri.fromFile(archivo).toString()

    /** Uri que la app de cámara usa para escribir la foto en nuestro almacenamiento. */
    fun uriParaCamara(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    fun rutaDe(fotoUri: String): String? = runCatching { Uri.parse(fotoUri).path }.getOrNull()

    fun borrar(fotoUri: String) {
        if (fotoUri.isBlank()) return
        runCatching { rutaDe(fotoUri)?.let { File(it).delete() } }
    }

    /** Reduce y corrige la rotación de una foto recién tomada con la cámara (mismo archivo). */
    fun procesarArchivo(archivo: File): Boolean = procesar({ FileInputStream(archivo) }, archivo)

    /**
     * Estampa la fecha y la hora en la esquina de la foto. Como solo se pueden adjuntar fotos tomadas en el
     * momento con la cámara, el sello deja constancia de cuándo se tomó la evidencia.
     */
    private fun conSello(origen: Bitmap): Bitmap {
        val (fecha, hora) = Reglas.marcaTiempo()
        val texto = "$fecha  $hora"
        val bitmap = origen.copy(Bitmap.Config.ARGB_8888, true) ?: return origen
        val canvas = Canvas(bitmap)
        val lado = max(bitmap.width, bitmap.height).toFloat()
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = lado * 0.028f
            typeface = Typeface.DEFAULT_BOLD
        }
        val margen = lado * 0.015f
        val ancho = pincel.measureText(texto)
        val alto = pincel.textSize
        val fondo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 0, 0, 0) }
        val izq = margen
        val abajo = bitmap.height - margen
        canvas.drawRoundRect(
            RectF(izq, abajo - alto - margen, izq + ancho + margen * 2, abajo),
            margen, margen, fondo
        )
        canvas.drawText(texto, izq + margen, abajo - margen * 0.9f - alto * 0.12f, pincel)
        if (bitmap !== origen) origen.recycle()
        return bitmap
    }

    /** Carga una imagen ya reducida para dibujarla en el PDF. */
    fun cargar(fotoUri: String, maxLado: Int): Bitmap? = runCatching {
        val ruta = rutaDe(fotoUri) ?: return@runCatching null
        if (!File(ruta).exists()) return@runCatching null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(ruta, limites)
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return@runCatching null
        var muestra = 1
        val mayor = max(limites.outWidth, limites.outHeight)
        while (mayor / (muestra * 2) >= maxLado) muestra *= 2
        BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = muestra })
    }.getOrNull()

    private fun procesar(abrir: () -> InputStream?, destino: File): Boolean {
        try {
            val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val flujoLimites = abrir() ?: return false
            flujoLimites.use { BitmapFactory.decodeStream(it, null, limites) }
            if (limites.outWidth <= 0 || limites.outHeight <= 0) return false

            val orientacion = runCatching {
                abrir()?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            var muestra = 1
            val mayor = max(limites.outWidth, limites.outHeight)
            while (mayor / (muestra * 2) >= MAX_LADO) muestra *= 2
            val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
            val flujo = abrir() ?: return false
            var bitmap = flujo.use { BitmapFactory.decodeStream(it, null, opciones) } ?: return false

            val matriz = Matrix()
            when (orientacion) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
            }
            if (!matriz.isIdentity) {
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
            }
            val lado = max(bitmap.width, bitmap.height)
            if (lado > MAX_LADO) {
                val escala = MAX_LADO / lado.toFloat()
                bitmap = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * escala).toInt().coerceAtLeast(1),
                    (bitmap.height * escala).toInt().coerceAtLeast(1),
                    true
                )
            }
            bitmap = conSello(bitmap)
            // Se escribe al final: con la cámara, origen y destino son el mismo archivo.
            FileOutputStream(destino).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            return true
        } catch (e: Exception) {
            return false
        } catch (e: OutOfMemoryError) {
            return false
        }
    }
}
