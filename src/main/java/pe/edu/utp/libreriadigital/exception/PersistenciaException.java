package pe.edu.utp.libreriadigital.exception;

/**
 * Failure while reading or writing XML files: missing file, malformed XML,
 * unexpected root element or I/O error during atomic writes.
 */
public class PersistenciaException extends Exception {

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
