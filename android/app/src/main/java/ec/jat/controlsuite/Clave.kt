package ec.jat.controlsuite

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Usuario y clave de OneView guardados en el teléfono (12 dic 2026, pedido de Jorge).
 * Van cifrados con una llave del Android Keystore que nunca sale del teléfono: no se guardan
 * en texto, no van a OneDrive ni a ningún respaldo, y se borran desde el botón 🔑 de la ventana OneView.
 */
object Clave {
    private const val LLAVE = "jat_oneview_clave"
    private const val ARCHIVO = "oneview_clave"
    private const val CAMPO = "datos"
    private const val GCM_BITS = 128

    data class Datos(val usuario: String, val clave: String)

    private fun llave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(LLAVE, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(LLAVE, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun prefs(c: Context) = c.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun guardar(c: Context, d: Datos): Boolean = try {
        val texto = JSONObject().put("u", d.usuario).put("c", d.clave).toString()
        val cifra = Cipher.getInstance("AES/GCM/NoPadding")
        cifra.init(Cipher.ENCRYPT_MODE, llave())
        val iv = Base64.encodeToString(cifra.iv, Base64.NO_WRAP)
        val dato = Base64.encodeToString(cifra.doFinal(texto.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs(c).edit().putString(CAMPO, "$iv:$dato").apply()
        true
    } catch (e: Exception) {
        false
    }

    fun leer(c: Context): Datos? = try {
        val guardado = prefs(c).getString(CAMPO, null)
        if (guardado == null) null else {
            val partes = guardado.split(":")
            val cifra = Cipher.getInstance("AES/GCM/NoPadding")
            cifra.init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(GCM_BITS, Base64.decode(partes[0], Base64.NO_WRAP)))
            val j = JSONObject(String(cifra.doFinal(Base64.decode(partes[1], Base64.NO_WRAP)), Charsets.UTF_8))
            Datos(j.optString("u"), j.optString("c"))
        }
    } catch (e: Exception) {
        null // llave perdida (p. ej. app reinstalada): se vuelve a pedir
    }

    fun hay(c: Context): Boolean = prefs(c).contains(CAMPO)

    fun borrar(c: Context) {
        prefs(c).edit().remove(CAMPO).apply()
    }
}
