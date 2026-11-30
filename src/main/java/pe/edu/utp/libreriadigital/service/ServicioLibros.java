package pe.edu.utp.libreriadigital.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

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

    /** Subdirectory of the data directory that holds imported book files. */
    private static final String CARPETA_LIBROS = "libros";

    private final Repositorio<Libro> libros;
    private final Path directorioDatos;

    public ServicioLibros(Repositorio<Libro> libros, Path directorioDatos) {
        this.libros = Objects.requireNonNull(libros, "El repositorio de libros es obligatorio");
        this.directorioDatos = Objects.requireNonNull(directorioDatos,
                "El directorio de datos es obligatorio");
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
     * Imports a book file from disk (administrator only): the EPUB/PDF
     * extension decides the format, the file is copied into the data
     * directory and the entry stores a path relative to that directory. When
     * registration fails, the copy is removed so no orphan file is left.
     */
    public Libro registrarImportado(Usuario solicitante, Path archivoOrigen, String titulo,
            String autor, String editorial, LocalDate fechaPublicacion, BigDecimal precio,
            String descripcion)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        ReglasAcceso.exigirAdministrador(solicitante);
        FormatoLibro formato = formatoDesdeExtension(archivoOrigen);
        Libro libro = new Libro(titulo, autor, editorial, fechaPublicacion, formato, precio);
        libro.setDescripcion(descripcion == null ? "" : descripcion);
        Path destino = copiarArchivo(archivoOrigen);
        libro.setRutaArchivo(directorioDatos.relativize(destino)
                .toString().replace('\\', '/'));
        try {
            libros.agregar(libro);
        } catch (DatoInvalidoException | PersistenciaException fallo) {
            try {
                Files.deleteIfExists(destino);
            } catch (IOException limpieza) {
                // Best-effort cleanup: the registration failure is the real error.
            }
            throw fallo;
        }
        return libro;
    }

    private FormatoLibro formatoDesdeExtension(Path archivoOrigen) {
        String nombre = archivoOrigen.getFileName().toString().toLowerCase(Locale.ROOT);
        if (nombre.endsWith(".epub")) {
            return FormatoLibro.EPUB;
        }
        if (nombre.endsWith(".pdf")) {
            return FormatoLibro.PDF;
        }
        throw new DatoInvalidoException("Formato no admitido: "
                + archivoOrigen.getFileName() + ". Formatos previstos: EPUB y PDF.");
    }

    private Path copiarArchivo(Path archivoOrigen) throws PersistenciaException {
        try {
            Path carpeta = directorioDatos.resolve(CARPETA_LIBROS);
            Files.createDirectories(carpeta);
            String nombreUnico = UUID.randomUUID().toString().substring(0, 8)
                    + "-" + archivoOrigen.getFileName();
            Path destino = carpeta.resolve(nombreUnico);
            Files.copy(archivoOrigen, destino);
            return destino;
        } catch (IOException fallo) {
            throw new PersistenciaException(
                    "No se pudo copiar el archivo del libro: " + fallo.getMessage(), fallo);
        }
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

    /**
     * Records a reader opening: stamps the latest-read date and moves a
     * never-read book into {@code EN_LECTURA} without downgrading a book
     * that was already finished.
     */
    public void registrarAperturaLectura(Usuario solicitante, String idLibro)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Libro libro = exigirLibro(idLibro);
        libro.setFechaUltimaLectura(LocalDate.now());
        if (libro.getEstadoLectura() == EstadoLectura.SIN_LEER) {
            libro.setEstadoLectura(EstadoLectura.EN_LECTURA);
        }
        libros.actualizar(libro);
    }

    /** Marks the book as read and stamps the latest-read date. */
    public void marcarLeido(Usuario solicitante, String idLibro)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Libro libro = exigirLibro(idLibro);
        libro.setEstadoLectura(EstadoLectura.LEIDO);
        libro.setFechaUltimaLectura(LocalDate.now());
        libros.actualizar(libro);
    }

    /**
     * Returns the book to unread; the latest-read date is kept as historical
     * data for the "Última lectura" order.
     */
    public void marcarSinLeido(Usuario solicitante, String idLibro)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Libro libro = exigirLibro(idLibro);
        libro.setEstadoLectura(EstadoLectura.SIN_LEER);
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
