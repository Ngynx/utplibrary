package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;

class LectorEscritorXmlTest {

    @TempDir
    Path directorio;

    @Test
    @DisplayName("Guarda y vuelve a leer un documento")
    void guardaYLee() throws Exception {
        Path archivo = directorio.resolve("datos.xml");

        EscritorXml.guardar(archivo, "<usuarios><usuario id=\"1\"/></usuarios>");

        Document doc = LectorXml.leer(archivo);
        assertEquals("usuarios", doc.getDocumentElement().getTagName());
        assertEquals("1", doc.getDocumentElement()
                .getElementsByTagName("usuario").item(0)
                .getAttributes().getNamedItem("id").getNodeValue());
    }

    @Test
    @DisplayName("Sobrescribe el contenido anterior")
    void sobrescribeContenido() throws Exception {
        Path archivo = directorio.resolve("datos.xml");

        EscritorXml.guardar(archivo, "<a/>");
        EscritorXml.guardar(archivo, "<b/>");

        assertEquals("b", LectorXml.leer(archivo).getDocumentElement().getTagName());
    }

    @Test
    @DisplayName("No deja archivos temporales después de guardar")
    void noDejaTemporales() throws Exception {
        Path archivo = directorio.resolve("datos.xml");

        EscritorXml.guardar(archivo, "<raiz/>");

        try (Stream<Path> entradas = Files.list(directorio)) {
            assertTrue(entradas.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")));
        }
    }

    @Test
    @DisplayName("Crea los directorios padre si no existen")
    void creaDirectoriosPadre() throws Exception {
        Path archivo = directorio.resolve("data/nuevo/libros.xml");

        EscritorXml.guardar(archivo, "<libros/>");

        assertTrue(Files.exists(archivo));
        assertEquals("libros", LectorXml.leer(archivo).getDocumentElement().getTagName());
    }

    @Test
    @DisplayName("El archivo se escribe en UTF-8")
    void escribeUtf8() throws Exception {
        Path archivo = directorio.resolve("datos.xml");

        EscritorXml.guardar(archivo, "<libros><titulo>Ñandú</titulo></libros>");

        assertTrue(Files.readString(archivo, StandardCharsets.UTF_8).contains("Ñandú"));
    }

    @Test
    @DisplayName("Leer un archivo inexistente lanza PersistenciaException")
    void leeArchivoInexistente() {
        assertThrows(PersistenciaException.class,
                () -> LectorXml.leer(directorio.resolve("falta.xml")));
    }

    @Test
    @DisplayName("Leer XML corrupto lanza PersistenciaException")
    void leeXmlCorrupto() throws Exception {
        Path archivo = directorio.resolve("datos.xml");
        Files.writeString(archivo, "esto no es << xml");

        assertThrows(PersistenciaException.class, () -> LectorXml.leer(archivo));
    }

    @Test
    @DisplayName("Fallar al escribir lanza PersistenciaException")
    void fallaAlEscribir() throws Exception {
        Path bloqueador = directorio.resolve("bloqueador");
        Files.writeString(bloqueador, "soy un archivo, no un directorio");

        assertThrows(PersistenciaException.class,
                () -> EscritorXml.guardar(bloqueador.resolve("datos.xml"), "<a/>"));
    }
}
