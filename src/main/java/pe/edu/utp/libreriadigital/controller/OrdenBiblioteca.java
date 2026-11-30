package pe.edu.utp.libreriadigital.controller;

/**
 * Sort options for the library grid (DESIGN.md §8).
 */
public enum OrdenBiblioteca {
    /** Incorporation date, newest first (default). */
    INCORPORACION,
    /** Title, case-insensitive. */
    TITULO,
    /** Author, case-insensitive. */
    AUTOR,
    /** Latest reading date, newest first; never-read books go last. */
    ULTIMA_LECTURA
}
