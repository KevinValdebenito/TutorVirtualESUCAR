package cl.duoc.tutorvirtual.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `validarEmail acepta correo institucional valido y rechaza vacio o mal formado`() {
        assertNull(AuthValidator.validarEmail("rodrigo.morales@esucar.cl"))
        assertNull(AuthValidator.validarEmail("  admin+test@duocuc.cl  "))
        assertEquals("El correo institucional es obligatorio", AuthValidator.validarEmail("   "))
        assertEquals("Ingresa un correo electrónico válido", AuthValidator.validarEmail("sin-arroba.cl"))
        assertEquals("Ingresa un correo electrónico válido", AuthValidator.validarEmail("usuario@dominio"))
    }

    @Test
    fun `validarPassword exige minimo 6 caracteres y no vacio`() {
        assertNull(AuthValidator.validarPassword("Esucar2026!"))
        assertNull(AuthValidator.validarPassword("123456"))
        assertEquals("La contraseña es obligatoria", AuthValidator.validarPassword("   "))
        assertEquals("Debe tener al menos 6 caracteres", AuthValidator.validarPassword("12345"))
    }

    @Test
    fun `validarConfirmacionPassword detecta vacio y desajuste`() {
        assertNull(AuthValidator.validarConfirmacionPassword("Esucar2026!", "Esucar2026!"))
        assertEquals("Confirma tu contraseña", AuthValidator.validarConfirmacionPassword("Esucar2026!", "  "))
        assertEquals("Las contraseñas no coinciden", AuthValidator.validarConfirmacionPassword("Esucar2026!", "OtraClave!"))
    }

    @Test
    fun `validarNombre exige al menos 3 caracteres`() {
        assertNull(AuthValidator.validarNombre("Rodrigo Morales"))
        assertEquals("El nombre completo es obligatorio", AuthValidator.validarNombre(""))
        assertEquals("Ingresa al menos 3 caracteres", AuthValidator.validarNombre("Al"))
    }

    @Test
    fun `validarRut acepta formato con o sin puntos y rechaza invalidos`() {
        assertNull(AuthValidator.validarRut("18.345.678-9"))
        assertNull(AuthValidator.validarRut("18345678-K"))
        assertNull(AuthValidator.validarRut("9.876.543-k"))
        assertEquals("El RUT es obligatorio", AuthValidator.validarRut("   "))
        assertNotNull(AuthValidator.validarRut("18.345.678"))
        assertNotNull(AuthValidator.validarRut("ABC-1"))
    }

    @Test
    fun `validarCodigoRecuperacion exige exactamente 6 digitos`() {
        assertNull(AuthValidator.validarCodigoRecuperacion("123456"))
        assertNull(AuthValidator.validarCodigoRecuperacion(" 009871 "))
        assertEquals("Ingresa el código de 6 dígitos", AuthValidator.validarCodigoRecuperacion(""))
        assertEquals("El código debe tener exactamente 6 dígitos", AuthValidator.validarCodigoRecuperacion("12345"))
        assertEquals("El código debe tener exactamente 6 dígitos", AuthValidator.validarCodigoRecuperacion("12345A"))
    }
}
