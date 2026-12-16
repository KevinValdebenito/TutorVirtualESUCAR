package cl.duoc.tutorvirtual.data.local

import android.content.Context
import android.content.SharedPreferences
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException

/**
 * Almacenamiento local de sesión (usuario, token JWT cifrado con Android Keystore y host de servidor).
 */
interface SesionDataSource {
    fun guardarSesion(usuario: UsuarioDto, token: String)
    fun obtenerSesion(): UsuarioDto?
    fun obtenerToken(): String?
    fun limpiarSesion()
    fun guardarHostServidor(host: String)
    fun obtenerHostServidor(): String
}

class SesionLocalDataSource internal constructor(
    private val prefs: SharedPreferences,
    private val tokenCrypto: TokenCrypto = KeystoreTokenCrypto
) : SesionDataSource {

    constructor(context: Context) : this(
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        tokenCrypto = KeystoreTokenCrypto
    )

    private val gson = Gson()

    override fun guardarSesion(usuario: UsuarioDto, token: String) {
        val tokenCifrado = if (token.isNotBlank()) tokenCrypto.cifrar(token) else ""
        prefs.edit()
            .putString(KEY_USUARIO_JSON, gson.toJson(usuario))
            .putString(KEY_JWT_TOKEN_ENC, tokenCifrado)
            .remove(KEY_LEGACY_TOKEN)
            .apply()
    }

    override fun obtenerSesion(): UsuarioDto? {
        val json = prefs.getString(KEY_USUARIO_JSON, null) ?: return null
        return try {
            gson.fromJson(json, UsuarioDto::class.java)
        } catch (_: JsonSyntaxException) {
            limpiarSesion()
            null
        }
    }

    override fun obtenerToken(): String? {
        val cifrado = prefs.getString(KEY_JWT_TOKEN_ENC, null) ?: return null
        if (cifrado.isBlank()) return null
        return tokenCrypto.descifrar(cifrado)
    }

    override fun limpiarSesion() {
        prefs.edit()
            .remove(KEY_USUARIO_JSON)
            .remove(KEY_JWT_TOKEN_ENC)
            .remove(KEY_LEGACY_TOKEN)
            .apply()
    }

    override fun guardarHostServidor(host: String) {
        val normalizado = BackendRetrofitFactory.normalizarHost(host)
        prefs.edit().putString(KEY_BACKEND_HOST, normalizado).apply()
    }

    override fun obtenerHostServidor(): String {
        val guardado = prefs.getString(KEY_BACKEND_HOST, BackendRetrofitFactory.HOST_EMULADOR)
        return BackendRetrofitFactory.normalizarHost(guardado ?: BackendRetrofitFactory.HOST_EMULADOR)
    }

    companion object {
        internal const val PREFS_NAME = "sesion_tutor_esucar"
        internal const val KEY_USUARIO_JSON = "usuario_activo_json"
        internal const val KEY_JWT_TOKEN_ENC = "jwt_token_encrypted"
        internal const val KEY_LEGACY_TOKEN = "jwt_token"
        internal const val KEY_BACKEND_HOST = "backend_host"
    }
}
