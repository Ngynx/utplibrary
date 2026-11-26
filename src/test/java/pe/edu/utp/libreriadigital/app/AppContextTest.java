package pe.edu.utp.libreriadigital.app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Phase 6 wiring: the composition root builds every repository and service in
 * a given data directory without touching the file system outside it.
 */
class AppContextTest {

    @TempDir
    Path directorio;

    @Test
    @DisplayName("The context exposes every application service")
    void exponeTodosLosServicios() throws Exception {
        AppContext contexto = new AppContext(directorio);

        assertNotNull(contexto.getServicioAutenticacion());
        assertNotNull(contexto.getServicioLibros());
        assertNotNull(contexto.getServicioColecciones());
        assertNotNull(contexto.getServicioCompras());
    }

    @Test
    @DisplayName("The data directory exists after building the context")
    void directorioDeDatosExiste() throws Exception {
        new AppContext(directorio);

        assertTrue(Files.isDirectory(directorio));
    }

    @Test
    @DisplayName("A fresh context reports no registered users")
    void usuariosInicialmenteVacios() throws Exception {
        AppContext contexto = new AppContext(directorio);

        assertFalse(contexto.hayUsuarios());
    }

    @Test
    @DisplayName("hayUsuarios turns true once an account is registered")
    void usuariosDespuesDeRegistrar() throws Exception {
        AppContext contexto = new AppContext(directorio);
        contexto.getServicioAutenticacion().registrar(
                "12345678", "Ana Torres", "987654321",
                pe.edu.utp.libreriadigital.model.RolUsuario.CLIENTE, "Clave1234");

        assertTrue(contexto.hayUsuarios());
    }
}
