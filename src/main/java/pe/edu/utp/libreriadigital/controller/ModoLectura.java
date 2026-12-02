package pe.edu.utp.libreriadigital.controller;

/**
 * Rendering strategy per book format (fase-10 S6): the controller only
 * orchestrates navigation, labels, progress and chrome; each mode owns
 * how the reading surface is painted. EPUB renders section text, PDF
 * renders one rasterised page — swapping in a future engine means adding
 * a mode, not rewriting the screen.
 */
public interface ModoLectura {

    /**
     * Requests the item at the given index to be painted into the reading
     * surface. EPUB paints synchronously; PDF rasterises on a background
     * thread and swaps the image on the FX thread when ready (the mode
     * discards stale results itself).
     *
     * @param indice 0-based section/page index
     */
    void pintar(int indice);

    /**
     * Builds the navigation label for the current item.
     *
     * @param indice 0-based index being shown
     * @param total  total items in the book
     * @return localized label, e.g. {@code Sección 1 de 3} or {@code Página 1 de 2}
     */
    String etiqueta(int indice, int total);

    /** @return true when the typography/margins combos apply (EPUB) */
    boolean admiteTipografia();

    /** @return true when the zoom combo applies (PDF) */
    boolean admiteZoom();

    /**
     * Sets the render scale for the next paint (PDF zoom). Ignored by
     * modes without zoom.
     *
     * @param escala scale factor, 1 = 100 %
     */
    void aplicarZoom(double escala);
}
