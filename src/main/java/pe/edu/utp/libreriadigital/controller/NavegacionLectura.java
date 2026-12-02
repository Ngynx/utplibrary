package pe.edu.utp.libreriadigital.controller;

/**
 * Navigation and progress abstraction behind the reader (fase-10 S6).
 * Pure state, no JavaFX types: the controller orchestrates, the mode
 * paints, and a future paginated EPUB engine can supply its own
 * implementation without rewriting the module.
 */
public interface NavegacionLectura {

    /** @return how many sections/pages the book has, always &gt;= 1 */
    int total();

    /** @return 0-based index of the current section/page */
    int indiceActual();

    /** @return reading progress in 0..1 (first item is {@code 1/total}) */
    double progreso();

    /** @return true when there is a previous item */
    boolean puedeRetroceder();

    /** @return true when there is a next item */
    boolean puedeAvanzar();

    /** Advances one item when possible; a no-op at the end. */
    void siguiente();

    /** Goes back one item when possible; a no-op at the start. */
    void anterior();

    /**
     * Jumps straight to an index (used when resuming a saved position).
     *
     * @param indice target 0-based index
     * @throws pe.edu.utp.libreriadigital.exception.DatoInvalidoException
     *               when the index is out of range
     */
    void irA(int indice);
}
