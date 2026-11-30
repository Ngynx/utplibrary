package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.model.SeccionEpub;

/**
 * Phase 7 (DESIGN §6 / S9): EPUB extraction with {@code java.util.zip} plus
 * JDK DOM parsing and tag stripping — no external dependencies.
 */
class ExtractorEpubTest {

    @TempDir
    Path directorio;

    @Test
    @DisplayName("Chapters are extracted in spine order, tags stripped")
    void extraeCapitulosEnOrdenDelSpine() throws Exception {
        Path epub = EpubsDePrueba.crear(directorio.resolve("libro.epub"),
                EpubsDePrueba.capitulo("Capítulo uno",
                        "Hola <b>mundo</b> &amp; compañía.",
                        "Segundo párrafo."),
                EpubsDePrueba.capitulo("Capítulo dos", "Otro contenido."));

        List<SeccionEpub> secciones = ExtractorEpub.extraer(epub);

        assertEquals(2, secciones.size(), "un capítulo por entrada del spine");
        assertEquals("Capítulo uno", secciones.get(0).titulo(),
                "el título sale del encabezado del capítulo");
        String texto = secciones.get(0).texto();
        assertTrue(texto.contains("Hola mundo & compañía."),
                "las etiquetas se limpian y las entidades se decodifican: " + texto);
        assertFalse(texto.contains("<b>"), "no debe quedar HTML: " + texto);
        assertTrue(texto.contains("Segundo párrafo."),
                "los párrafos se conservan: " + texto);
        assertEquals("Capítulo dos", secciones.get(1).titulo(),
                "el spine define el orden");
    }

    @Test
    @DisplayName("Sections without readable text are skipped")
    void seccionesVaciasSeOmiten() throws Exception {
        Path epub = EpubsDePrueba.crear(directorio.resolve("vacio.epub"),
                EpubsDePrueba.capitulo("Único", "Contenido real."),
                EpubsDePrueba.paginaVacia());

        List<SeccionEpub> secciones = ExtractorEpub.extraer(epub);

        assertEquals(1, secciones.size(), "la sección vacía no se cuenta");
        assertEquals("Único", secciones.get(0).titulo());
    }

    @Test
    @DisplayName("A file that is not a ZIP/EPUB fails with a clear error")
    void archivoNoEpubFalla() throws Exception {
        Path falso = directorio.resolve("falso.epub");
        Files.writeString(falso, "esto no es un epub");

        assertThrows(IOException.class, () -> ExtractorEpub.extraer(falso),
                "un archivo corrupto debe fallar con IOException");
    }

    @Test
    @DisplayName("A ZIP without container.xml fails with a clear error")
    void epubSinContainerFalla() throws Exception {
        Path incompleto = directorio.resolve("incompleto.epub");
        Files.writeString(incompleto, "PK.. no real zip");

        assertThrows(IOException.class, () -> ExtractorEpub.extraer(incompleto));
    }
}
