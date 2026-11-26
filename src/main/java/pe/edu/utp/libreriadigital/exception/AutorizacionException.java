package pe.edu.utp.libreriadigital.exception;

/**
 * Authorization failure: the authenticated user's role does not allow the
 * requested operation (e.g. a customer reading another customer's purchases).
 */
public class AutorizacionException extends Exception {

    public AutorizacionException(String mensaje) {
        super(mensaje);
    }

    public AutorizacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
