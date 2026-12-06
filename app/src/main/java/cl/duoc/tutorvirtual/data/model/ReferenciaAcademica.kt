package cl.duoc.tutorvirtual.data.model

data class ReferenciaAcademica(
    val DOI: String,
    val title: List<String>?
)

data class ResultadosCrossref(val items: List<ReferenciaAcademica>)

data class RespuestaCrossref(val message: ResultadosCrossref)
