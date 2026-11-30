package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class LibroTest {

    private Libro libroValido() {
        return new Libro("Clean Code", "Robert C. Martin", "Prentice Hall",
                LocalDate.of(2008, 8, 1), FormatoLibro.EPUB, new BigDecimal("19.90"));
    }

    @Test
    @DisplayName("Crea un libro con valores por defecto correctos")
    void creaLibroValido() {
        Libro libro = libroValido();

        assertNotNull(libro.getId());
        assertEquals("Clean Code", libro.getTitulo());
        assertEquals("Robert C. Martin", libro.getAutor());
        assertEquals("Prentice Hall", libro.getEditorial());
        assertEquals(LocalDate.of(2008, 8, 1), libro.getFechaPublicacion());
        assertEquals(FormatoLibro.EPUB, libro.getFormato());
        assertFalse(libro.isFavorito());
        assertFalse(libro.isDescargado());
        assertEquals(EstadoLectura.SIN_LEER, libro.getEstadoLectura());
    }

    @Test
    @DisplayName("El precio siempre se normaliza a dos decimales")
    void normalizaPrecioADosDecimales() {
        Libro libro = new Libro("T", "A", "E", null, FormatoLibro.PDF, new BigDecimal("19.9"));

        assertEquals(new BigDecimal("19.90"), libro.getPrecio());
        assertEquals(2, libro.getPrecio().scale());
    }

    @Test
    @DisplayName("Rechaza precio negativo o nulo")
    void rechazaPrecioInvalido() {
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("T", "A", "E", null, FormatoLibro.PDF, new BigDecimal("-1.00")));
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("T", "A", "E", null, FormatoLibro.PDF, null));
    }

    @Test
    @DisplayName("Rechaza título, autor o editorial en blanco")
    void rechazaTextoEnBlanco() {
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("  ", "A", "E", null, FormatoLibro.PDF, BigDecimal.ONE));
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("T", "", "E", null, FormatoLibro.PDF, BigDecimal.ONE));
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("T", "A", "  ", null, FormatoLibro.PDF, BigDecimal.ONE));
    }

    @Test
    @DisplayName("Rechaza formato nulo")
    void rechazaFormatoNulo() {
        assertThrows(DatoInvalidoException.class,
                () -> new Libro("T", "A", "E", null, null, BigDecimal.ONE));
    }

    @Test
    @DisplayName("Permite marcar favorito, descarga y estado de lectura")
    void cambiaEstadoDeLectura() {
        Libro libro = libroValido();

        libro.setFavorito(true);
        libro.setDescargado(true);
        libro.setEstadoLectura(EstadoLectura.LEIDO);

        assertTrue(libro.isFavorito());
        assertTrue(libro.isDescargado());
        assertEquals(EstadoLectura.LEIDO, libro.getEstadoLectura());
    }

    @Test
    @DisplayName("Se puede restaurar con un id conocido (persistencia)")
    void restauraConIdConocido() {
        Libro libro = new Libro("libro-001", "T", "A", "E", null,
                FormatoLibro.PDF, new BigDecimal("10.00"));

        assertEquals("libro-001", libro.getId());
    }

    @Test
    @DisplayName("Descripcion vacia y ruta de archivo nula por defecto")
    void camposNuevosPorDefecto() {
        Libro libro = libroValido();

        assertEquals("", libro.getDescripcion());
        assertNull(libro.getRutaArchivo());
    }

    @Test
    @DisplayName("Permite asignar descripcion y ruta de archivo")
    void asignaCamposNuevos() {
        Libro libro = libroValido();

        libro.setDescripcion("Una descripcion.");
        libro.setRutaArchivo("/libros/limpio.epub");

        assertEquals("Una descripcion.", libro.getDescripcion());
        assertEquals("/libros/limpio.epub", libro.getRutaArchivo());

        libro.setDescripcion("");
        libro.setRutaArchivo(null);

        assertEquals("", libro.getDescripcion());
        assertNull(libro.getRutaArchivo());
    }

    @Test
    @DisplayName("La fecha de ultima lectura es nula por defecto")
    void fechaUltimaLecturaPorDefecto() {
        assertNull(libroValido().getFechaUltimaLectura());
    }

    @Test
    @DisplayName("Permite asignar y limpiar la fecha de ultima lectura")
    void asignaFechaUltimaLectura() {
        Libro libro = libroValido();

        libro.setFechaUltimaLectura(LocalDate.of(2026, 11, 30));
        assertEquals(LocalDate.of(2026, 11, 30), libro.getFechaUltimaLectura());

        libro.setFechaUltimaLectura(null);
        assertNull(libro.getFechaUltimaLectura());
    }
}
