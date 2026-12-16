package cl.duoc.tutorvirtual.domain

/**
 * Validaciones desacopladas de la UI (Kotlin puro, 100% testeable con JUnit sin dependencias Android).
 */
object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val RUT_REGEX = Regex("^\\d{1,2}\\.?\\d{3}\\.?\\d{3}-[\\dkK]$")
    private val CODIGO_REGEX = Regex("^\\d{6}$")

    fun validarEmail(email: String): String? {
        val limpio = email.trim()
        return when {
            limpio.isEmpty() -> "El correo institucional es obligatorio"
            !EMAIL_REGEX.matches(limpio) -> "Ingresa un correo electrónico válido"
            else -> null
        }
    }

    fun validarPassword(password: String): String? {
        return when {
            password.isBlank() -> "La contraseña es obligatoria"
            password.length < 6 -> "Debe tener al menos 6 caracteres"
            else -> null
        }
    }

    fun validarConfirmacionPassword(password: String, confirmacion: String): String? {
        return when {
            confirmacion.isBlank() -> "Confirma tu contraseña"
            password != confirmacion -> "Las contraseñas no coinciden"
            else -> null
        }
    }

    fun validarNombre(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "El nombre completo es obligatorio"
            limpio.length < 3 -> "Ingresa al menos 3 caracteres"
            else -> null
        }
    }

    fun validarRut(rut: String): String? {
        val limpio = rut.trim()
        return when {
            limpio.isEmpty() -> "El RUT es obligatorio"
            !RUT_REGEX.matches(limpio) -> "Formato esperado: 18.345.678-9"
            else -> null
        }
    }

    fun validarCodigoRecuperacion(codigo: String): String? {
        val limpio = codigo.trim()
        return when {
            limpio.isEmpty() -> "Ingresa el código de 6 dígitos"
            !CODIGO_REGEX.matches(limpio) -> "El código debe tener exactamente 6 dígitos"
            else -> null
        }
    }
}
