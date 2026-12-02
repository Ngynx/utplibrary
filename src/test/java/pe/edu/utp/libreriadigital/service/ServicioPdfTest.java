package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * Phase 10 (fase-10 S1/S2): PDF page engine backed by Apache PDFBox —
 * page counting, scaled rendering, and the same path validation as the
 * EPUB service. Fixtures are real PDFs generated on the fly.
 */
class ServicioPdfTest {

    @TempDir
    Path directorio;

    private ServicioPdf servicio() {
        return new ServicioPdf(directorio);
    }

    /** Writes a real PDF with the given page count and points a book at it. */
    private Libro escribirPdf(String nombre, int paginas) throws Exception {
        PdfsDePrueba.escribir(directorio.resolve(nombre), paginas);
        Libro libro = new Libro("libro-pdf", "Prueba PDF", "Autor", "Editorial",
                null, FormatoLibro.PDF, new BigDecimal("10.00"));
        libro.setRutaArchivo(nombre);
        return libro;
    }

    @Test
    @DisplayName("Cuenta las páginas de un PDF real")
    void cuentaLasPaginasDelPdf() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 3);

        assertEquals(3, servicio().cantidadPaginas(libro),
                "un PDF de 3 páginas debe reportar 3");
    }

    @Test
    @DisplayName("Renderiza la página a la escala solicitada")
    void renderizaLaPaginaConLaEscalaSolicitada() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 2);

        BufferedImage base = servicio().renderizar(libro, 0, 1.0);
        BufferedImage doble = servicio().renderizar(libro, 0, 2.0);

        assertNotNull(base, "la página base debe renderizarse");
        assertEquals(BufferedImage.TYPE_INT_RGB, base.getType(),
                "el render es RGB, listo para JavaFX");
        assertEquals(base.getWidth() * 2, doble.getWidth(),
                "duplicar la escala duplica el ancho");
        assertEquals(base.getHeight() * 2, doble.getHeight(),
                "duplicar la escala duplica el alto");
    }

    @Test
    @DisplayName("Renderiza cualquier página dentro del rango")
    void renderizaLaUltimaPagina() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 3);

        BufferedImage ultima = servicio().renderizar(libro, 2, 1.0);

        assertNotNull(ultima, "la última página también debe renderizarse");
    }

    @Test
    @DisplayName("Un archivo que no es PDF se rechaza")
    void rechazaArchivoNoPdf() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 1);
        libro.setRutaArchivo("prueba.epub");

        assertThrows(DatoInvalidoException.class,
                () -> servicio().cantidadPaginas(libro),
                "la validación de formato ocurre antes de abrir el archivo");
    }

    @Test
    @DisplayName("Una ruta que sale del directorio de datos se rechaza")
    void rechazaRutaQueSaleDelDirectorio() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 1);
        libro.setRutaArchivo("../../etc/passwd.pdf");

        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, 0, 1.0),
                "el traversal de directorios no debe llegar a PDFBox");
    }

    @Test
    @DisplayName("Un archivo inexistente se rechaza")
    void rechazaArchivoInexistente() {
        Libro libro = new Libro("libro-pdf", "Prueba", "Autor", "Editorial",
                null, FormatoLibro.PDF, new BigDecimal("10.00"));
        libro.setRutaArchivo("no-existe.pdf");

        assertThrows(DatoInvalidoException.class,
                () -> servicio().cantidadPaginas(libro),
                "sin archivo no hay páginas que contar");
    }

    @Test
    @DisplayName("Un libro sin archivo importado se rechaza")
    void rechazaLibroSinArchivo() {
        Libro libro = new Libro("libro-pdf", "Prueba", "Autor", "Editorial",
                null, FormatoLibro.PDF, new BigDecimal("10.00"));

        assertThrows(DatoInvalidoException.class,
                () -> servicio().cantidadPaginas(libro),
                "un libro nunca importado no es legible");
    }

    @Test
    @DisplayName("Una página fuera de rango se rechaza")
    void rechazaPaginaFueraDeRango() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 2);

        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, 5, 1.0),
                "la página 6 no existe en un PDF de 2");
        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, -1, 1.0),
                "no existe la página 0 ni negativas");
    }

    @Test
    @DisplayName("Una escala inválida se rechaza")
    void rechazaEscalaInvalida() throws Exception {
        Libro libro = escribirPdf("prueba.pdf", 1);

        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, 0, 0.0),
                "escala 0 no produce imagen");
        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, 0, -1.0),
                "escala negativa no existe");
        assertThrows(DatoInvalidoException.class,
                () -> servicio().renderizar(libro, 0, 9.0),
                "la escala máxima del lector es 4x (300 %)");
    }

    @Test
    @DisplayName("Un PDF corrupto produce un error legible, no una excepción cruda")
    void rechazaPdfCorrupto() throws Exception {
        Files.writeString(directorio.resolve("basura.pdf"), "esto no es un PDF");
        Libro libro = new Libro("libro-pdf", "Prueba", "Autor", "Editorial",
                null, FormatoLibro.PDF, new BigDecimal("10.00"));
        libro.setRutaArchivo("basura.pdf");

        DatoInvalidoException fallo = assertThrows(DatoInvalidoException.class,
                () -> servicio().cantidadPaginas(libro),
                "el fallo de lectura se traduce a DatoInvalidoException");
        assertTrue(fallo.getMessage().contains("No se pudo leer el PDF"),
                "el mensaje indica qué falló: " + fallo.getMessage());
    }
}
