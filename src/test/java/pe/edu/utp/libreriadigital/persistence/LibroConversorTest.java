package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;

class LibroConversorTest {

    private final LibroConversor conversor = new LibroConversor();

    private Document documento() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
    }

    @Test
    @DisplayName("Conserva todos los campos del libro")
    void roundTripCompleto() throws Exception {
        Libro original = new Libro("libro-001", "Clean Code", "Robert C. Martin", "Prentice Hall",
                LocalDate.of(2008, 8, 1), FormatoLibro.EPUB, new BigDecimal("19.90"));
        original.setFavorito(true);
        original.setDescargado(true);
        original.setEstadoLectura(EstadoLectura.EN_LECTURA);
        original.setFechaIncorporacion(LocalDate.of(2026, 1, 5));
        original.setFechaUltimaLectura(LocalDate.of(2026, 1, 20));

        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));

        List<Libro> libros = conversor.leerTodos(raiz);

        assertEquals(1, libros.size());
        Libro restaurado = libros.get(0);
        assertEquals("libro-001", restaurado.getId());
        assertEquals("Clean Code", restaurado.getTitulo());
        assertEquals("Robert C. Martin", restaurado.getAutor());
        assertEquals("Prentice Hall", restaurado.getEditorial());
        assertEquals(LocalDate.of(2008, 8, 1), restaurado.getFechaPublicacion());
        assertEquals(FormatoLibro.EPUB, restaurado.getFormato());
        assertEquals(new BigDecimal("19.90"), restaurado.getPrecio());
        assertEquals(2, restaurado.getPrecio().scale());
        assertEquals(true, restaurado.isFavorito());
        assertEquals(true, restaurado.isDescargado());
        assertEquals(EstadoLectura.EN_LECTURA, restaurado.getEstadoLectura());
        assertEquals(LocalDate.of(2026, 1, 5), restaurado.getFechaIncorporacion());
        assertEquals(LocalDate.of(2026, 1, 20), restaurado.getFechaUltimaLectura());
    }

    @Test
    @DisplayName("Los campos opcionales nulos se restauran como nulos")
    void camposOpcionalesNulos() throws Exception {
        Libro original = new Libro("libro-002", "Título", "Autor", "Editorial",
                null, FormatoLibro.PDF, new BigDecimal("10.00"));

        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));

        Libro restaurado = conversor.leerTodos(raiz).get(0);

        assertNull(restaurado.getFechaPublicacion());
        assertNull(restaurado.getRutaPortada());
        assertNull(restaurado.getFechaUltimaLectura());
        assertEquals(EstadoLectura.SIN_LEER, restaurado.getEstadoLectura());
    }

    @Test
    @DisplayName("Rechaza un formato desconocido")
    void rechazaFormatoDesconocido() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        Element libro = doc.createElement("libro");
        libro.setAttribute("id", "l-1");
        libro.appendChild(doc.createElement("titulo")).setTextContent("T");
        libro.appendChild(doc.createElement("autor")).setTextContent("A");
        libro.appendChild(doc.createElement("editorial")).setTextContent("E");
        libro.appendChild(doc.createElement("formato")).setTextContent("MOBI");
        libro.appendChild(doc.createElement("precio")).setTextContent("10.00");
        libro.appendChild(doc.createElement("favorito")).setTextContent("false");
        libro.appendChild(doc.createElement("descargado")).setTextContent("false");
        libro.appendChild(doc.createElement("estadoLectura")).setTextContent("SIN_LEER");
        libro.appendChild(doc.createElement("fechaIncorporacion")).setTextContent("2026-01-05");
        raiz.appendChild(libro);

        assertThrows(PersistenciaException.class, () -> conversor.leerTodos(raiz));
    }

    @Test
    @DisplayName("Conserva descripcion y ruta de archivo en el round-trip")
    void roundTripCamposNuevos() throws Exception {
        Libro original = new Libro("libro-003", "T", "A", "E",
                null, FormatoLibro.EPUB, new BigDecimal("5.00"));
        original.setDescripcion("Descripcion del libro.");
        original.setRutaArchivo("/datos/libros/libro-003.epub");

        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));

        Libro restaurado = conversor.leerTodos(raiz).get(0);

        assertEquals("Descripcion del libro.", restaurado.getDescripcion());
        assertEquals("/datos/libros/libro-003.epub", restaurado.getRutaArchivo());
    }

    @Test
    @DisplayName("Archivo legado sin descripcion ni ruta de archivo se carga igual")
    void archivoLegadoSinCamposNuevos() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        Element libro = doc.createElement("libro");
        libro.setAttribute("id", "l-2");
        libro.appendChild(doc.createElement("titulo")).setTextContent("T");
        libro.appendChild(doc.createElement("autor")).setTextContent("A");
        libro.appendChild(doc.createElement("editorial")).setTextContent("E");
        libro.appendChild(doc.createElement("formato")).setTextContent("EPUB");
        libro.appendChild(doc.createElement("precio")).setTextContent("10.00");
        libro.appendChild(doc.createElement("favorito")).setTextContent("false");
        libro.appendChild(doc.createElement("descargado")).setTextContent("false");
        libro.appendChild(doc.createElement("estadoLectura")).setTextContent("SIN_LEER");
        libro.appendChild(doc.createElement("fechaIncorporacion")).setTextContent("2026-01-05");
        raiz.appendChild(libro);

        Libro cargado = conversor.leerTodos(raiz).get(0);

        assertEquals("", cargado.getDescripcion());
        assertNull(cargado.getRutaArchivo());
    }
}
