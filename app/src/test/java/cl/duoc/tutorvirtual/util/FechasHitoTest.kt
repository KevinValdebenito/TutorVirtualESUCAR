package cl.duoc.tutorvirtual.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FechasHitoTest {

    @Test
    fun `leer convierte fechas calendario ESUCAR validas`() {
        assertEquals(LocalDate.of(2026, 4, 24), FechasHito.leer("24/04/2026"))
        assertEquals(LocalDate.of(2028, 2, 29), FechasHito.leer("29/02/2028"))
    }

    @Test
    fun `leer rechaza fechas inexistentes o formato incorrecto en modo estricto`() {
        assertNull(FechasHito.leer("31/02/2026"))
        assertNull(FechasHito.leer("29/02/2026"))
        assertNull(FechasHito.leer("2026-04-24"))
        assertNull(FechasHito.leer(""))
    }

    @Test
    fun `mostrar formatea LocalDate como dd MM yyyy`() {
        assertEquals("06/11/2026", FechasHito.mostrar(LocalDate.of(2026, 11, 6)))
    }
}
