package pe.edu.utp.libreriadigital.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.CompraConversor;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;

/**
 * Verifies the AGENTS.md rule: deleting a book must not affect the purchase
 * history.
 */
class RequisitosPersistenciaTest {

    @TempDir
    Path directorio;

    @Test
    @DisplayName("La eliminación de libros no afecta el historial de compras")
    void eliminarLibroNoAfectaHistorial() throws Exception {
        Path archivoLibros = directorio.resolve("libros.xml");
        Path archivoCompras = directorio.resolve("compras.xml");

        RepositorioXml<Libro> libros = new RepositorioXml<>(archivoLibros, new LibroConversor());
        RepositorioXml<Compra> compras = new RepositorioXml<>(archivoCompras, new CompraConversor());

        Libro libro = new Libro("libro-001", "Clean Code", "Robert C. Martin", "Prentice Hall",
                LocalDate.of(2008, 8, 1), FormatoLibro.EPUB, new BigDecimal("30.00"));
        libros.agregar(libro);
        compras.agregar(new Compra("compra-001", "cliente-001",
                java.time.LocalDateTime.of(2026, 3, 15, 14, 45),
                List.of(ItemCompra.desdeLibro(libro, 1))));

        libros.eliminar(libro.getId());

        RepositorioXml<Libro> librosRecargados = new RepositorioXml<>(archivoLibros, new LibroConversor());
        RepositorioXml<Compra> comprasRecargadas = new RepositorioXml<>(archivoCompras, new CompraConversor());

        assertTrue(librosRecargados.obtenerTodos().isEmpty());

        Compra historica = comprasRecargadas.buscarPorId("compra-001").orElseThrow();
        ItemCompra item = historica.getItems().get(0);
        assertEquals("Clean Code", item.getTitulo());
        assertEquals(new BigDecimal("30.00"), item.getPrecioUnitario());
        assertEquals(new BigDecimal("35.40"), historica.getTotal());
    }
}
