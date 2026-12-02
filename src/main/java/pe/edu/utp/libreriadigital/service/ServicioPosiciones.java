package pe.edu.utp.libreriadigital.service;

import java.util.Objects;
import java.util.Optional;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.PosicionLectura;
import pe.edu.utp.libreriadigital.repository.Repositorio;

/**
 * Reading-position store (fase-10 S4): one position per book, upserted on
 * every save. Knows nothing about the reader UI; the reader builds indices
 * and scroll fractions, this service validates and persists them.
 */
public class ServicioPosiciones {

    private final Repositorio<PosicionLectura> posiciones;

    /**
     * @param posiciones repository backed by {@code posiciones.xml}
     */
    public ServicioPosiciones(Repositorio<PosicionLectura> posiciones) {
        this.posiciones = Objects.requireNonNull(posiciones,
                "El repositorio de posiciones es obligatorio");
    }

    /**
     * @param libroId book to look up
     * @return the saved position, or empty when the book was never opened
     * @throws DatoInvalidoException when the book id is blank
     */
    public Optional<PosicionLectura> obtener(String libroId) {
        exigirLibro(libroId);
        return posiciones.buscarPorId(libroId);
    }

    /**
     * Saves (or replaces) the position for a book, stamped with today's date.
     *
     * @param libroId         book being read
     * @param indice          current section/page index, 0-based
     * @param desplazamiento   current scroll fraction, 0..1
     * @return the persisted position
     * @throws DatoInvalidoException   when a field is out of range
     * @throws PersistenciaException when the XML write fails
     */
    public PosicionLectura guardar(String libroId, int indice, double desplazamiento)
            throws PersistenciaException {
        PosicionLectura nueva = PosicionLectura.para(libroId, indice, desplazamiento);
        if (posiciones.buscarPorId(nueva.getId()).isPresent()) {
            posiciones.actualizar(nueva);
        } else {
            posiciones.agregar(nueva);
        }
        return nueva;
    }

    /** @return how many books have a saved position (diagnostics/tests) */
    public int contar() {
        return posiciones.obtenerTodos().size();
    }

    private static void exigirLibro(String libroId) {
        if (libroId == null || libroId.isBlank()) {
            throw new DatoInvalidoException("El identificador del libro es obligatorio.");
        }
    }
}
