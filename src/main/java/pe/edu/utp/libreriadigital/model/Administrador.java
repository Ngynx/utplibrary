package pe.edu.utp.libreriadigital.model;

/**
 * Administrator account: may consult every purchase in the system.
 */
public class Administrador extends Usuario {

    public Administrador(String dni, String nombre, String telefono) {
        super(RolUsuario.ADMINISTRADOR, dni, nombre, telefono);
    }

    public Administrador(String id, String dni, String nombre, String telefono) {
        super(id, RolUsuario.ADMINISTRADOR, dni, nombre, telefono);
    }
}
