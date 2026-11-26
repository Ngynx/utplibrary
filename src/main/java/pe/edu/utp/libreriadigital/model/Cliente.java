package pe.edu.utp.libreriadigital.model;

/**
 * Customer account: may only consult their own purchases.
 */
public class Cliente extends Usuario {

    public Cliente(String dni, String nombre, String telefono) {
        super(RolUsuario.CLIENTE, dni, nombre, telefono);
    }

    public Cliente(String id, String dni, String nombre, String telefono) {
        super(id, RolUsuario.CLIENTE, dni, nombre, telefono);
    }
}
