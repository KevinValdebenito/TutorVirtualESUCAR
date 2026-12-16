package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory

data class LoginRequestDto(
    val email: String,
    val password: String
)

data class RegisterRequestDto(
    val nombre: String,
    val rut: String,
    val grado: String,
    val email: String,
    val password: String,
    val rol: String,
    val asignatura: String,
    val temaTesis: String = "Tema por definir según pauta ESUCAR",
    val profesorGuia: String = "Prof. Nelson Melo",
    val direccion: String = "Escuela de Suboficiales de Carabineros, Macul"
)

data class UpdateUsuarioRequestDto(
    val nombre: String? = null,
    val rut: String? = null,
    val grado: String? = null,
    val email: String? = null,
    val nuevaPassword: String? = null,
    val rol: String? = null,
    val asignatura: String? = null,
    val temaTesis: String? = null,
    val profesorGuia: String? = null,
    val direccion: String? = null,
    val activo: Boolean? = null
)

data class RecoverPasswordRequestDto(
    val email: String,
    val rut: String
)

data class ResetPasswordRequestDto(
    val email: String,
    val codigoRecuperacion: String,
    val nuevaPassword: String
)

data class UsuarioDto(
    val id: Long = 0,
    val nombre: String = "",
    val rut: String = "",
    val grado: String = "",
    val email: String = "",
    val rol: String = "ESTUDIANTE",
    val rolNombreVisible: String = "Estudiante",
    val asignatura: String = "",
    val temaTesis: String = "",
    val profesorGuia: String = "",
    val direccion: String = "",
    val activo: Boolean = true,
    val permisos: List<String> = emptyList()
) {
    fun aDominio(): UsuarioSistema = UsuarioSistemaFactory.crear(
        id = id,
        nombre = nombre,
        rut = rut,
        grado = grado,
        email = email,
        rol = RolUsuario.fromString(rol),
        asignatura = asignatura,
        temaTesis = temaTesis,
        profesorGuia = profesorGuia,
        direccion = direccion,
        activo = activo
    )
}

data class AuthResponseDto(
    val mensaje: String = "",
    val token: String = "",
    val usuario: UsuarioDto = UsuarioDto(),
    val permisos: List<String> = emptyList()
)

data class RecoverResponseDto(
    val mensaje: String = "",
    val codigoTemporal: String? = null,
    val expiraEn: String? = null,
    val avisoModoEvaluacion: String? = null
)

data class ResetPasswordResponseDto(
    val mensaje: String = "",
    val usuario: UsuarioDto = UsuarioDto()
)

data class RolInfoDto(
    val codigo: String = "",
    val nombreVisible: String = "",
    val descripcion: String = "",
    val permisos: List<String> = emptyList()
)

data class ApiErrorDto(
    val status: Int = 0,
    val error: String = "",
    val mensaje: String = "",
    val detalles: Map<String, String> = emptyMap()
)
