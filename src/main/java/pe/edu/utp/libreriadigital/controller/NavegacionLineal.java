package pe.edu.utp.libreriadigital.controller;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

/**
 * Linear index navigation shared by EPUB sections and PDF pages
 * (fase-10 S6). Bounds-checked: moving past either end is a no-op, and
 * jumping validates the target before accepting it.
 */
public final class NavegacionLineal implements NavegacionLectura {

    private final int total;
    private int actual;

    /**
     * @param total how many items the book has, at least 1
     * @throws DatoInvalidoException when there is nothing to navigate
     */
    public NavegacionLineal(int total) {
        if (total < 1) {
            throw new DatoInvalidoException(
                    "El libro no contiene páginas ni secciones legibles.");
        }
        this.total = total;
        this.actual = 0;
    }

    @Override
    public int total() {
        return total;
    }

    @Override
    public int indiceActual() {
        return actual;
    }

    @Override
    public double progreso() {
        return (actual + 1.0) / total;
    }

    @Override
    public boolean puedeRetroceder() {
        return actual > 0;
    }

    @Override
    public boolean puedeAvanzar() {
        return actual < total - 1;
    }

    @Override
    public void siguiente() {
        if (puedeAvanzar()) {
            actual++;
        }
    }

    @Override
    public void anterior() {
        if (puedeRetroceder()) {
            actual--;
        }
    }

    @Override
    public void irA(int indice) {
        if (indice < 0 || indice >= total) {
            throw new DatoInvalidoException(
                    "El índice de lectura está fuera de rango: " + indice);
        }
        actual = indice;
    }
}
