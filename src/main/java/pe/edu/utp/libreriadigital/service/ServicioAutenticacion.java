package pe.edu.utp.libreriadigital.service;

import java.util.Objects;
import java.util.Optional;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.repository.Repositorio;
import pe.edu.utp.libreriadigital.security.HashContrasena;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * Registration and login use cases.
 *
 * <p>Passwords are stored only as PBKDF2 hashes and login failures always
 * report the same message, so the service never reveals whether a DNI
 * exists.</p>
 */
public class ServicioAutenticacion {

    private static final String MENSAJE_CREDENCIALES = "Credenciales inválidas.";

    private final Repositorio<Usuario> usuarios;

    public ServicioAutenticacion(Repositorio<Usuario> usuarios) {
        this.usuarios = Objects.requireNonNull(usuarios, "El repositorio de usuarios es obligatorio");
    }

    /**
     * Creates an account and stores the password hash.
     *
     * @return the persisted user, with its generated id
     * @throws DatoInvalidoException     when data is invalid (weak password, DNI already used)
     * @throws PersistenciaException     when the change cannot be written to disk
     */
    public Usuario registrar(String dni, String nombre, String telefono,
                             RolUsuario rol, String contrasena) throws PersistenciaException {
        Validaciones.exigirDni(dni);
        Validaciones.exigirTextoNoVacio(nombre, "Nombre");
        Validaciones.exigirTelefono(telefono);
        Validaciones.exigirContrasena(contrasena);
        if (rol == null) {
            throw new DatoInvalidoException("El rol no puede ser nulo.");
        }
        if (buscarPorDni(dni).isPresent()) {
            throw new DatoInvalidoException("Ya existe una cuenta con el DNI: " + dni);
        }

        Usuario usuario = switch (rol) {
            case CLIENTE -> new Cliente(dni, nombre, telefono);
            case ADMINISTRADOR -> new Administrador(dni, nombre, telefono);
        };
        usuario.establecerClaveHash(HashContrasena.generarHash(contrasena));
        usuarios.agregar(usuario);
        return usuario;
    }

    /**
     * Authenticates a user by DNI and password.
     *
     * @throws AutenticacionException for unknown DNI or wrong password, always
     *         with the same message
     */
    public Usuario iniciarSesion(String dni, String contrasena)
            throws AutenticacionException, PersistenciaException {
        Optional<Usuario> candidato = buscarPorDni(dni);
        if (candidato.isEmpty() || !passwordCorrecto(candidato.get(), contrasena)) {
            throw new AutenticacionException(MENSAJE_CREDENCIALES);
        }
        return candidato.get();
    }

    private boolean passwordCorrecto(Usuario usuario, String contrasena) {
        String hash = usuario.getClaveHash();
        if (hash == null || contrasena == null) {
            return false;
        }
        try {
            return HashContrasena.verificar(contrasena, hash);
        } catch (DatoInvalidoException hashCorrupto) {
            return false;
        }
    }

    private Optional<Usuario> buscarPorDni(String dni) {
        if (!Validaciones.esDniValido(dni)) {
            return Optional.empty();
        }
        return usuarios.obtenerTodos().stream()
                .filter(usuario -> usuario.getDni().equals(dni))
                .findFirst();
    }
}
