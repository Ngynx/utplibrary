package pe.edu.utp.libreriadigital.model;

import java.util.UUID;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * Base class for application accounts.
 *
 * <p>Validates identity data on construction (DNI, name, phone). The password
 * is stored only as a hash: use {@link #establecerClaveHash(String)}, never a
 * plain-text value.</p>
 */
public abstract class Usuario implements Identificable {

    private final String id;
    private final RolUsuario rol;
    private final String dni;
    private String nombre;
    private String telefono;
    private String claveHash;

    protected Usuario(RolUsuario rol, String dni, String nombre, String telefono) {
        this(UUID.randomUUID().toString(), rol, dni, nombre, telefono);
    }

    protected Usuario(String id, RolUsuario rol, String dni, String nombre, String telefono) {
        Validaciones.exigirTextoNoVacio(id, "Id");
        if (rol == null) {
            throw new DatoInvalidoException("El rol no puede ser nulo.");
        }
        Validaciones.exigirDni(dni);
        Validaciones.exigirTextoNoVacio(nombre, "Nombre");
        Validaciones.exigirTelefono(telefono);
        this.id = id;
        this.rol = rol;
        this.dni = dni;
        this.nombre = nombre;
        this.telefono = telefono;
    }

    @Override
    public String getId() {
        return id;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public String getDni() {
        return dni;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        Validaciones.exigirTextoNoVacio(nombre, "Nombre");
        this.nombre = nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        Validaciones.exigirTelefono(telefono);
        this.telefono = telefono;
    }

    /**
     * Stores the password hash produced by the security layer. Plain-text
     * passwords are never accepted.
     */
    public void establecerClaveHash(String claveHash) {
        Validaciones.exigirTextoNoVacio(claveHash, "Clave");
        this.claveHash = claveHash;
    }

    public String getClaveHash() {
        return claveHash;
    }
}
