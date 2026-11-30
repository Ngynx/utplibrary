package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.SeccionEpub;

import java.math.BigDecimal;

/**
 * Phase 7 (S9): the reading service resolves the stored relative path
 * against the data directory and refuses anything that is not a readable
 * EPUB.
 */
class ServicioLecturaTest {

    @TempDir
    Path directorio;

    private Libro libroConRuta(String ruta) {
        Libro libro = new Libro("Clean Code", "Robert C. Martin",
                "Prentice Hall", null, FormatoLibro.EPUB, new BigDecimal("19.90"));
        libro.setRutaArchivo(ruta);
        return libro;
    }

    @Test
    @DisplayName("The stored relative path resolves inside the data directory")
    void cargaSeccionesResolviendoRutaRelativa() throws Exception {
        EpubsDePrueba.crear(directorio.resolve("libros/mi-libro.epub"),
                EpubsDePrueba.capitulo("Capítulo", "Texto legible."));
        ServicioLectura servicio = new ServicioLectura(directorio);

        List<SeccionEpub> secciones = servicio
                .cargarSecciones(libroConRuta("libros/mi-libro.epub"));

        assertEquals(1, secciones.size());
        assertTrue(secciones.get(0).texto().contains("Texto legible."));
    }

    @Test
    @DisplayName("Only EPUB files can be read for now (PDF decision open, L8)")
    void rechazaFormatoDistintoDeEpub() throws Exception {
        Path pdf = directorio.resolve("libros/mi-libro.pdf");
        Files.createDirectories(pdf.getParent());
        Files.writeString(pdf, "%PDF-1.4");
        ServicioLectura servicio = new ServicioLectura(directorio);

        DatoInvalidoException fallo = assertThrows(DatoInvalidoException.class,
                () -> servicio.cargarSecciones(libroConRuta("libros/mi-libro.pdf")));

        assertTrue(fallo.getMessage().contains("EPUB"),
                "el mensaje debe explicar el formato soportado: " + fallo.getMessage());
    }

    @Test
    @DisplayName("A missing file on disk fails with a clear message")
    void rechazaArchivoInexistente() {
        ServicioLectura servicio = new ServicioLectura(directorio);

        DatoInvalidoException fallo = assertThrows(DatoInvalidoException.class,
                () -> servicio.cargarSecciones(libroConRuta("libros/no-existe.epub")));

        assertTrue(fallo.getMessage().contains("no se encuentra"),
                "el mensaje debe decir que falta el archivo: " + fallo.getMessage());
    }

    @Test
    @DisplayName("A book without an imported file cannot be read")
    void rechazaLibroSinArchivo() {
        ServicioLectura servicio = new ServicioLectura(directorio);
        Libro sinArchivo = new Libro("Clean Code", "Robert C. Martin",
                "Prentice Hall", null, FormatoLibro.EPUB, new BigDecimal("19.90"));

        DatoInvalidoException fallo = assertThrows(DatoInvalidoException.class,
                () -> servicio.cargarSecciones(sinArchivo));

        assertTrue(fallo.getMessage().contains("archivo"),
                "el mensaje debe explicar que falta el archivo: " + fallo.getMessage());
    }
}
