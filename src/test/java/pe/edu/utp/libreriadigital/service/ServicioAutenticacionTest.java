package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.persistence.UsuarioConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;
import pe.edu.utp.libreriadigital.security.HashContrasena;

class ServicioAutenticacionTest {

    private static final String CLAVE = "claveSegura1";

    @TempDir
    Path directorio;

    private Path archivo;
    private RepositorioXml<Usuario> usuarios;
    private ServicioAutenticacion servicio;

    @BeforeEach
    void configurar() throws Exception {
        archivo = directorio.resolve("usuarios.xml");
        usuarios = new RepositorioXml<>(archivo, new UsuarioConversor());
        servicio = new ServicioAutenticacion(usuarios);
    }

    @Test
    @DisplayName("Registrar almacena el hash, nunca la contraseña en texto plano")
    void registrarAlmacenaHash() throws Exception {
        Usuario usuario = servicio.registrar("12345678", "Ana Torres", "987654321",
                RolUsuario.CLIENTE, CLAVE);

        assertNotEquals(CLAVE, usuario.getClaveHash());
        assertTrue(HashContrasena.verificar(CLAVE, usuario.getClaveHash()));

        String contenidoDisco = java.nio.file.Files.readString(archivo);
        assertFalse(contenidoDisco.contains(CLAVE),
                "El XML no debe contener la contraseña en texto plano");
    }

    @Test
    @DisplayName("El hash sobrevive a una recarga desde disco y permite iniciar sesión")
    void hashPersistidoPermiteLogin() throws Exception {
        Usuario original = servicio.registrar("12345678", "Ana Torres", "987654321",
                RolUsuario.CLIENTE, CLAVE);

        ServicioAutenticacion recargado = new ServicioAutenticacion(
                new RepositorioXml<>(archivo, new UsuarioConversor()));
        Usuario usuario = recargado.iniciarSesion("12345678", CLAVE);

        assertEquals(original.getId(), usuario.getId());
        assertEquals("Ana Torres", usuario.getNombre());
    }

    @Test
    @DisplayName("Rechaza contraseñas con menos de 8 caracteres")
    void rechazaClaveCorta() {
        assertThrows(DatoInvalidoException.class, () -> servicio.registrar(
                "12345678", "Ana", "987654321", RolUsuario.CLIENTE, "1234567"));
    }

    @Test
    @DisplayName("Rechaza DNI duplicado")
    void rechazaDniDuplicado() throws Exception {
        servicio.registrar("12345678", "Ana Torres", "987654321", RolUsuario.CLIENTE, CLAVE);

        assertThrows(DatoInvalidoException.class, () -> servicio.registrar(
                "12345678", "Otra Persona", "987654322", RolUsuario.CLIENTE, CLAVE));
    }

    @Test
    @DisplayName("Login correcto devuelve el usuario autenticado")
    void loginCorrecto() throws Exception {
        servicio.registrar("12345678", "Ana Torres", "987654321", RolUsuario.CLIENTE, CLAVE);

        Usuario usuario = servicio.iniciarSesion("12345678", CLAVE);

        assertEquals("Ana Torres", usuario.getNombre());
        assertEquals(RolUsuario.CLIENTE, usuario.getRol());
    }

    @Test
    @DisplayName("Login con contraseña incorrecta lanza AutenticacionException")
    void loginClaveIncorrecta() throws Exception {
        servicio.registrar("12345678", "Ana Torres", "987654321", RolUsuario.CLIENTE, CLAVE);

        assertThrows(AutenticacionException.class,
                () -> servicio.iniciarSesion("12345678", "claveIncorrecta1"));
    }

    @Test
    @DisplayName("Login con DNI inexistente lanza AutenticacionException (mismo mensaje)")
    void loginDniDesconocido() {
        AutenticacionException desconocido = assertThrows(AutenticacionException.class,
                () -> servicio.iniciarSesion("00000000", CLAVE));

        assertTrue(desconocido.getMessage().contains("inválidas")
                || desconocido.getMessage().contains("invalidas"));
    }

    @Test
    @DisplayName("Registrar un administrador conserva el rol y la subclase")
    void registraRolAdministrador() throws Exception {
        Usuario usuario = servicio.registrar("87654321", "Carlos Ruiz", "912345678",
                RolUsuario.ADMINISTRADOR, CLAVE);

        assertInstanceOf(Administrador.class, usuario);
        assertEquals(RolUsuario.ADMINISTRADOR, usuario.getRol());
    }
}
