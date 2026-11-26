package pe.edu.utp.libreriadigital.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.repository.Repositorio;

/**
 * Collection use cases with ownership rules: customers manage only their own
 * collections, administrators manage every collection.
 */
public class ServicioColecciones {

    private final Repositorio<Coleccion> colecciones;
    private final Repositorio<pe.edu.utp.libreriadigital.model.Libro> libros;

    public ServicioColecciones(Repositorio<Coleccion> colecciones,
                               Repositorio<pe.edu.utp.libreriadigital.model.Libro> libros) {
        this.colecciones = Objects.requireNonNull(colecciones,
                "El repositorio de colecciones es obligatorio");
        this.libros = Objects.requireNonNull(libros, "El repositorio de libros es obligatorio");
    }

    /** Creates a collection owned by the authenticated user. */
    public Coleccion crear(Usuario solicitante, String nombre)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Coleccion coleccion = new Coleccion(nombre, solicitante.getId());
        colecciones.agregar(coleccion);
        return coleccion;
    }

    /** Adds an existing book to a collection the user may manage. */
    public void agregarLibro(Usuario solicitante, String idColeccion, String idLibro)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        Coleccion coleccion = exigirAcceso(solicitante, idColeccion);
        exigirLibro(idLibro);
        if (coleccion.agregarLibro(idLibro)) {
            colecciones.actualizar(coleccion);
        }
    }

    /** Removes a book from a collection the user may manage. */
    public void quitarLibro(Usuario solicitante, String idColeccion, String idLibro)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        Coleccion coleccion = exigirAcceso(solicitante, idColeccion);
        if (coleccion.quitarLibro(idLibro)) {
            colecciones.actualizar(coleccion);
        }
    }

    /** Renames a collection the user may manage. */
    public void renombrar(Usuario solicitante, String idColeccion, String nuevoNombre)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        Coleccion coleccion = exigirAcceso(solicitante, idColeccion);
        coleccion.setNombre(nuevoNombre);
        colecciones.actualizar(coleccion);
    }

    /** Deletes a collection the user may manage. */
    public boolean eliminar(Usuario solicitante, String idColeccion)
            throws AutenticacionException, AutorizacionException, PersistenciaException {
        exigirAcceso(solicitante, idColeccion);
        return colecciones.eliminar(idColeccion);
    }

    /** Collections the user may see: their own, or all of them for admins. */
    public List<Coleccion> listar(Usuario solicitante) throws AutenticacionException {
        ReglasAcceso.exigirAutenticado(solicitante);
        if (solicitante.getRol() == RolUsuario.ADMINISTRADOR) {
            return colecciones.obtenerTodos();
        }
        String idPropio = solicitante.getId();
        return colecciones.obtenerTodos().stream()
                .filter(coleccion -> coleccion.getIdPropietario().equals(idPropio))
                .toList();
    }

    /**
     * Reads a collection the user may access.
     *
     * @return the collection, or empty when it does not exist
     * @throws AutorizacionException when the user may not access it
     */
    public Optional<Coleccion> buscarPara(Usuario solicitante, String idColeccion)
            throws AutenticacionException, AutorizacionException {
        ReglasAcceso.exigirAutenticado(solicitante);
        Optional<Coleccion> coleccion = colecciones.buscarPorId(idColeccion);
        if (coleccion.isEmpty()) {
            return Optional.empty();
        }
        ReglasAcceso.exigirPropietarioOAdministrador(solicitante, coleccion.get().getIdPropietario());
        return coleccion;
    }

    private Coleccion exigirAcceso(Usuario solicitante, String idColeccion)
            throws AutenticacionException, AutorizacionException {
        Coleccion coleccion = colecciones.buscarPorId(idColeccion)
                .orElseThrow(() -> new DatoInvalidoException(
                        "No existe una colección con el identificador: " + idColeccion));
        ReglasAcceso.exigirPropietarioOAdministrador(solicitante, coleccion.getIdPropietario());
        return coleccion;
    }

    private void exigirLibro(String idLibro) {
        if (libros.buscarPorId(idLibro).isEmpty()) {
            throw new DatoInvalidoException(
                    "No existe un libro con el identificador: " + idLibro);
        }
    }
}
