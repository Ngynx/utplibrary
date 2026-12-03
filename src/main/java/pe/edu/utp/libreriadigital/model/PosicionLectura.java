package pe.edu.utp.libreriadigital.model;

import java.time.LocalDate;
import java.util.Objects;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

/**
 * One saved reading position per book, persisted in {@code posiciones.xml}
 * (fase-10 S4). Immutable: every save builds a fresh record that the
 * repository upserts under the book id.
 *
 * <p>The {@code indice} is the section index for EPUB and the page index
 * (0-based) for PDF; {@code desplazamiento} is the scroll fraction 0..1
 * within that section or page (0 unless the content overflows, e.g. a
 * zoomed PDF page).</p>
 */
public final class PosicionLectura implements Identificable {

    private final String id;
    private final int indice;
    private final double desplazamiento;
    private final LocalDate fechaActualizacion;

    /**
     * @param id                 book id (record identifier)
     * @param indice             section/page index, 0-based
     * @param desplazamiento      scroll fraction within the section, 0..1
     * @param fechaActualizacion  when the position was saved
     * @throws DatoInvalidoException when any field is out of range
     */
    public PosicionLectura(String id, int indice, double desplazamiento,
            LocalDate fechaActualizacion) {
        if (id == null || id.isBlank()) {
            throw new DatoInvalidoException("El identificador del libro es obligatorio.");
        }
        if (indice < 0) {
            throw new DatoInvalidoException("El índice de lectura no puede ser negativo.");
        }
        if (Double.isNaN(desplazamiento) || desplazamiento < 0 || desplazamiento > 1) {
            throw new DatoInvalidoException("El desplazamiento debe estar entre 0 y 1.");
        }
        if (fechaActualizacion == null) {
            throw new DatoInvalidoException("La fecha de actualización es obligatoria.");
        }
        this.id = id;
        this.indice = indice;
        this.desplazamiento = desplazamiento;
        this.fechaActualizacion = fechaActualizacion;
    }

    /**
     * Builds today's position for the reader's automatic save.
     *
     * @param id            book id
     * @param indice        current section/page index
     * @param desplazamiento current scroll fraction
     * @return a position stamped with {@link LocalDate#now()}
     */
    public static PosicionLectura para(String id, int indice, double desplazamiento) {
        return new PosicionLectura(id, indice, desplazamiento, LocalDate.now());
    }

    /**
     * Rebuilds the record for the conversor, tolerating missing or invalid
     * optional fields by falling back to the initial reading state; the book
     * id stays mandatory.
     *
     * @param id               stored book id, must not be blank
     * @param indice           raw index text, may be missing or invalid
     * @param desplazamiento   raw scroll text, may be missing or invalid
     * @param fecha            raw date text (ISO), may be missing or invalid
     * @return a valid reading position
     */
    public static PosicionLectura desdeValores(String id, String indice,
            String desplazamiento, String fecha) {
        if (id == null || id.isBlank()) {
            throw new DatoInvalidoException("El identificador del libro es obligatorio.");
        }
        return new PosicionLectura(id, enteroO(indice, 0),
                decimalO(desplazamiento, 0.0), fechaO(fecha));
    }

    private static int enteroO(String texto, int porDefecto) {
        if (texto == null || texto.isBlank()) {
            return porDefecto;
        }
        try {
            int valor = Integer.parseInt(texto.trim());
            return valor < 0 ? porDefecto : valor;
        } catch (NumberFormatException desconocido) {
            return porDefecto;
        }
    }

    private static double decimalO(String texto, double porDefecto) {
        if (texto == null || texto.isBlank()) {
            return porDefecto;
        }
        try {
            double valor = Double.parseDouble(texto.trim());
            if (Double.isNaN(valor) || valor < 0 || valor > 1) {
                return porDefecto;
            }
            return valor;
        } catch (NumberFormatException desconocido) {
            return porDefecto;
        }
    }

    private static LocalDate fechaO(String texto) {
        if (texto == null || texto.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (java.time.format.DateTimeParseException desconocida) {
            return LocalDate.now();
        }
    }

    @Override
    public String getId() {
        return id;
    }

    /** @return 0-based section (EPUB) or page (PDF) index */
    public int getIndice() {
        return indice;
    }

    /** @return scroll fraction within the section, 0..1 */
    public double getDesplazamiento() {
        return desplazamiento;
    }

    /** @return when this position was saved */
    public LocalDate getFechaActualizacion() {
        return fechaActualizacion;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof PosicionLectura otra)) {
            return false;
        }
        return indice == otra.indice
                && Double.compare(desplazamiento, otra.desplazamiento) == 0
                && id.equals(otra.id)
                && fechaActualizacion.equals(otra.fechaActualizacion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, indice, desplazamiento, fechaActualizacion);
    }

    @Override
    public String toString() {
        return "PosicionLectura{id='" + id + "', indice=" + indice
                + ", desplazamiento=" + desplazamiento
                + ", fechaActualizacion=" + fechaActualizacion + "}";
    }
}
