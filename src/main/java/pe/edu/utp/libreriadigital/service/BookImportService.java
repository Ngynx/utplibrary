package pe.edu.utp.libreriadigital.service;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.ExternalBook;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.repository.Repositorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Persists a Europeana result as a catalogue-only {@link Libro} (fase 11, S4):
 * administrator-gated, duplicate-checked by external provenance, no file path.
 * The final metadata (title, author, editorial, price, format…) comes from the
 * administrator-confirmed import form, never invented by this service.
 */
public final class BookImportService {

    /** Provenance prefix stored in {@link Libro#getOrigenExterno()}. */
    public static final String PREFIJO_PROCEDENCIA = "europeana:";

    private final Repositorio<Libro> libros;

    public BookImportService(Repositorio<Libro> libros) {
        this.libros = Objects.requireNonNull(libros, "libros");
    }

    /**
     * Imports one Europeana record after duplicate and validation checks.
     *
     * @param solicitante authenticated user; must be an administrator
     * @param registro    external record providing the stable {@code externalId}
     * @param titulo      confirmed title (from the import form)
     * @param autor       confirmed author (from the import form)
     * @param editorial   confirmed editorial
     * @param fechaPublicacion confirmed publication date, may be {@code null}
     * @param precio      confirmed price, must not be negative
     * @param descripcion confirmed description
     * @param formato     confirmed format (no file exists to derive it from)
     * @return the persisted book with provenance set
     * @throws DatoInvalidoException      on invalid metadata or duplicate
     * @throws AutenticacionException     when no user is authenticated
     * @throws AutorizacionException      when the user is not an administrator
     * @throws PersistenciaException      when the catalogue cannot be written
     */
    public Libro importarDesdeEuropeana(Usuario solicitante, ExternalBook registro,
            String titulo, String autor, String editorial, LocalDate fechaPublicacion,
            BigDecimal precio, String descripcion, FormatoLibro formato)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        ReglasAcceso.exigirAdministrador(solicitante);
        String procedencia = PREFIJO_PROCEDENCIA + registro.externalId();
        boolean duplicado = libros.obtenerTodos().stream()
                .anyMatch(existente -> procedencia.equals(existente.getOrigenExterno()));
        if (duplicado) {
            throw new DatoInvalidoException(
                    "Este libro ya está en la biblioteca (importado desde Europeana).");
        }
        Libro libro = new Libro(titulo, autor, editorial, fechaPublicacion, formato, precio);
        libro.setDescripcion(descripcion == null ? "" : descripcion);
        libro.setOrigenExterno(procedencia);
        libros.agregar(libro);
        return libro;
    }
}
