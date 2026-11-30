package pe.edu.utp.libreriadigital.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.SeccionEpub;

/**
 * Loads the readable sections of an imported book for the reader screen
 * (DESIGN §6). The stored path is always relative to the data directory;
 * only EPUB is supported for now because extracting text from PDF needs an
 * external dependency that is still an open decision (log L8).
 */
public class ServicioLectura {

    private final Path directorioDatos;

    public ServicioLectura(Path directorioDatos) {
        this.directorioDatos = Objects.requireNonNull(directorioDatos,
                "El directorio de datos es obligatorio");
    }

    /**
     * Reads the sections of an imported EPUB.
     *
     * @param libro catalogue book whose {@code rutaArchivo} points inside
     *              the data directory
     * @return the sections in reading order, never empty
     * @throws DatoInvalidoException when the book has no file, the format
     *                               is not EPUB, the file is missing or the
     *                               EPUB has no readable section
     */
    public List<SeccionEpub> cargarSecciones(Libro libro)
            throws DatoInvalidoException {
        String ruta = libro.getRutaArchivo();
        if (ruta == null || ruta.isBlank()) {
            throw new DatoInvalidoException(
                    "El libro no tiene archivo importado.");
        }
        if (!ruta.toLowerCase(Locale.ROOT).endsWith(".epub")) {
            throw new DatoInvalidoException(
                    "Solo los libros EPUB pueden leerse por ahora.");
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
        List<SeccionEpub> secciones;
        try {
            secciones = ExtractorEpub.extraer(archivo);
        } catch (IOException fallo) {
            throw new DatoInvalidoException(
                    "No se pudo leer el EPUB: " + fallo.getMessage(), fallo);
        }
        if (secciones.isEmpty()) {
            throw new DatoInvalidoException(
                    "El libro no contiene secciones legibles.");
        }
        return secciones;
    }
}
