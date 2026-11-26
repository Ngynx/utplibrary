package pe.edu.utp.libreriadigital.exception;

/**
 * Authentication failure: unknown DNI, missing account or wrong password.
 */
public class AutenticacionException extends Exception {

    public AutenticacionException(String mensaje) {
        super(mensaje);
    }

    public AutenticacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
