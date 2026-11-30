package pe.edu.utp.libreriadigital.model;

/**
 * Library sections offered by the sidebar (DESIGN.md §3.1).
 */
public enum VistaBiblioteca {
    /** Every book in the catalogue, in repository order. */
    TODOS,
    /** Books with the newest incorporation date first. */
    RECIENTES,
    /** Books marked as favourite. */
    FAVORITOS,
    /** Books marked as downloaded. */
    DESCARGADOS,
    /** Books whose reading state is {@code LEIDO}. */
    LEIDOS,
    /** Books whose reading state is not {@code LEIDO}. */
    NO_LEIDOS
}
