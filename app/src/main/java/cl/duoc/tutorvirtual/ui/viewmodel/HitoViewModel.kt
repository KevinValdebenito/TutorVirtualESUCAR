package cl.duoc.tutorvirtual.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.TutorApplication
import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import cl.duoc.tutorvirtual.notificaciones.RecordatoriosHitos
import cl.duoc.tutorvirtual.util.FechasHito
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FormularioAvanceUiState(
    val hitoId: Long? = null,
    val visible: Boolean = false,
    val titulo: String = "",
    val descripcion: String = "",
    val errorTitulo: String? = null,
    val errorDescripcion: String? = null,
    val errorGeneral: String? = null
)

class HitoViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio =
        (application as TutorApplication).container.hitoRepository

    val hitos = repositorio.hitosFlow
    val avances = repositorio.avancesFlow
    val estadoSincronizacion = repositorio.estadoSincronizacionFlow

    private val _cargando = MutableStateFlow(true)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeOperacion = MutableStateFlow<String?>(null)
    val mensajeOperacion: StateFlow<String?> = _mensajeOperacion.asStateFlow()

    private val _formularioAvance = MutableStateFlow(FormularioAvanceUiState())
    val formularioAvance: StateFlow<FormularioAvanceUiState> =
        _formularioAvance.asStateFlow()

    init {
        recargar()
    }

    fun recargar() {
        viewModelScope.launch {
            _cargando.value = true
            try {
                repositorio.recargarDatos()
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarMensaje() {
        _mensajeOperacion.value = null
    }

    fun crearHito(titulo: String, descripcion: String, fechaLimite: String) {
        if (titulo.isBlank() || descripcion.isBlank() || FechasHito.leer(fechaLimite.trim()) == null) {
            _mensajeOperacion.value = "Completa título, descripción y fecha válida (dd/MM/yyyy)."
            return
        }
        viewModelScope.launch {
            when (val res = repositorio.crearHito(titulo, descripcion, fechaLimite)) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    RecordatoriosHitos.programar(getApplication<Application>(), res.datos)
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun evaluarHito(
        id: Long,
        estado: EstadoHito,
        porcentaje: Int,
        comentariosDocente: String
    ) {
        viewModelScope.launch {
            when (val res = repositorio.evaluarOActualizarHito(
                id = id,
                nuevoEstado = estado,
                nuevoPorcentaje = porcentaje,
                comentariosDocente = comentariosDocente
            )) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    RecordatoriosHitos.programar(getApplication<Application>(), res.datos)
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun eliminarHito(id: Long) {
        viewModelScope.launch {
            when (val res = repositorio.eliminarHito(id)) {
                is ResultadoOperacion.Exito -> _mensajeOperacion.value = res.mensaje
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun cambiarEstado(
        id: Long,
        estado: EstadoHito,
        porcentaje: Int
    ) {
        viewModelScope.launch {
            when (val res = repositorio.evaluarOActualizarHito(id, estado, porcentaje)) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    RecordatoriosHitos.programar(getApplication<Application>(), res.datos)
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun actualizarFechaLimite(id: Long, fecha: String) {
        val fechaElegida = FechasHito.leer(fecha)
        if (fechaElegida == null) {
            _mensajeOperacion.value = "Fecha inválida. Usa formato dd/MM/yyyy."
            return
        }

        viewModelScope.launch {
            val actual = repositorio.obtenerHitoPorId(id) ?: return@launch
            when (val res = repositorio.evaluarOActualizarHito(
                id = id,
                nuevoEstado = actual.estado,
                nuevoPorcentaje = actual.porcentajeAvance,
                nuevaFechaLimite = fecha
            )) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    RecordatoriosHitos.programar(getApplication<Application>(), res.datos)
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun alternarFormularioAvance(hitoId: Long) {
        val actual = _formularioAvance.value
        _formularioAvance.value = if (actual.visible && actual.hitoId == hitoId) {
            FormularioAvanceUiState()
        } else {
            FormularioAvanceUiState(hitoId = hitoId, visible = true)
        }
    }

    fun onTituloAvanceChange(valor: String) {
        _formularioAvance.update {
            it.copy(titulo = valor, errorTitulo = null, errorGeneral = null)
        }
    }

    fun onDescripcionAvanceChange(valor: String) {
        _formularioAvance.update {
            it.copy(descripcion = valor, errorDescripcion = null, errorGeneral = null)
        }
    }

    fun registrarAvance() {
        val formulario = _formularioAvance.value
        val errorTitulo = if (formulario.titulo.isBlank()) "El título es obligatorio" else null
        val errorDescripcion =
            if (formulario.descripcion.isBlank()) "La descripción es obligatoria" else null
        val hitoId = formulario.hitoId

        if (errorTitulo != null || errorDescripcion != null || hitoId == null) {
            _formularioAvance.update {
                it.copy(
                    errorTitulo = errorTitulo,
                    errorDescripcion = errorDescripcion,
                    errorGeneral = if (hitoId == null) "No se pudo identificar el hito" else null
                )
            }
            return
        }

        val avance = Avance(
            hitoId = hitoId,
            titulo = formulario.titulo.trim(),
            descripcion = formulario.descripcion.trim(),
            fecha = FechasHito.mostrar(LocalDate.now())
        )

        viewModelScope.launch {
            when (val res = repositorio.registrarAvanceRemoto(avance)) {
                is ResultadoOperacion.Exito -> {
                    _formularioAvance.value = FormularioAvanceUiState()
                    _mensajeOperacion.value = res.mensaje
                }
                is ResultadoOperacion.Error -> {
                    _formularioAvance.value = formulario.copy(errorGeneral = res.mensaje)
                }
            }
        }
    }

    fun eliminarAvance(id: Long) {
        viewModelScope.launch {
            when (val res = repositorio.eliminarAvanceRemoto(id)) {
                is ResultadoOperacion.Exito -> _mensajeOperacion.value = res.mensaje
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }
}
