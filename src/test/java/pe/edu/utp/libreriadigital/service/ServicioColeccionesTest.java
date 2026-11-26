package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.ColeccionConversor;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

class ServicioColeccionesTest {

    @TempDir
    Path directorio;

    private Path archivoColecciones;
    private RepositorioXml<Coleccion> colecciones;
    private ServicioColecciones servicio;
    private Cliente ana;
    private Cliente luis;
    private Administrador carlos;
    private Libro libro;

    @BeforeEach
    void configurar() throws Exception {
        archivoColecciones = directorio.resolve("colecciones.xml");
        colecciones = new RepositorioXml<>(archivoColecciones, new ColeccionConversor());
        RepositorioXml<Libro> libros = new RepositorioXml<>(
                directorio.resolve("libros.xml"), new LibroConversor());
        servicio = new ServicioColecciones(colecciones, libros);

        ana = new Cliente("11111111", "Ana Torres", "987654321");
        luis = new Cliente("22222222", "Luis Pérez", "987654322");
        carlos = new Administrador("33333333", "Carlos Ruiz", "987654323");

        libro = new Libro("Clean Code", "Robert C. Martin", "Prentice Hall",
                null, FormatoLibro.EPUB, new BigDecimal("19.90"));
        libros.agregar(libro);
    }

    @Test
    @DisplayName("Crea una colección a nombre del usuario y persiste")
    void crearColeccion() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Ciencia ficción");

        assertEquals(ana.getId(), coleccion.getIdPropietario());
        Coleccion recargada = new RepositorioXml<>(archivoColecciones, new ColeccionConversor())
                .buscarPorId(coleccion.getId()).orElseThrow();
        assertEquals("Ciencia ficción", recargada.getNombre());
    }

    @Test
    @DisplayName("Sin sesión no se crean colecciones")
    void crearSinSesion() {
        assertThrows(AutenticacionException.class, () -> servicio.crear(null, "Lecturas"));
    }

    @Test
    @DisplayName("Agrega y quita libros existentes, con persistencia")
    void agregarYQuitarLibros() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Lecturas");

        servicio.agregarLibro(ana, coleccion.getId(), libro.getId());

        Coleccion recargada = new RepositorioXml<>(archivoColecciones, new ColeccionConversor())
                .buscarPorId(coleccion.getId()).orElseThrow();
        assertEquals(List.of(libro.getId()), recargada.getIdsLibros());

        servicio.quitarLibro(ana, coleccion.getId(), libro.getId());
        assertTrue(servicio.buscarPara(ana, coleccion.getId()).orElseThrow()
                .getIdsLibros().isEmpty());
    }

    @Test
    @DisplayName("Un libro inexistente no puede agregarse")
    void libroInexistente() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Lecturas");

        assertThrows(DatoInvalidoException.class,
                () -> servicio.agregarLibro(ana, coleccion.getId(), "no-existe"));
    }

    @Test
    @DisplayName("Un cliente no toca la colección de otro cliente")
    void coleccionAjena() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Privada");

        assertThrows(AutorizacionException.class,
                () -> servicio.agregarLibro(luis, coleccion.getId(), libro.getId()));
        assertThrows(AutorizacionException.class,
                () -> servicio.renombrar(luis, coleccion.getId(), "Hackeada"));
        assertThrows(AutorizacionException.class,
                () -> servicio.eliminar(luis, coleccion.getId()));
    }

    @Test
    @DisplayName("El administrador gestiona cualquier colección")
    void adminGestionaCualquiera() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Lecturas");

        servicio.renombrar(carlos, coleccion.getId(), "Lecturas 2026");
        servicio.agregarLibro(carlos, coleccion.getId(), libro.getId());

        Coleccion guardada = servicio.buscarPara(carlos, coleccion.getId()).orElseThrow();
        assertEquals("Lecturas 2026", guardada.getNombre());
        assertEquals(1, guardada.getIdsLibros().size());
    }

    @Test
    @DisplayName("listar devuelve las propias según rol")
    void listarSegunRol() throws Exception {
        servicio.crear(ana, "De Ana");
        servicio.crear(luis, "De Luis");

        assertEquals(1, servicio.listar(ana).size());
        assertEquals(2, servicio.listar(carlos).size());
        assertThrows(AutenticacionException.class, () -> servicio.listar(null));
    }

    @Test
    @DisplayName("El propietario elimina su colección y deja de existir en disco")
    void eliminarPropia() throws Exception {
        Coleccion coleccion = servicio.crear(ana, "Temporal");

        assertTrue(servicio.eliminar(ana, coleccion.getId()));
        assertFalse(servicio.buscarPara(ana, coleccion.getId()).isPresent());
        assertTrue(new RepositorioXml<>(archivoColecciones, new ColeccionConversor())
                .buscarPorId(coleccion.getId()).isEmpty());
    }
}
