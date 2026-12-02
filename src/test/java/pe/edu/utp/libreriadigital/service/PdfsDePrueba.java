package pe.edu.utp.libreriadigital.service;

import java.io.IOException;
import java.nio.file.Path;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;

/**
 * Generates real PDF fixtures for tests (fase 10): blank pages are enough
 * for page counting and scaled rendering assertions.
 */
public final class PdfsDePrueba {

    private PdfsDePrueba() {
    }

    /**
     * Writes a PDF with the given page count.
     *
     * @param destino target file path
     * @param paginas how many blank pages the PDF must have
     * @return the same path, for chaining
     * @throws IOException when the PDF cannot be written
     */
    public static Path escribir(Path destino, int paginas) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            for (int i = 0; i < paginas; i++) {
                documento.addPage(new PDPage());
            }
            documento.save(destino.toFile());
        }
        return destino;
    }
}
