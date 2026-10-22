package cl.aquacheck.util

// ARCHIVO: Guarda, reduce y carga las fotos de evidencia en el almacenamiento privado de la app.

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

    /** Copia (reducida) una imagen elegida de la galería a nuestro almacenamiento; el permiso de la galería es temporal. */
    fun copiarDesdeGaleria(context: Context, origen: Uri): String? {
        val destino = nuevoArchivo(context)
        val ok = procesar({ context.contentResolver.openInputStream(origen) }, destino)
        if (!ok) destino.delete()
        return if (ok) comoTexto(destino) else null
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
