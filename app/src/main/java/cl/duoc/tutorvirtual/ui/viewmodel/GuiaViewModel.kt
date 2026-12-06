package cl.duoc.tutorvirtual.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.data.model.ReferenciaAcademica
import cl.duoc.tutorvirtual.data.repository.GuiaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class GuiaViewModel : ViewModel() {
    private val _referencias = MutableStateFlow<List<ReferenciaAcademica>>(emptyList())
    val referencias: StateFlow<List<ReferenciaAcademica>> = _referencias

    private val _mensaje = MutableStateFlow("Cargando referencias…")
    val mensaje: StateFlow<String> = _mensaje

    init {
        viewModelScope.launch {
            try {
                val resultados = GuiaRepository.obtenerReferencias()
                _referencias.value = resultados
                _mensaje.value = if (resultados.isEmpty()) "No hay referencias disponibles." else ""
            } catch (e: Exception) {
                _mensaje.value = "Las referencias en línea no están disponibles."
                println("Error al obtener referencias: " + e.localizedMessage)
            }
        }
    }
}
