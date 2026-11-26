package pe.edu.utp.libreriadigital.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;

class RepositorioXmlTest {

    @TempDir
    Path directorio;

    private Path archivo;
    private RepositorioXml<Libro> repositorio;

    @BeforeEach
    void configurar() throws PersistenciaException {
        archivo = directorio.resolve("libros.xml");
        repositorio = new RepositorioXml<>(archivo, new LibroConversor());
    }

    private Libro libro(String id) {
        return new Libro(id, "Titulo " + id, "Autor", "Editorial",
                LocalDate.of(2024, 1, 1), FormatoLibro.EPUB, new BigDecimal("19.90"));
    }

    @Test
    @DisplayName("Un archivo inexistente inicia vacío y sin errores")
    void archivoInexistenteIniciaVacio() {
        assertTrue(repositorio.obtenerTodos().isEmpty());
        assertTrue(repositorio.buscarPorId("ninguno").isEmpty());
    }

    @Test
    @DisplayName("Al agregar, el dato sobrevive a una recarga desde disco")
    void agregaYRecarga() throws Exception {
        Libro libro = libro("l-1");

        repositorio.agregar(libro);

        RepositorioXml<Libro> recargado = new RepositorioXml<>(archivo, new LibroConversor());
        Libro persistido = recargado.buscarPorId("l-1").orElseThrow();
        assertEquals("Titulo l-1", persistido.getTitulo());
        assertEquals(new BigDecimal("19.90"), persistido.getPrecio());
        assertEquals(2, persistido.getPrecio().scale());
        assertEquals(LocalDate.of(2024, 1, 1), persistido.getFechaPublicacion());
    }

    @Test
    @DisplayName("Rechaza identificadores duplicados sin tocar el archivo")
    void rechazaIdDuplicado() throws Exception {
        repositorio.agregar(libro("l-1"));
        String contenidoPrevio = Files.readString(archivo);

        assertThrows(DatoInvalidoException.class, () -> repositorio.agregar(libro("l-1")));

        assertEquals(contenidoPrevio, Files.readString(archivo));
        assertEquals(1, repositorio.obtenerTodos().size());
    }

    @Test
    @DisplayName("Eliminar actualiza memoria y disco")
    void eliminaYPersiste() throws Exception {
        repositorio.agregar(libro("l-1"));

        assertTrue(repositorio.eliminar("l-1"));
        assertFalse(repositorio.eliminar("l-1"));
        assertTrue(repositorio.obtenerTodos().isEmpty());
        assertTrue(new RepositorioXml<>(archivo, new LibroConversor()).obtenerTodos().isEmpty());
    }

    @Test
    @DisplayName("Un archivo corrupto lanza PersistenciaException al abrir")
    void archivoCorruptoFalla() throws Exception {
        Files.writeString(archivo, "<libros><libro");

        assertThrows(PersistenciaException.class,
                () -> new RepositorioXml<>(archivo, new LibroConversor()));
    }

    @Test
    @DisplayName("Un archivo con otra raíz lanza PersistenciaException")
    void raizIncorrectaFalla() throws Exception {
        Files.writeString(archivo, "<usuarios/>");

        assertThrows(PersistenciaException.class,
                () -> new RepositorioXml<>(archivo, new LibroConversor()));
    }

    @Test
    @DisplayName("buscarPorId devuelve vacío cuando el id no existe")
    void buscarIdInexistente() {
        assertTrue(repositorio.buscarPorId("faltante").isEmpty());
    }

    @Test
    @DisplayName("Actualizar reemplaza la entidad y persiste el cambio")
    void actualizarPersiste() throws Exception {
        repositorio.agregar(libro("l-1"));

        Libro modificado = libro("l-1");
        modificado.setTitulo("Titulo actualizado");
        modificado.setFavorito(true);
        repositorio.actualizar(modificado);

        Libro recargado = new RepositorioXml<>(archivo, new LibroConversor())
                .buscarPorId("l-1").orElseThrow();
        assertEquals("Titulo actualizado", recargado.getTitulo());
        assertTrue(recargado.isFavorito());
        assertEquals(1, repositorio.obtenerTodos().size());
    }

    @Test
    @DisplayName("Actualizar un id inexistente es error de datos y no toca el archivo")
    void actualizarIdInexistente() throws Exception {
        repositorio.agregar(libro("l-1"));
        String contenidoPrevio = Files.readString(archivo);

        assertThrows(DatoInvalidoException.class,
                () -> repositorio.actualizar(libro("otro-id")));

        assertEquals(contenidoPrevio, Files.readString(archivo));
    }

    @Test
    @DisplayName("obtenerTodos respeta el orden de inserción")
    void respetaOrdenDeInsercion() throws Exception {
        repositorio.agregar(libro("l-1"));
        repositorio.agregar(libro("l-2"));
        repositorio.agregar(libro("l-3"));

        List<Libro> todos = repositorio.obtenerTodos();
        assertEquals(3, todos.size());
        assertEquals("l-1", todos.get(0).getId());
        assertEquals("l-3", todos.get(2).getId());
    }
}
