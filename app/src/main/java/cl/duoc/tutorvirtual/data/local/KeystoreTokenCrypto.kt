package cl.duoc.tutorvirtual.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Contrato de cifrado/descifrado de tokens en reposo.
 */
interface TokenCrypto {
    fun cifrar(textoPlano: String): String
    fun descifrar(valorCifrado: String): String?
}

/**
 * Implementación AES-256-GCM reutilizable tanto con Android Keystore en producción
 * como con claves AES en memoria durante pruebas unitarias JVM.
 */
class AesGcmTokenCrypto(
    private val claveProvider: () -> SecretKey
) : TokenCrypto {

    override fun cifrar(textoPlano: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, claveProvider())
        val iv = cipher.iv
        val cifrado = cipher.doFinal(textoPlano.toByteArray(StandardCharsets.UTF_8))
        return Base64.getEncoder().encodeToString(iv) + ":" +
            Base64.getEncoder().encodeToString(cifrado)
    }

    override fun descifrar(valorCifrado: String): String? {
        val partes = valorCifrado.split(":", limit = 2)
        if (partes.size != 2 || partes[0].isBlank() || partes[1].isBlank()) return null
        return try {
            val iv = Base64.getDecoder().decode(partes[0])
            val datos = Base64.getDecoder().decode(partes[1])
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, claveProvider(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(datos), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}

/**
 * Cifra y descifra el token JWT en reposo utilizando una clave AES-256-GCM respaldada por Android Keystore.
 */
internal object KeystoreTokenCrypto : TokenCrypto {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "tutor_esucar_jwt_aes_key"

    private val motor = AesGcmTokenCrypto(::obtenerOCrearClave)

    private fun obtenerOCrearClave(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existente = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existente != null) return existente

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun cifrar(textoPlano: String): String = motor.cifrar(textoPlano)

    override fun descifrar(valorCifrado: String): String? = motor.descifrar(valorCifrado)
}
