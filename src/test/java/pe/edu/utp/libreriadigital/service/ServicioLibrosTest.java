package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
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
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

class ServicioLibrosTest {

    @TempDir
    Path directorio;

    private Path archivo;
    private Administrador carlos;
    private Cliente ana;
    private ServicioLibros servicio;

    @BeforeEach
    void configurar() throws Exception {
        archivo = directorio.resolve("libros.xml");
        servicio = new ServicioLibros(new RepositorioXml<>(archivo, new LibroConversor()));
        carlos = new Administrador("87654321", "Carlos Ruiz", "912345678");
        ana = new Cliente("12345678", "Ana Torres", "987654321");
    }

    private Libro registrar(Libro libro) throws Exception {
        return servicio.registrar(carlos, libro.getTitulo(), libro.getAutor(), libro.getEditorial(),
                libro.getFechaPublicacion(), libro.getFormato(), libro.getPrecio());
    }

    private Libro ejemplo() {
        return new Libro("Clean Code", "Robert C. Martin", "Prentice Hall",
                LocalDate.of(2008, 8, 1), FormatoLibro.EPUB, new BigDecimal("19.90"));
    }

    @Test
    @DisplayName("El administrador registra un libro y este sobrevive a recarga")
    void adminRegistraYPersiste() throws Exception {
        Libro libro = registrar(ejemplo());

        assertEquals(new BigDecimal("19.90"), libro.getPrecio());
        assertTrue(new RepositorioXml<>(archivo, new LibroConversor())
                .buscarPorId(libro.getId()).isPresent());
    }

    @Test
    @DisplayName("Un cliente no puede modificar el catálogo")
    void clienteNoModificaCatalogo() {
        assertThrows(AutenticacionException.class, () -> servicio.registrar(null, "T", "A", "E",
                null, FormatoLibro.PDF, BigDecimal.ONE));
        assertThrows(AutorizacionException.class,
                () -> servicio.registrar(ana, "T", "A", "E", null, FormatoLibro.PDF, BigDecimal.ONE));
    }

    @Test
    @DisplayName("Solo el administrador elimina libros")
    void soloAdminElimina() throws Exception {
        Libro libro = registrar(ejemplo());

        assertThrows(AutorizacionException.class, () -> servicio.eliminar(ana, libro.getId()));
        assertTrue(servicio.eliminar(carlos, libro.getId()));
        assertTrue(servicio.listar(ana).isEmpty());
    }

    @Test
    @DisplayName("La búsqueda cubre título, autor e editorial sin distinguir mayúsculas")
    void buscaPorTexto() throws Exception {
        registrar(ejemplo());
        registrar(new Libro("Refactoring", "Martin Fowler", "Addison Wesley",
                null, FormatoLibro.PDF, new BigDecimal("25.50")));

        assertEquals(1, servicio.buscarPorTexto(ana, "clean").size());
        assertEquals(1, servicio.buscarPorTexto(ana, "FOWLER").size());
        assertEquals(1, servicio.buscarPorTexto(ana, "addison").size());
        assertEquals(2, servicio.buscarPorTexto(ana, "").size());
        assertTrue(servicio.buscarPorTexto(ana, "inexistente").isEmpty());
    }

    @Test
    @DisplayName("Marcar favorito y estado de lectura se persisten en disco")
    void cambiosDeEstadoSePersisten() throws Exception {
        Libro libro = registrar(ejemplo());

        servicio.marcarFavorito(ana, libro.getId(), true);
        servicio.setEstadoLectura(ana, libro.getId(), EstadoLectura.LEIDO);

        Libro recargado = new RepositorioXml<>(archivo, new LibroConversor())
                .buscarPorId(libro.getId()).orElseThrow();
        assertTrue(recargado.isFavorito());
        assertEquals(EstadoLectura.LEIDO, recargado.getEstadoLectura());
    }

    @Test
    @DisplayName("Operar sobre un libro inexistente es error de datos")
    void libroInexistente() {
        assertThrows(DatoInvalidoException.class,
                () -> servicio.marcarFavorito(ana, "no-existe", true));
        assertThrows(DatoInvalidoException.class, () -> servicio.eliminar(carlos, "no-existe"));
    }

    @Test
    @DisplayName("Las consultas exigen usuario autenticado")
    void consultasExigenSesion() {
        assertThrows(AutenticacionException.class, () -> servicio.listar(null));
        assertThrows(AutenticacionException.class, () -> servicio.buscarPorTexto(null, "x"));
    }

    @Test
    @DisplayName("listar respeta el orden de registro")
    void listarOrdenado() throws Exception {
        registrar(ejemplo());
        registrar(new Libro("Refactoring", "Martin Fowler", "Addison Wesley",
                null, FormatoLibro.PDF, new BigDecimal("25.50")));

        List<Libro> todos = servicio.listar(ana);
        assertEquals(2, todos.size());
        assertEquals("Clean Code", todos.get(0).getTitulo());
    }
}
