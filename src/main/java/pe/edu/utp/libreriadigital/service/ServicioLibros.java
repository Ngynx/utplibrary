package pe.edu.utp.libreriadigital.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.repository.Repositorio;

/**
 * Book catalogue use cases: only administrators modify the catalogue, while
 * any authenticated user may consult it and record their reading state.
 */
public class ServicioLibros {

    private final Repositorio<Libro> libros;

    public ServicioLibros(Repositorio<Libro> libros) {
        this.libros = Objects.requireNonNull(libros, "El repositorio de libros es obligatorio");
    }

    /**
     * Adds a book to the catalogue (administrator only).
     *
     * @throws DatoInvalidoException    when book data fails validation
     * @throws AutenticacionException   when no user is authenticated
     * @throws AutorizacionException    when the user is not an administrator
     * @throws PersistenciaException    when the change cannot be written
     */
    public Libro registrar(Usuario solicitante, String titulo, String autor, String editorial,
                           LocalDate fechaPublicacion, FormatoLibro formato, BigDecimal precio)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        ReglasAcceso.exigirAdministrador(solicitante);
        Libro libro = new Libro(titulo, autor, editorial, fechaPublicacion, formato, precio);
        libros.agregar(libro);
        return libro;
    }

    /**
     * Removes a book from the catalogue (administrator only). Purchase
     * history is unaffected because purchases keep their own snapshot.
     */
    public boolean eliminar(Usuario solicitante, String idLibro)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        ReglasAcceso.exigirAdministrador(solicitante);
        exigirLibro(idLibro);
        return libros.eliminar(idLibro);
    }

    /** @return every catalogue book in insertion order */
    public List<Libro> listar(Usuario solicitante) throws AutenticacionException {
        ReglasAcceso.exigirAutenticado(solicitante);
        return libros.obtenerTodos();
    }

    /**
     * Case-insensitive search across title, author and editorial. A blank
     * query returns the whole catalogue.
     */
    public List<Libro> buscarPorTexto(Usuario solicitante, String texto)
            throws AutenticacionException {
        ReglasAcceso.exigirAutenticado(solicitante);
        String consulta = texto == null ? "" : texto.trim().toLowerCase();
        if (consulta.isEmpty()) {
            return libros.obtenerTodos();
        }
        return libros.obtenerTodos().stream()
                .filter(libro -> contiene(libro.getTitulo(), consulta)
                        || contiene(libro.getAutor(), consulta)
                        || contiene(libro.getEditorial(), consulta))
                .toList();
    }

    /** Persists the favourite flag of a book. */
    public void marcarFavorito(Usuario solicitante, String idLibro, boolean favorito)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Libro libro = exigirLibro(idLibro);
        libro.setFavorito(favorito);
        libros.actualizar(libro);
    }

    /** Persists the reading status of a book. */
    public void setEstadoLectura(Usuario solicitante, String idLibro, EstadoLectura estado)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Libro libro = exigirLibro(idLibro);
        libro.setEstadoLectura(estado);
        libros.actualizar(libro);
    }

    private Libro exigirLibro(String idLibro) {
        return libros.buscarPorId(idLibro)
                .orElseThrow(() -> new DatoInvalidoException(
                        "No existe un libro con el identificador: " + idLibro));
    }

    private boolean contiene(String valor, String consulta) {
        return valor != null && valor.toLowerCase().contains(consulta);
    }
}
