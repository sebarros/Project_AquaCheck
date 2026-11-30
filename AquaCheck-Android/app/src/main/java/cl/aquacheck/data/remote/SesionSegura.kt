package cl.aquacheck.data.remote
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import cl.aquacheck.model.Usuario
import com.google.gson.Gson
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
internal class SesionSegura(context: Context) {
    private val archivo = File(context.noBackupFilesDir, "aquacheck-sesion-v2.enc")
    private val alias = "aquacheck-sesion-v2"
    private val gson = Gson()
    data class Sobre(val usuario: Usuario, val clave: String, val fecha: Long)
    private fun llave(crear:Boolean):SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        check(crear)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }
    fun guardar(s:Sobre) {
        val c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, llave(true));
        val bytes = c.doFinal(gson.toJson(s).toByteArray(Charsets.UTF_8));
        check(c.iv.size == 12)
        val tmp = File(archivo.parentFile, "${archivo.name}.tmp");
        tmp.writeBytes(c.iv + bytes);
        if (!tmp.renameTo(archivo)) {
            archivo.delete();
            check(tmp.renameTo(archivo))
        }
    }
    fun leer():Sobre? = try {
        val bytes = archivo.readBytes();
        require(bytes.size in 29..16384);
        val c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, llave(false), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        gson.fromJson(String(c.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8), Sobre::class.java).takeIf { System.currentTimeMillis() - it.fecha in 0..86_400_000L }
    } catch (e:Exception) { null }
    fun borrar() {
        archivo.delete();
        File(archivo.parentFile, "${archivo.name}.tmp").delete()
    }
}
