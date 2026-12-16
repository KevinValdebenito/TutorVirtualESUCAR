package cl.duoc.tutorvirtual.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.TutorApplication
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FaqViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio =
        (application as TutorApplication).container.faqRepository

    private val _preguntas = MutableStateFlow<List<PreguntaFrecuente>>(emptyList())
    val preguntas: StateFlow<List<PreguntaFrecuente>> = _preguntas.asStateFlow()

    private val _categorias = MutableStateFlow<List<String>>(emptyList())
    val categorias: StateFlow<List<String>> = _categorias.asStateFlow()

    private val _cargando = MutableStateFlow(true)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeOperacion = MutableStateFlow<String?>(null)
    val mensajeOperacion: StateFlow<String?> = _mensajeOperacion.asStateFlow()

    init {
        recargar()
    }

    fun recargar() {
        viewModelScope.launch {
            _cargando.value = true
            try {
                _categorias.value = repositorio.obtenerCategorias()
                _preguntas.value = repositorio.obtenerFaqs()
            } finally {
                _cargando.value = false
            }
        }
    }

    fun buscar(texto: String, categoria: String) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                _preguntas.value = repositorio.obtenerFaqs(
                    categoria = categoria,
                    query = texto
                )
            } finally {
                _cargando.value = false
            }
        }
    }

    fun crearFaq(categoria: String, pregunta: String, respuesta: String) {
        if (categoria.isBlank() || pregunta.isBlank() || respuesta.isBlank()) {
            _mensajeOperacion.value = "Completa categoría, pregunta y respuesta."
            return
        }
        viewModelScope.launch {
            when (val res = repositorio.crearFaq(categoria, pregunta, respuesta)) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    recargar()
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun actualizarFaq(id: Long, categoria: String, pregunta: String, respuesta: String) {
        if (categoria.isBlank() || pregunta.isBlank() || respuesta.isBlank()) {
            _mensajeOperacion.value = "Completa categoría, pregunta y respuesta."
            return
        }
        viewModelScope.launch {
            when (val res = repositorio.actualizarFaq(id, categoria, pregunta, respuesta)) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    recargar()
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }

    fun eliminarFaq(id: Long) {
        viewModelScope.launch {
            when (val res = repositorio.eliminarFaq(id)) {
                is ResultadoOperacion.Exito -> {
                    _mensajeOperacion.value = res.mensaje
                    recargar()
                }
                is ResultadoOperacion.Error -> _mensajeOperacion.value = res.mensaje
            }
        }
    }
}
