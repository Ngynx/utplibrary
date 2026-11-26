package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AdministradorTest {

    @Test
    @DisplayName("El administrador tiene rol ADMINISTRADOR")
    void tieneRolAdministrador() {
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");

        assertEquals(RolUsuario.ADMINISTRADOR, admin.getRol());
        assertNotNull(admin.getId());
        assertEquals("Carlos Ruiz", admin.getNombre());
    }
}
