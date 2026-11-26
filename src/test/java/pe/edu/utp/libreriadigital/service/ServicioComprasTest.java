package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.CompraConversor;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

class ServicioComprasTest {

    @TempDir
    Path directorio;

    private Path archivoCompras;
    private Cliente ana;
    private Cliente luis;
    private Administrador carlos;
    private Libro cleanCode;
    private ServicioCompras servicio;

    @BeforeEach
    void configurar() throws Exception {
        archivoCompras = directorio.resolve("compras.xml");
        RepositorioXml<Compra> compras =
                new RepositorioXml<>(archivoCompras, new CompraConversor());
        RepositorioXml<Libro> libros =
                new RepositorioXml<>(directorio.resolve("libros.xml"), new LibroConversor());

        ana = new Cliente("11111111", "Ana Torres", "987654321");
        luis = new Cliente("22222222", "Luis Pérez", "987654322");
        carlos = new Administrador("33333333", "Carlos Ruiz", "987654323");

        compras.agregar(new Compra("compra-ana", ana.getId(),
                LocalDateTime.of(2026, 2, 1, 10, 0),
                List.of(new ItemCompra("libro-1", "Clean Code", new BigDecimal("30.00"), 1))));
        compras.agregar(new Compra("compra-luis", luis.getId(),
                LocalDateTime.of(2026, 2, 2, 11, 0),
                List.of(new ItemCompra("libro-2", "Refactoring", new BigDecimal("25.50"), 1))));

        cleanCode = new Libro("Clean Code", "Robert C. Martin", "Prentice Hall",
                null, FormatoLibro.EPUB, new BigDecimal("30.00"));
        libros.agregar(cleanCode);

        servicio = new ServicioCompras(compras, libros);
    }

    @Test
    @DisplayName("El administrador consulta todas las compras del sistema")
    void administradorConsultaTodas() throws Exception {
        assertEquals(2, servicio.consultarCompras(carlos).size());
    }

    @Test
    @DisplayName("El cliente solo consulta sus propias compras")
    void clienteConsultaSoloLasSuyas() throws Exception {
        List<Compra> compras = servicio.consultarCompras(ana);

        assertEquals(1, compras.size());
        assertEquals("compra-ana", compras.get(0).getId());
        assertEquals(ana.getId(), compras.get(0).getIdCliente());
    }

    @Test
    @DisplayName("El cliente no puede abrir la compra de otro cliente")
    void clienteNoVeCompraAjena() {
        assertThrows(AutorizacionException.class,
                () -> servicio.buscarCompraPara(ana, "compra-luis"));
    }

    @Test
    @DisplayName("El administrador puede abrir cualquier compra")
    void administradorVeCualquiera() throws Exception {
        assertTrue(servicio.buscarCompraPara(carlos, "compra-luis").isPresent());
        assertTrue(servicio.buscarCompraPara(carlos, "compra-ana").isPresent());
    }

    @Test
    @DisplayName("Sin usuario autenticado no se consultan compras")
    void rechazaUsuarioNulo() {
        assertThrows(AutenticacionException.class, () -> servicio.consultarCompras(null));
        assertThrows(AutenticacionException.class, () -> servicio.buscarCompraPara(null, "compra-ana"));
    }

    @Test
    @DisplayName("Una compra inexistente devuelve vacío, no error de autorización")
    void compraInexistenteDevuelveVacio() throws Exception {
        assertTrue(servicio.buscarCompraPara(ana, "no-existe").isEmpty());
    }

    @Test
    @DisplayName("Registrar compra usa el precio actual del catálogo y persiste")
    void registrarCompraConSnapshot() throws Exception {
        Compra compra = servicio.registrarCompra(ana,
                List.of(new ItemSolicitud(cleanCode.getId(), 2)));

        assertEquals(ana.getId(), compra.getIdCliente());
        assertEquals("Clean Code", compra.getItems().get(0).getTitulo());
        assertEquals(new BigDecimal("30.00"), compra.getItems().get(0).getPrecioUnitario());
        assertEquals(new BigDecimal("60.00"), compra.getSubtotal());
        assertEquals(new BigDecimal("70.80"), compra.getTotal());

        assertTrue(new RepositorioXml<>(archivoCompras, new CompraConversor())
                .buscarPorId(compra.getId()).isPresent());
        assertTrue(servicio.consultarCompras(ana).stream()
                .anyMatch(c -> c.getId().equals(compra.getId())));
    }

    @Test
    @DisplayName("Una compra debe contener al menos un libro")
    void rechazaCompraVacia() {
        assertThrows(DatoInvalidoException.class,
                () -> servicio.registrarCompra(ana, List.of()));
        assertThrows(DatoInvalidoException.class,
                () -> servicio.registrarCompra(ana, null));
    }

    @Test
    @DisplayName("No se puede comprar un libro que no existe")
    void rechazaLibroInexistente() {
        assertThrows(DatoInvalidoException.class,
                () -> servicio.registrarCompra(ana, List.of(new ItemSolicitud("no-existe", 1))));
    }

    @Test
    @DisplayName("No se puede comprar sin sesión")
    void rechazaSesionNula() {
        assertThrows(AutenticacionException.class,
                () -> servicio.registrarCompra(null,
                        List.of(new ItemSolicitud(cleanCode.getId(), 1))));
    }
}
