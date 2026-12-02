package pe.edu.utp.libreriadigital.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * Page engine for imported PDFs (fase-10 S1/S2): counts pages and renders
 * one page at a time as an RGB image at the requested scale (1 = 72 DPI),
 * backed by Apache PDFBox — never a hand-rolled renderer. Stateless: each
 * call opens and closes the document, so no file handle leaks into the UI.
 */
public class ServicioPdf {

    /** Highest render scale accepted (the reader offers up to 300 %). */
    private static final double ESCALA_MAXIMA = 4.0;

    private final Path directorioDatos;

    /**
     * @param directorioDatos data directory that holds the imported files
     */
    public ServicioPdf(Path directorioDatos) {
        this.directorioDatos = Objects.requireNonNull(directorioDatos,
                "El directorio de datos es obligatorio");
    }

    /**
     * Counts the pages of an imported PDF.
     *
     * @param libro catalogue book whose {@code rutaArchivo} points inside
     *              the data directory
     * @return how many pages the PDF has, always &gt; 0
     * @throws DatoInvalidoException when the book has no file, the format
     *                               is not PDF, the path escapes the data
     *                               directory, the file is missing or the
     *                               PDF cannot be read
     */
    public int cantidadPaginas(Libro libro) throws DatoInvalidoException {
        Path archivo = validar(libro);
        try (PDDocument documento = Loader.loadPDF(archivo.toFile())) {
            int paginas = documento.getNumberOfPages();
            if (paginas <= 0) {
                throw new DatoInvalidoException("El PDF no contiene páginas.");
            }
            return paginas;
        } catch (IOException fallo) {
            throw new DatoInvalidoException(
                    "No se pudo leer el PDF: " + fallo.getMessage(), fallo);
        }
    }

    /**
     * Renders one page as an RGB image at the given scale.
     *
     * @param libro   catalogue book to render
     * @param pagina  0-based page index
     * @param escala  scale factor, greater than 0 and at most
     *                {@value #ESCALA_MAXIMA} (1 = 72 DPI)
     * @return the rendered page image, ready for conversion to a JavaFX
     *         image
     * @throws DatoInvalidoException when any argument or the file is invalid
     */
    public BufferedImage renderizar(Libro libro, int pagina, double escala)
            throws DatoInvalidoException {
        if (pagina < 0) {
            throw new DatoInvalidoException(
                    "El número de página no puede ser negativo.");
        }
        if (Double.isNaN(escala) || escala <= 0 || escala > ESCALA_MAXIMA) {
            throw new DatoInvalidoException(
                    "La escala de render debe ser mayor que 0 y como máximo "
                            + ESCALA_MAXIMA + ".");
        }
        Path archivo = validar(libro);
        try (PDDocument documento = Loader.loadPDF(archivo.toFile())) {
            int paginas = documento.getNumberOfPages();
            if (pagina >= paginas) {
                throw new DatoInvalidoException("La página " + (pagina + 1)
                        + " no existe en el PDF (hay " + paginas + ").");
            }
            return new PDFRenderer(documento).renderImage(pagina, (float) escala);
        } catch (IOException fallo) {
            throw new DatoInvalidoException(
                    "No se pudo leer el PDF: " + fallo.getMessage(), fallo);
        }
    }

    /**
     * Resolves and validates the stored path with the same rules as
     * {@link ServicioLectura}: required, {@code .pdf}, inside the data
     * directory, and present on disk.
     */
    private Path validar(Libro libro) {
        String ruta = libro.getRutaArchivo();
        if (ruta == null || ruta.isBlank()) {
            throw new DatoInvalidoException(
                    "El libro no tiene archivo importado.");
        }
        if (!ruta.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new DatoInvalidoException(
                    "Solo los libros PDF pueden leerse.");
        }
        Path archivo = directorioDatos.resolve(ruta).normalize();
        if (!archivo.startsWith(directorioDatos.normalize())) {
            throw new DatoInvalidoException(
                    "La ruta del libro no es válida: " + ruta);
        }
        if (!Files.isRegularFile(archivo)) {
            throw new DatoInvalidoException(
                    "El archivo del libro no se encuentra: " + ruta);
        }
        return archivo;
    }
}
