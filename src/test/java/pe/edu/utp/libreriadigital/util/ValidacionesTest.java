package pe.edu.utp.libreriadigital.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class ValidacionesTest {

    @Test
    @DisplayName("DNI: exactamente 8 dígitos")
    void validaDni() {
        assertTrue(Validaciones.esDniValido("12345678"));
        assertFalse(Validaciones.esDniValido("1234567"));
        assertFalse(Validaciones.esDniValido("123456789"));
        assertFalse(Validaciones.esDniValido("1234567a"));
        assertFalse(Validaciones.esDniValido(""));
        assertFalse(Validaciones.esDniValido(null));
    }

    @Test
    @DisplayName("Teléfono: exactamente 9 dígitos")
    void validaTelefono() {
        assertTrue(Validaciones.esTelefonoValido("987654321"));
        assertFalse(Validaciones.esTelefonoValido("98765432"));
        assertFalse(Validaciones.esTelefonoValido("9876543210"));
        assertFalse(Validaciones.esTelefonoValido("98765432A"));
        assertFalse(Validaciones.esTelefonoValido(null));
    }

    @Test
    @DisplayName("Contraseña: mínimo 8 caracteres")
    void validaContrasena() {
        assertTrue(Validaciones.esContrasenaValida("abcdefgh"));
        assertFalse(Validaciones.esContrasenaValida("abcdefg"));
        assertFalse(Validaciones.esContrasenaValida(""));
        assertFalse(Validaciones.esContrasenaValida(null));
    }

    @Test
    @DisplayName("Las versiones exigir* lanzan DatoInvalidoException")
    void exigirLanzaExcepcion() {
        assertThrows(DatoInvalidoException.class, () -> Validaciones.exigirDni("123"));
        assertThrows(DatoInvalidoException.class, () -> Validaciones.exigirTelefono("98765"));
        assertThrows(DatoInvalidoException.class, () -> Validaciones.exigirContrasena("abc"));
        assertThrows(DatoInvalidoException.class, () -> Validaciones.exigirTextoNoVacio("   ", "Nombre"));
        assertThrows(DatoInvalidoException.class, () -> Validaciones.exigirTextoNoVacio(null, "Nombre"));
    }

    @Test
    @DisplayName("exigirTextoNoVacio acepta texto con contenido")
    void exigirTextoNoVacioAcepta() {
        Validaciones.exigirTextoNoVacio("Ana Torres", "Nombre");
        Validaciones.exigirDni("12345678");
    }
}
