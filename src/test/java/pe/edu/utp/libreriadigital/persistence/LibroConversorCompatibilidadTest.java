package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * Regression for S1 (Phase 7 T1): optional fields and backward tolerance,
 * including the file I/O path the in-memory converter tests do not reach.
 */
class LibroConversorCompatibilidadTest {

    private static final String LEGADO = String.join("\n",
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
            "<libros>",
            "  <libro id=\"legacy-1\">",
            "    <titulo>Libro Legado</titulo>",
            "    <autor>Autor Legado</autor>",
            "    <editorial>Editorial Legada</editorial>",
            "    <fechaPublicacion>2020-05-05</fechaPublicacion>",
            "    <formato>EPUB</formato>",
            "    <precio>12.34</precio>",
            "    <favorito>true</favorito>",
            "    <descargado>false</descargado>",
            "    <estadoLectura>EN_LECTURA</estadoLectura>",
            "    <fechaIncorporacion>2026-01-05</fechaIncorporacion>",
            "  </libro>",
            "</libros>");

    private final LibroConversor conversor = new LibroConversor();

    private static String sha256(Path p) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));
    }

    @Test
    @DisplayName("Archivo legado en disco carga con valores por defecto sin modificarse")
    void archivoLegadoDesdeDiscoCargaConValoresPorDefecto(@TempDir Path dir) throws Exception {
        Path archivo = dir.resolve("libros-legados.xml");
        Files.writeString(archivo, LEGADO, StandardCharsets.UTF_8);
        String hashAntes = sha256(archivo);
        List<Libro> libros = conversor.leerTodos(LectorXml.leer(archivo).getDocumentElement());
        assertEquals(1, libros.size());
        Libro cargado = libros.get(0);
        assertEquals("", cargado.getDescripcion());
        assertNull(cargado.getRutaArchivo());
        assertEquals("Libro Legado", cargado.getTitulo());
        assertEquals(true, cargado.isFavorito());
        assertEquals(EstadoLectura.EN_LECTURA, cargado.getEstadoLectura());
        assertNull(cargado.getFechaUltimaLectura());
        assertEquals(hashAntes, sha256(archivo), "la lectura no debe modificar el archivo");
    }

    @Test
    @DisplayName("Archivo legado minimo sin opcionales carga completo")
    void archivoLegadoMinimoSinOpcionales(@TempDir Path dir) throws Exception {
        String minimo = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<libros>\n"
                + "<libro id=\"legacy-2\"><titulo>T</titulo><autor>A</autor><editorial>E</editorial>"
                + "<formato>EPUB</formato><precio>5.00</precio><favorito>false</favorito>"
                + "<descargado>false</descargado><estadoLectura>SIN_LEER</estadoLectura>"
                + "<fechaIncorporacion>2026-01-01</fechaIncorporacion></libro>\n</libros>";
        Path archivo = dir.resolve("minimo.xml");
        Files.writeString(archivo, minimo, StandardCharsets.UTF_8);
        Libro cargado = conversor.leerTodos(LectorXml.leer(archivo).getDocumentElement()).get(0);
        assertEquals("", cargado.getDescripcion());
        assertNull(cargado.getRutaArchivo());
        assertNull(cargado.getFechaPublicacion());
        assertNull(cargado.getRutaPortada());
        assertNull(cargado.getFechaUltimaLectura());
        assertNull(cargado.getOrigenExterno(),
                "el campo nuevo es opcional: los archivos legados lo cargan como nulo");
    }

    @Test
    @DisplayName("Round-trip conserva los dieciseis campos del libro")
    void roundTripConservaLosDieciseisCampos() throws Exception {
        Libro original = new Libro("rt-1", "Titulo RT", "Autor RT", "Editorial RT",
                LocalDate.of(2021, 3, 9), FormatoLibro.PDF, new BigDecimal("99.99"));
        original.setFavorito(true);
        original.setDescargado(true);
        original.setEstadoLectura(EstadoLectura.LEIDO);
        original.setFechaIncorporacion(LocalDate.of(2026, 2, 2));
        original.setFechaUltimaLectura(LocalDate.of(2026, 2, 3));
        original.setRutaPortada("/covers/rt.png");
        original.setDescripcion("Descripcion completa.");
        original.setRutaArchivo("/files/rt.pdf");
        original.setOrigenExterno("europeana:/90462/text/1");

        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));
        Libro restaurado = conversor.leerTodos(raiz).get(0);

        assertEquals(original.getId(), restaurado.getId());
        assertEquals(original.getTitulo(), restaurado.getTitulo());
        assertEquals(original.getAutor(), restaurado.getAutor());
        assertEquals(original.getEditorial(), restaurado.getEditorial());
        assertEquals(original.getFechaPublicacion(), restaurado.getFechaPublicacion());
        assertEquals(original.getFormato(), restaurado.getFormato());
        assertEquals(original.getPrecio(), restaurado.getPrecio());
        assertEquals(original.isFavorito(), restaurado.isFavorito());
        assertEquals(original.isDescargado(), restaurado.isDescargado());
        assertEquals(original.getEstadoLectura(), restaurado.getEstadoLectura());
        assertEquals(original.getRutaPortada(), restaurado.getRutaPortada());
        assertEquals(original.getDescripcion(), restaurado.getDescripcion());
        assertEquals(original.getRutaArchivo(), restaurado.getRutaArchivo());
        assertEquals(original.getFechaIncorporacion(), restaurado.getFechaIncorporacion());
        assertEquals(original.getFechaUltimaLectura(), restaurado.getFechaUltimaLectura());
        assertEquals(original.getOrigenExterno(), restaurado.getOrigenExterno());
    }

    @Test
    @DisplayName("Un libro sin origen externo no escribe la etiqueta en el XML")
    void sinOrigenExternoNoEscribeLaEtiqueta() throws Exception {
        Libro local = new Libro("local-1", "Titulo", "Autor", "Editorial",
                LocalDate.of(2020, 1, 1), FormatoLibro.EPUB, new BigDecimal("10.00"));

        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, local));

        assertNull(raiz.getElementsByTagName("origenExterno").item(0),
                "los libros locales no deben cambiar de formato de XML");
    }
}
