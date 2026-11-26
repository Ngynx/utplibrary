package pe.edu.utp.libreriadigital.persistence;

import java.util.List;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Identificable;

/**
 * Converts one kind of entity to and from a DOM tree.
 *
 * @param <T> entity type handled by the converter
 */
public interface Conversor<T extends Identificable> {

    /** Name of the document root element, e.g. {@code usuarios}. */
    String nombreRaiz();

    /** Builds the element for a single entity (not yet appended to a tree). */
    Element crearElemento(Document documento, T entidad);

    /** Reads every entity from the root element. */
    List<T> leerTodos(Element raiz) throws PersistenciaException;

    /** Serializes a document to indented UTF-8 XML text. */
    default String serializar(Document documento) throws PersistenciaException {
        try {
            Transformer transformador = TransformerFactory.newInstance().newTransformer();
            transformador.setOutputProperty(javax.xml.transform.OutputKeys.ENCODING, "UTF-8");
            transformador.setOutputProperty(javax.xml.transform.OutputKeys.INDENT, "yes");
            try {
                transformador.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            } catch (IllegalArgumentException ignorado) {
                // El indentado es opcional; el XML sigue siendo válido sin él.
            }
            java.io.StringWriter escritor = new java.io.StringWriter();
            transformador.transform(new DOMSource(documento), new StreamResult(escritor));
            return escritor.toString();
        } catch (Exception e) {
            throw new PersistenciaException("No se pudo serializar el XML: " + e.getMessage(), e);
        }
    }
}
