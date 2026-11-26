package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class ClienteTest {

    @Test
    @DisplayName("Crea un cliente con datos válidos")
    void creaClienteValido() {
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        assertEquals("12345678", cliente.getDni());
        assertEquals("Ana Torres", cliente.getNombre());
        assertEquals("987654321", cliente.getTelefono());
        assertEquals(RolUsuario.CLIENTE, cliente.getRol());
        assertNotNull(cliente.getId());
    }

    @Test
    @DisplayName("Rechaza DNI con menos de 8 dígitos")
    void rechazaDniInvalido() {
        assertThrows(DatoInvalidoException.class,
                () -> new Cliente("1234567", "Ana Torres", "987654321"));
    }

    @Test
    @DisplayName("Rechaza teléfono con 8 dígitos")
    void rechazaTelefonoInvalido() {
        assertThrows(DatoInvalidoException.class,
                () -> new Cliente("12345678", "Ana Torres", "98765432"));
    }

    @Test
    @DisplayName("Rechaza nombre en blanco")
    void rechazaNombreEnBlanco() {
        assertThrows(DatoInvalidoException.class,
                () -> new Cliente("12345678", "   ", "987654321"));
    }

    @Test
    @DisplayName("Rechaza clave hash vacía")
    void rechazaClaveVacia() {
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");
        assertThrows(DatoInvalidoException.class, () -> cliente.establecerClaveHash("  "));
    }
}
