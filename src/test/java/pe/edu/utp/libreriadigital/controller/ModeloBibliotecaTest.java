package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;

/**
 * Phase 6 presentation rules: sidebar views, sorting, empty-state messages
 * (verbatim DESIGN.md copy) and reading-progress mapping.
 */
class ModeloBibliotecaTest {

    private final ModeloBiblioteca modelo = new ModeloBiblioteca();

    private Libro libro(String titulo, String autor, boolean favorito, boolean descargado,
                        LocalDate incorporacion) {
        Libro libro = new Libro(titulo, autor, "Editorial X", LocalDate.of(2020, 1, 1),
                FormatoLibro.EPUB, new BigDecimal("10.00"));
        libro.setFavorito(favorito);
        libro.setDescargado(descargado);
        libro.setFechaIncorporacion(incorporacion);
        return libro;
    }

    @Test
    @DisplayName("Todos shows the whole catalogue")
    void vistaTodosMuestraTodo() {
        List<Libro> catalogo = List.of(
                libro("Clean Code", "Martin", false, false, LocalDate.of(2026, 1, 1)),
                libro("Refactoring", "Fowler", true, false, LocalDate.of(2026, 1, 2)));

        assertEquals(2, modelo.aplicar(catalogo).size());
    }

    @Test
    @DisplayName("Favoritos keeps only favourite books")
    void vistaFavoritosFiltra() {
        List<Libro> catalogo = List.of(
                libro("Clean Code", "Martin", true, false, LocalDate.of(2026, 1, 1)),
                libro("Refactoring", "Fowler", false, false, LocalDate.of(2026, 1, 2)));
        modelo.setVista(VistaBiblioteca.FAVORITOS);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals(1, resultado.size());
        assertEquals("Clean Code", resultado.get(0).getTitulo());
    }

    @Test
    @DisplayName("Descargados keeps only downloaded books")
    void vistaDescargadosFiltra() {
        List<Libro> catalogo = List.of(
                libro("Clean Code", "Martin", false, true, LocalDate.of(2026, 1, 1)),
                libro("Refactoring", "Fowler", false, false, LocalDate.of(2026, 1, 2)));
        modelo.setVista(VistaBiblioteca.DESCARGADOS);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals(1, resultado.size());
        assertEquals("Clean Code", resultado.get(0).getTitulo());
    }

    @Test
    @DisplayName("Leídos keeps only finished books")
    void vistaLeidosFiltra() {
        List<Libro> catalogo = List.of(
                libro("Terminado", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("En curso", "Autor", false, false, LocalDate.of(2026, 1, 2)));
        catalogo.get(0).setEstadoLectura(EstadoLectura.LEIDO);
        catalogo.get(1).setEstadoLectura(EstadoLectura.EN_LECTURA);
        modelo.setVista(VistaBiblioteca.LEIDOS);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals(1, resultado.size());
        assertEquals("Terminado", resultado.get(0).getTitulo());
    }

    @Test
    @DisplayName("No leídos keeps unread and in-progress books")
    void vistaNoLeidosFiltra() {
        List<Libro> catalogo = List.of(
                libro("Terminado", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("Sin leer", "Autor", false, false, LocalDate.of(2026, 1, 2)),
                libro("En curso", "Autor", false, false, LocalDate.of(2026, 1, 3)));
        catalogo.get(0).setEstadoLectura(EstadoLectura.LEIDO);
        catalogo.get(2).setEstadoLectura(EstadoLectura.EN_LECTURA);
        modelo.setVista(VistaBiblioteca.NO_LEIDOS);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals(2, resultado.size());
        assertTrue(resultado.stream()
                .noneMatch(libro -> libro.getEstadoLectura() == EstadoLectura.LEIDO));
    }

    @Test
    @DisplayName("Recientes sorts by incorporation date, newest first")
    void vistaRecientesOrdenaPorFecha() {
        List<Libro> catalogo = List.of(
                libro("Viejo", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("Nuevo", "Autor", false, false, LocalDate.of(2026, 3, 1)));
        modelo.setVista(VistaBiblioteca.RECIENTES);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals("Nuevo", resultado.get(0).getTitulo());
        assertEquals("Viejo", resultado.get(1).getTitulo());
    }

    @Test
    @DisplayName("Recientes ignores the selected sort order")
    void recientesFijaElOrden() {
        List<Libro> catalogo = List.of(
                libro("Zebra", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("Aardvark", "Autor", false, false, LocalDate.of(2026, 3, 1)));
        modelo.setOrden(OrdenBiblioteca.TITULO);
        modelo.setVista(VistaBiblioteca.RECIENTES);

        assertEquals("Aardvark", modelo.aplicar(catalogo).get(0).getTitulo());
    }

    @Test
    @DisplayName("Sort by title ignores case")
    void ordenTituloIgnoraMayusculas() {
        List<Libro> catalogo = List.of(
                libro("Zebra", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("clean code", "Autor", false, false, LocalDate.of(2026, 1, 2)));
        modelo.setOrden(OrdenBiblioteca.TITULO);

        assertEquals("clean code", modelo.aplicar(catalogo).get(0).getTitulo());
    }

    @Test
    @DisplayName("Sort by author orders alphabetically")
    void ordenPorAutor() {
        List<Libro> catalogo = List.of(
                libro("Uno", "Zúñiga", false, false, LocalDate.of(2026, 1, 1)),
                libro("Dos", "Aguilar", false, false, LocalDate.of(2026, 1, 2)));
        modelo.setOrden(OrdenBiblioteca.AUTOR);

        assertEquals("Dos", modelo.aplicar(catalogo).get(0).getTitulo());
    }

    @Test
    @DisplayName("Última lectura sorts newest first with never-read books last")
    void ordenUltimaLecturaMasRecientePrimero() {
        List<Libro> catalogo = List.of(
                libro("Nunca", "Autor", false, false, LocalDate.of(2026, 1, 1)),
                libro("Vieja", "Autor", false, false, LocalDate.of(2026, 1, 2)),
                libro("Reciente", "Autor", false, false, LocalDate.of(2026, 1, 3)));
        catalogo.get(1).setFechaUltimaLectura(LocalDate.of(2026, 5, 1));
        catalogo.get(2).setFechaUltimaLectura(LocalDate.of(2026, 9, 1));
        modelo.setOrden(OrdenBiblioteca.ULTIMA_LECTURA);

        List<Libro> resultado = modelo.aplicar(catalogo);

        assertEquals("Reciente", resultado.get(0).getTitulo());
        assertEquals("Vieja", resultado.get(1).getTitulo());
        assertEquals("Nunca", resultado.get(2).getTitulo());
    }

    @Test
    @DisplayName("Empty catalogue and no-results use the DESIGN.md copy verbatim")
    void mensajesVacioTextuales() {
        assertEquals("Tu biblioteca está vacía", modelo.mensajeVacio(0));
        assertEquals("Tu biblioteca está vacía", ModeloBiblioteca.MENSAJE_BIBLIOTECA_VACIA);

        assertEquals("No se encontraron libros", modelo.mensajeVacio(7));
        assertEquals("No se encontraron libros", ModeloBiblioteca.MENSAJE_SIN_RESULTADOS);

        assertEquals("Esta colección todavía no tiene libros",
                ModeloBiblioteca.MENSAJE_COLECCION_VACIA);
        assertTrue(!ModeloBiblioteca.MENSAJE_BIBLIOTECA_VACIA_SECUNDARIO.isBlank());
        assertTrue(!ModeloBiblioteca.MENSAJE_SIN_RESULTADOS_SECUNDARIO.isBlank());
    }

    @Test
    @DisplayName("Reading progress: hidden when unread, indeterminate while reading, full when read")
    void progresoDeLectura() {
        assertNull(ModeloBiblioteca.progresoLectura(EstadoLectura.SIN_LEER));
        assertEquals(-1.0, ModeloBiblioteca.progresoLectura(EstadoLectura.EN_LECTURA));
        assertEquals(1.0, ModeloBiblioteca.progresoLectura(EstadoLectura.LEIDO));
    }
}
