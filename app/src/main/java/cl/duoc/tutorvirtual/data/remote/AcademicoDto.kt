package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente

data class HitoDto(
    val id: Long = 0,
    val titulo: String = "",
    val descripcion: String = "",
    val formatoRequerido: String = "Documento Word / PDF según norma institucional ESUCAR y APA 7",
    val fechaLimite: String = "",
    val estado: String = "POR_INICIAR",
    val porcentajeAvance: Int = 0,
    val ponderacion: String = "20%",
    val asignatura: String = "Trabajo de Título II",
    val comentariosDocente: String = "",
    val criteriosEvaluacion: String = ""
) {
    fun aDominio(): Hito = Hito(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        formatoRequerido = formatoRequerido,
        fechaLimite = fechaLimite,
        estado = EstadoHito.fromString(estado),
        porcentajeAvance = porcentajeAvance,
        comentariosDocente = comentariosDocente,
        criteriosEvaluacion = criteriosEvaluacion
    )
}

data class HitoRequestDto(
    val titulo: String,
    val descripcion: String,
    val formatoRequerido: String,
    val fechaLimite: String,
    val estado: String,
    val porcentajeAvance: Int,
    val comentariosDocente: String = "",
    val criteriosEvaluacion: String = ""
)

data class AvanceDto(
    val id: Long = 0,
    val hitoId: Long = 0,
    val autorUsuarioId: Long? = null,
    val titulo: String = "",
    val descripcion: String = "",
    val fecha: String = "",
    val horasDedicadas: Int = 1,
    val rutaAdjunto: String? = null,
    val autorEmail: String? = null
) {
    fun aDominio(): Avance = Avance(
        id = id,
        hitoId = hitoId,
        titulo = titulo,
        descripcion = descripcion,
        fecha = fecha,
        horasDedicadas = horasDedicadas,
        rutaAdjunto = rutaAdjunto
    )
}

/**
 * Solicitud para registrar/editar un avance: no incluye autorEmail ni autorUsuarioId porque
 * el microservicio los toma directamente del JWT autenticado.
 */
data class AvanceRequestDto(
    val hitoId: Long,
    val titulo: String,
    val descripcion: String,
    val fecha: String? = null,
    val horasDedicadas: Int = 1,
    val rutaAdjunto: String? = null
)

data class FaqDto(
    val id: Long = 0,
    val categoria: String = "",
    val pregunta: String = "",
    val respuesta: String = ""
) {
    fun aDominio(): PreguntaFrecuente = PreguntaFrecuente(
        id = id,
        categoria = categoria,
        pregunta = pregunta,
        respuesta = respuesta
    )
}

data class FaqRequestDto(
    val categoria: String,
    val pregunta: String,
    val respuesta: String
)
