package cl.duoc.tutorvirtual.data.local

import android.content.Context
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException

/**
 * Almacenamiento local de sesión, token JWT y configuración de servidor mediante SharedPreferences.
 */
interface SesionDataSource {
    fun guardarSesion(usuario: UsuarioDto, token: String)
    fun obtenerSesion(): UsuarioDto?
    fun obtenerToken(): String?
    fun limpiarSesion()
    fun guardarHostServidor(host: String)
    fun obtenerHostServidor(): String
}

class SesionLocalDataSource(context: Context) : SesionDataSource {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    override fun guardarSesion(usuario: UsuarioDto, token: String) {
        prefs.edit()
            .putString(KEY_USUARIO_JSON, gson.toJson(usuario))
            .putString(KEY_JWT_TOKEN, token)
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

    override fun obtenerToken(): String? = prefs.getString(KEY_JWT_TOKEN, null)

    override fun limpiarSesion() {
        prefs.edit()
            .remove(KEY_USUARIO_JSON)
            .remove(KEY_JWT_TOKEN)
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
        private const val PREFS_NAME = "sesion_tutor_esucar"
        private const val KEY_USUARIO_JSON = "usuario_activo_json"
        private const val KEY_JWT_TOKEN = "jwt_token"
        private const val KEY_BACKEND_HOST = "backend_host"
    }
}
