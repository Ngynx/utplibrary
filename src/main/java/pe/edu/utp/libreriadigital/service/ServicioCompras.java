package pe.edu.utp.libreriadigital.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.repository.Repositorio;

/**
 * Purchase use cases with role-based authorization.
 *
 * <ul>
 *   <li>Administrators read every purchase.</li>
 *   <li>Customers read only their own purchases.</li>
 *   <li>Any authenticated user registers purchases at current catalogue
 *       prices, which become an immutable snapshot.</li>
 * </ul>
 */
public class ServicioCompras {

    private final Repositorio<Compra> compras;
    private final Repositorio<Libro> libros;

    public ServicioCompras(Repositorio<Compra> compras, Repositorio<Libro> libros) {
        this.compras = Objects.requireNonNull(compras, "El repositorio de compras es obligatorio");
        this.libros = Objects.requireNonNull(libros, "El repositorio de libros es obligatorio");
    }

    /**
     * Lists the purchases the given user is allowed to see.
     *
     * @throws AutenticacionException when no authenticated user is provided
     */
    public List<Compra> consultarCompras(Usuario solicitante) throws AutenticacionException {
        ReglasAcceso.exigirAutenticado(solicitante);

        if (solicitante.getRol() == RolUsuario.ADMINISTRADOR) {
            return compras.obtenerTodos();
        }
        String idPropio = solicitante.getId();
        return compras.obtenerTodos().stream()
                .filter(compra -> compra.getIdCliente().equals(idPropio))
                .toList();
    }

    /**
     * Reads a single purchase.
     *
     * @return the purchase when it exists and the user may read it
     * @throws AutenticacionException when no authenticated user is provided
     * @throws AutorizacionException  when a customer tries to read another
     *         customer's purchase
     */
    public Optional<Compra> buscarCompraPara(Usuario solicitante, String idCompra)
            throws AutenticacionException, AutorizacionException {
        ReglasAcceso.exigirAutenticado(solicitante);

        Optional<Compra> compra = compras.buscarPorId(idCompra);
        if (compra.isEmpty()) {
            return Optional.empty();
        }

        boolean esPropia = compra.get().getIdCliente().equals(solicitante.getId());
        if (solicitante.getRol() != RolUsuario.ADMINISTRADOR && !esPropia) {
            throw new AutorizacionException("No tiene permiso para consultar esta compra.");
        }
        return compra;
    }

    /**
     * Registers a purchase for the authenticated user.
     *
     * <p>Titles and unit prices are copied from the current catalogue, so the
     * resulting history is immune to later catalogue changes.</p>
     *
     * @throws AutenticacionException   when no authenticated user is provided
     * @throws DatoInvalidoException    when the list is empty or a book does
     *                                  not exist
     * @throws PersistenciaException    when the purchase cannot be written
     */
    public Compra registrarCompra(Usuario solicitante, List<ItemSolicitud> solicitudes)
            throws AutenticacionException, PersistenciaException {
        ReglasAcceso.exigirAutenticado(solicitante);
        if (solicitudes == null || solicitudes.isEmpty()) {
            throw new DatoInvalidoException("Una compra debe contener al menos un libro.");
        }

        List<ItemCompra> items = new ArrayList<>();
        for (ItemSolicitud solicitud : solicitudes) {
            Libro libro = libros.buscarPorId(solicitud.idLibro())
                    .orElseThrow(() -> new DatoInvalidoException(
                            "No existe un libro con el identificador: " + solicitud.idLibro()));
            items.add(ItemCompra.desdeLibro(libro, solicitud.cantidad()));
        }

        Compra compra = new Compra(solicitante.getId(), items);
        compras.agregar(compra);
        return compra;
    }
}
