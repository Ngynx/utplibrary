package pe.edu.utp.libreriadigital.exception;

/**
 * Signals a failed query against the Europeana API: missing credentials,
 * rejected keys, network failures, HTTP errors or malformed payloads.
 * Messages are user-facing (Spanish) and must never contain the API key.
 */
public class EuropeanaException extends Exception {

    public EuropeanaException(String mensaje) {
        super(mensaje);
    }

    public EuropeanaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
