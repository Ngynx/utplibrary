package pe.edu.utp.libreriadigital.exception;

/**
 * Thrown when incoming data does not satisfy the validation rules of the
 * domain (DNI, phone, password, price, empty collections, ...).
 */
public class DatoInvalidoException extends RuntimeException {

    public DatoInvalidoException(String mensaje) {
        super(mensaje);
    }

    public DatoInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
