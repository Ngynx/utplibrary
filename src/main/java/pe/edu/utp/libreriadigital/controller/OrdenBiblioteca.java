package pe.edu.utp.libreriadigital.controller;

/**
 * Sort options for the library grid (DESIGN.md §8). "Última lectura" is
 * deferred because the model has no such field.
 */
public enum OrdenBiblioteca {
    /** Incorporation date, newest first (default). */
    INCORPORACION,
    /** Title, case-insensitive. */
    TITULO,
    /** Author, case-insensitive. */
    AUTOR
}
