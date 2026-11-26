package pe.edu.utp.libreriadigital.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;

/**
 * Reads XML files into DOM documents.
 *
 * <p>DOCTYPE declarations are rejected (XXE hardening) and any parsing or I/O
 * failure is reported as {@link PersistenciaException}.</p>
 */
public final class LectorXml {

    private LectorXml() {
    }

    public static Document leer(Path origen) throws PersistenciaException {
        if (origen == null || !Files.exists(origen)) {
            throw new PersistenciaException("No existe el archivo XML: " + origen);
        }
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return fabrica.newDocumentBuilder().parse(origen.toFile());
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new PersistenciaException(
                    "No se pudo leer el XML " + origen + ": " + e.getMessage(), e);
        }
    }
}
