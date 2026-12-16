package cl.duoc.tutorvirtual.data.local

import android.content.SharedPreferences
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SesionLocalDataSourceTest {

    private fun generarClaveAes256(): SecretKey {
        val gen = KeyGenerator.getInstance("AES")
        gen.init(256)
        return gen.generateKey()
    }

    private val usuarioDemo = UsuarioDto(
        id = 1L,
        nombre = "Rodrigo Morales",
        rut = "18.345.678-9",
        grado = "Cabo 1°",
        email = "rodrigo.morales@esucar.cl",
        rol = "ESTUDIANTE",
        asignatura = "Trabajo de Título II",
        temaTesis = "Protocolo preventivo",
        profesorGuia = "Prof. Nelson Melo",
        direccion = "Macul"
    )

    @Test
    fun `AesGcmTokenCrypto cifra con IV unico, descifra correctamente y rechaza manipulacion o clave distinta`() {
        val clave1 = generarClaveAes256()
        val clave2 = generarClaveAes256()
        val crypto1 = AesGcmTokenCrypto { clave1 }
        val crypto2 = AesGcmTokenCrypto { clave2 }

        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwicm9sIjoiRVNUVURJQU5URSJ9.firmaValida"
        val cifradoA = crypto1.cifrar(jwt)
        val cifradoB = crypto1.cifrar(jwt)

        // Nunca guarda texto plano y genera IV distinto en cada cifrado
        assertFalse(cifradoA.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertNotEquals(cifradoA, cifradoB)
        assertEquals(jwt, crypto1.descifrar(cifradoA))
        assertEquals(jwt, crypto1.descifrar(cifradoB))

        // Simula pérdida/cambio de clave Keystore tras restauración de respaldo -> retorna null seguro
        assertNull(crypto2.descifrar(cifradoA))

        // Simula manipulación de ciphertext (integridad GCM)
        val partes = cifradoA.split(":")
        val alterado = partes[0] + ":" + partes[1].reversed()
        assertNull(crypto1.descifrar(alterado))

        // Formatos malformados o vacíos
        assertNull(crypto1.descifrar(""))
        assertNull(crypto1.descifrar("sin-separador"))
        assertNull(crypto1.descifrar(":solo-derecha"))
        assertNull(crypto1.descifrar("no-es-base64!!!:@@@"))
    }

    @Test
    fun `SesionLocalDataSource persiste JWT cifrado, elimina clave legada y maneja sesion corrupta`() {
        val prefs = InMemorySharedPreferences()
        prefs.edit().putString(SesionLocalDataSource.KEY_LEGACY_TOKEN, "jwt-plano-antiguo").apply()

        val clave = generarClaveAes256()
        val ds = SesionLocalDataSource(prefs, AesGcmTokenCrypto { clave })

        val jwtOriginal = "eyJhbGciOiJIUzI1NiJ9.payload.firma"
        ds.guardarSesion(usuarioDemo, jwtOriginal)

        // Verifica que el token se guardó cifrado y se eliminó la clave legada en texto plano
        assertNull(prefs.getString(SesionLocalDataSource.KEY_LEGACY_TOKEN, null))
        val valorCrudo = prefs.getString(SesionLocalDataSource.KEY_JWT_TOKEN_ENC, null)
        assertNotNull(valorCrudo)
        assertFalse(valorCrudo!!.contains(jwtOriginal))

        // Lectura normal
        assertEquals(usuarioDemo.email, ds.obtenerSesion()?.email)
        assertEquals(jwtOriginal, ds.obtenerToken())

        // Simula restauración con otra clave Keystore (token ilegible)
        val dsOtraClave = SesionLocalDataSource(prefs, AesGcmTokenCrypto { generarClaveAes256() })
        assertNull(dsOtraClave.obtenerToken())

        // Token vacío al guardar sesión
        ds.guardarSesion(usuarioDemo, "")
        assertNull(ds.obtenerToken())

        // JSON de usuario corrupto -> limpia sesión y devuelve null
        prefs.edit().putString(SesionLocalDataSource.KEY_USUARIO_JSON, "{json-corrupto").apply()
        assertNull(ds.obtenerSesion())
        assertNull(prefs.getString(SesionLocalDataSource.KEY_USUARIO_JSON, null))

        // Limpiar sesión explícito
        ds.guardarSesion(usuarioDemo, jwtOriginal)
        ds.limpiarSesion()
        assertNull(ds.obtenerSesion())
        assertNull(ds.obtenerToken())
    }

    @Test
    fun `SesionLocalDataSource normaliza y persiste el host del servidor`() {
        val prefs = InMemorySharedPreferences()
        val ds = SesionLocalDataSource(prefs, AesGcmTokenCrypto { generarClaveAes256() })

        assertEquals(BackendRetrofitFactory.HOST_EMULADOR, ds.obtenerHostServidor())

        ds.guardarHostServidor("http://192.168.1.25:8081/")
        assertEquals("192.168.1.25", ds.obtenerHostServidor())

        ds.guardarHostServidor("   ")
        assertEquals(BackendRetrofitFactory.HOST_EMULADOR, ds.obtenerHostServidor())
    }

    /** Implementación simple en memoria de SharedPreferences para pruebas unitarias JVM. */
    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val cambios = mutableMapOf<String, Any?>()
            private val eliminados = mutableSetOf<String>()
            private var limpiarTodo = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) cambios[key] = value
                return this
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
                if (key != null) cambios[key] = values
                return this
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
                if (key != null) cambios[key] = value
                return this
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
                if (key != null) cambios[key] = value
                return this
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
                if (key != null) cambios[key] = value
                return this
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) cambios[key] = value
                return this
            }
            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) eliminados.add(key)
                return this
            }
            override fun clear(): SharedPreferences.Editor {
                limpiarTodo = true
                return this
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (limpiarTodo) data.clear()
                eliminados.forEach { data.remove(it) }
                cambios.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
            }
        }
    }
}
