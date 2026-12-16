package cl.duoc.tutorvirtual.data.model

/**
 * Catálogo de los 4 roles institucionales con privilegios diferenciados.
 */
enum class RolUsuario(
    val nombreVisible: String,
    val descripcion: String
) {
    ESTUDIANTE(
        nombreVisible = "Estudiante",
        descripcion = "Funcionario alumno que consulta guías, FAQs y registra sus avances de tesis."
    ),
    PROFESOR_GUIA(
        nombreVisible = "Profesor Guía",
        descripcion = "Docente guía que evalúa hitos, agrega retroalimentación y gestiona FAQs."
    ),
    COORDINADOR(
        nombreVisible = "Coordinador Académico",
        descripcion = "Jefatura de Estudio que administra el calendario ESUCAR 2026 y hitos."
    ),
    ADMINISTRADOR(
        nombreVisible = "Administrador",
        descripcion = "Administrador de la plataforma con control CRUD total sobre usuarios y módulos."
    );

    companion object {
        fun fromStringOrNull(valor: String?): RolUsuario? {
            if (valor.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.name.equals(valor.trim(), ignoreCase = true) ||
                    it.nombreVisible.equals(valor.trim(), ignoreCase = true)
            }
        }

        fun fromString(valor: String?): RolUsuario {
            return fromStringOrNull(valor)
                ?: throw IllegalArgumentException("Rol de usuario no reconocido: '${valor.orEmpty()}'.")
        }
    }
}

/**
 * Clase base abstracta (POO: Abstracción y Herencia) que modela a cualquier usuario autenticado
 * del sistema Tutor Virtual ESUCAR. Cada rol concreto redefine sus permisos y comportamiento
 * de forma polimórfica.
 */
abstract class UsuarioSistema(
    open val id: Long,
    open val nombre: String,
    open val rut: String,
    open val grado: String,
    open val email: String,
    open val asignatura: String,
    open val temaTesis: String,
    open val profesorGuia: String,
    open val direccion: String,
    open val activo: Boolean = true
) {
    abstract val rol: RolUsuario

    /** Polimorfismo: cada subclase define sus permisos específicos. */
    abstract fun obtenerPermisos(): List<String>

    /** Polimorfismo: saludo contextualizado según el rol institucional. */
    abstract fun obtenerMensajeBienvenida(): String

    /** Polimorfismo: acciones prioritarias disponibles en el panel de inicio. */
    abstract fun obtenerAccionesPrincipales(): List<String>

    /** Polimorfismo: rutas de navegación permitidas en la barra inferior según el rol. */
    abstract fun obtenerRutasPermitidas(): List<String>

    open fun puedeRegistrarAvances(): Boolean = false
    open fun puedeEvaluarHitos(): Boolean = false
    open fun puedeAdministrarHitos(): Boolean = false
    open fun puedeGestionarFaqs(): Boolean = false
    open fun puedeGestionarUsuarios(): Boolean = false

    fun resumenInstitucional(): String = "$nombre · ${rol.nombreVisible} ($grado)"

    fun aPerfilEstudiante(): PerfilEstudiante = PerfilEstudiante(
        nombre = nombre,
        rut = rut,
        grado = grado,
        email = email,
        asignatura = asignatura,
        temaTesis = temaTesis,
        profesorGuia = profesorGuia
    )
}

/** Rol 1: Funcionario Alumno (Estudiante). */
class EstudianteUsuario(
    id: Long,
    nombre: String,
    rut: String,
    grado: String,
    email: String,
    asignatura: String,
    temaTesis: String,
    profesorGuia: String,
    direccion: String,
    activo: Boolean = true
) : UsuarioSistema(id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo) {

    override val rol: RolUsuario = RolUsuario.ESTUDIANTE

    override fun obtenerPermisos(): List<String> = listOf(
        "VER_GUIA",
        "VER_FAQS",
        "VER_HITOS",
        "REGISTRAR_AVANCES",
        "EDITAR_PERFIL"
    )

    override fun obtenerMensajeBienvenida(): String =
        "Hola, $nombre. Continúa registrando los avances de tu $asignatura."

    override fun obtenerAccionesPrincipales(): List<String> = listOf(
        "Consultar Guía Metodológica y referencias Crossref",
        "Registrar avances en tus hitos del Calendario ESUCAR 2026",
        "Revisar preguntas frecuentes por capítulo y actualizar tu perfil"
    )

    override fun obtenerRutasPermitidas(): List<String> =
        listOf("inicio", "guia", "faq", "avances", "perfil")

    override fun puedeRegistrarAvances(): Boolean = true
}

/** Rol 2: Docente Guía (Profesor Guía). */
class ProfesorGuiaUsuario(
    id: Long,
    nombre: String,
    rut: String,
    grado: String,
    email: String,
    asignatura: String,
    temaTesis: String,
    profesorGuia: String,
    direccion: String,
    activo: Boolean = true
) : UsuarioSistema(id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo) {

    override val rol: RolUsuario = RolUsuario.PROFESOR_GUIA

    override fun obtenerPermisos(): List<String> = listOf(
        "VER_GUIA",
        "VER_FAQS",
        "GESTIONAR_FAQS",
        "VER_HITOS",
        "EVALUAR_HITOS",
        "VER_ESTUDIANTES",
        "EDITAR_PERFIL"
    )

    override fun obtenerMensajeBienvenida(): String =
        "Bienvenido, $nombre. Tienes privilegios de evaluación docente y gestión de FAQs."

    override fun obtenerAccionesPrincipales(): List<String> = listOf(
        "Evaluar hitos, aprobar entregas y registrar comentarios docentes",
        "Publicar y actualizar preguntas frecuentes metodológicas",
        "Supervisar avances registrados por los funcionarios alumnos"
    )

    override fun obtenerRutasPermitidas(): List<String> =
        listOf("inicio", "faq", "avances", "perfil")

    override fun puedeEvaluarHitos(): Boolean = true
    override fun puedeGestionarFaqs(): Boolean = true
}

/** Rol 3: Jefatura de Estudio (Coordinador Académico). */
class CoordinadorUsuario(
    id: Long,
    nombre: String,
    rut: String,
    grado: String,
    email: String,
    asignatura: String,
    temaTesis: String,
    profesorGuia: String,
    direccion: String,
    activo: Boolean = true
) : UsuarioSistema(id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo) {

    override val rol: RolUsuario = RolUsuario.COORDINADOR

    override fun obtenerPermisos(): List<String> = listOf(
        "VER_GUIA",
        "VER_FAQS",
        "GESTIONAR_FAQS",
        "VER_HITOS",
        "ADMINISTRAR_HITOS",
        "EVALUAR_HITOS",
        "VER_ESTUDIANTES",
        "EDITAR_PERFIL"
    )

    override fun obtenerMensajeBienvenida(): String =
        "Panel de Coordinación activo para $nombre. Administra hitos y calendario 2026."

    override fun obtenerAccionesPrincipales(): List<String> = listOf(
        "Crear, editar o eliminar hitos del Calendario Académico 2026",
        "Supervisar estados de avance y retroalimentación docente",
        "Mantener actualizado el banco oficial de FAQs ESUCAR"
    )

    override fun obtenerRutasPermitidas(): List<String> =
        listOf("inicio", "faq", "avances", "perfil")

    override fun puedeAdministrarHitos(): Boolean = true
    override fun puedeEvaluarHitos(): Boolean = true
    override fun puedeGestionarFaqs(): Boolean = true
}

/** Rol 4: Administrador de la Plataforma. */
class AdministradorUsuario(
    id: Long,
    nombre: String,
    rut: String,
    grado: String,
    email: String,
    asignatura: String,
    temaTesis: String,
    profesorGuia: String,
    direccion: String,
    activo: Boolean = true
) : UsuarioSistema(id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo) {

    override val rol: RolUsuario = RolUsuario.ADMINISTRADOR

    override fun obtenerPermisos(): List<String> = listOf(
        "VER_GUIA",
        "VER_FAQS",
        "GESTIONAR_FAQS",
        "VER_HITOS",
        "ADMINISTRAR_HITOS",
        "EVALUAR_HITOS",
        "REGISTRAR_AVANCES",
        "GESTIONAR_USUARIOS",
        "EDITAR_PERFIL"
    )

    override fun obtenerMensajeBienvenida(): String =
        "Acceso total de Administración activo para $nombre."

    override fun obtenerAccionesPrincipales(): List<String> = listOf(
        "Gestionar usuarios y asignar roles institucionales (CRUD)",
        "Administrar hitos, avances y preguntas frecuentes",
        "Supervisar la sincronización con los microservicios Spring Boot"
    )

    override fun obtenerRutasPermitidas(): List<String> =
        listOf("inicio", "avances", "faq", "usuarios", "perfil")

    override fun puedeRegistrarAvances(): Boolean = true
    override fun puedeEvaluarHitos(): Boolean = true
    override fun puedeAdministrarHitos(): Boolean = true
    override fun puedeGestionarFaqs(): Boolean = true
    override fun puedeGestionarUsuarios(): Boolean = true
}

/**
 * Fábrica que instancia la subclase concreta de [UsuarioSistema] según el rol recibido.
 */
object UsuarioSistemaFactory {
    fun crear(
        id: Long,
        nombre: String,
        rut: String,
        grado: String,
        email: String,
        rol: RolUsuario,
        asignatura: String,
        temaTesis: String,
        profesorGuia: String,
        direccion: String,
        activo: Boolean = true
    ): UsuarioSistema = when (rol) {
        RolUsuario.ESTUDIANTE -> EstudianteUsuario(
            id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo
        )
        RolUsuario.PROFESOR_GUIA -> ProfesorGuiaUsuario(
            id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo
        )
        RolUsuario.COORDINADOR -> CoordinadorUsuario(
            id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo
        )
        RolUsuario.ADMINISTRADOR -> AdministradorUsuario(
            id, nombre, rut, grado, email, asignatura, temaTesis, profesorGuia, direccion, activo
        )
    }
}
