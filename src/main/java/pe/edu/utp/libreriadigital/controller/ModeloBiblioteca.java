package pe.edu.utp.libreriadigital.controller;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;

/**
 * Presentation rules for the library screen: sidebar view filtering,
 * sort order and empty-state copy (DESIGN.md §4, §8, §10). Pure logic, no
 * JavaFX types, so every rule is unit-testable.
 */
public class ModeloBiblioteca {

    public static final String MENSAJE_BIBLIOTECA_VACIA = "Tu biblioteca está vacía";
    public static final String MENSAJE_BIBLIOTECA_VACIA_SECUNDARIO =
            "Los libros que agregues aparecerán aquí.";
    public static final String MENSAJE_SIN_RESULTADOS = "No se encontraron libros";
    public static final String MENSAJE_SIN_RESULTADOS_SECUNDARIO =
            "Prueba con otra búsqueda o modifica los filtros.";
    public static final String MENSAJE_COLECCION_VACIA =
            "Esta colección todavía no tiene libros";

    private VistaBiblioteca vista = VistaBiblioteca.TODOS;
    private OrdenBiblioteca orden = OrdenBiblioteca.INCORPORACION;

    public VistaBiblioteca getVista() {
        return vista;
    }

    public void setVista(VistaBiblioteca vista) {
        this.vista = Objects.requireNonNull(vista, "La vista no puede ser nula");
    }

    public OrdenBiblioteca getOrden() {
        return orden;
    }

    public void setOrden(OrdenBiblioteca orden) {
        this.orden = Objects.requireNonNull(orden, "El orden no puede ser nulo");
    }

    /**
     * Applies the sidebar view and the selected sort to a list of books.
     * The {@link VistaBiblioteca#RECIENTES} view always sorts by
     * incorporation date regardless of the chosen order.
     */
    public List<Libro> aplicar(List<Libro> catalogo) {
        List<Libro> filtrados = switch (vista) {
            case TODOS, RECIENTES -> catalogo;
            case FAVORITOS -> catalogo.stream().filter(Libro::isFavorito).toList();
            case DESCARGADOS -> catalogo.stream().filter(Libro::isDescargado).toList();
            case LEIDOS -> catalogo.stream()
                    .filter(libro -> libro.getEstadoLectura() == EstadoLectura.LEIDO)
                    .toList();
            case NO_LEIDOS -> catalogo.stream()
                    .filter(libro -> libro.getEstadoLectura() != EstadoLectura.LEIDO)
                    .toList();
        };

        OrdenBiblioteca ordenEfectivo =
                vista == VistaBiblioteca.RECIENTES ? OrdenBiblioteca.INCORPORACION : orden;
        return filtrados.stream().sorted(comparadorDe(ordenEfectivo)).toList();
    }

    /**
     * Empty-state message for the library area: the DESIGN.md copy for an
     * empty catalogue, the no-results copy otherwise.
     */
    public String mensajeVacio(long totalCatalogo) {
        return totalCatalogo <= 0 ? MENSAJE_BIBLIOTECA_VACIA : MENSAJE_SIN_RESULTADOS;
    }

    /**
     * Reading-progress indicator for a card (DESIGN.md §4.2).
     *
     * @return {@code null} when no indicator is shown, {@code -1.0} for an
     *         indeterminate bar while reading (no fake percentage) or
     *         {@code 1.0} when finished
     */
    public static Double progresoLectura(EstadoLectura estado) {
        if (estado == null) {
            return null;
        }
        return switch (estado) {
            case SIN_LEER -> null;
            case EN_LECTURA -> -1.0;
            case LEIDO -> 1.0;
        };
    }

    private Comparator<Libro> comparadorDe(OrdenBiblioteca ordenDe) {
        return switch (ordenDe) {
            case INCORPORACION -> Comparator
                    .comparing(Libro::getFechaIncorporacion)
                    .thenComparing(Libro::getId)
                    .reversed();
            case TITULO -> Comparator
                    .comparing(Libro::getTitulo, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Libro::getId);
            case AUTOR -> Comparator
                    .comparing(Libro::getAutor, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Libro::getId);
            case ULTIMA_LECTURA -> Comparator
                    .comparing(Libro::getFechaUltimaLectura,
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Libro::getId);
        };
    }
}
