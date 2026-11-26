package pe.edu.utp.libreriadigital.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;

/**
 * Shared helpers to build and read XML elements with strict type parsing.
 * Every conversion failure becomes a {@link PersistenciaException}.
 */
public final class XmlSoporte {

    private XmlSoporte() {
    }

    /** Creates {@code <nombre>valor</nombre>}. */
    public static Element crear(Document documento, String nombre, String valor) {
        Element elemento = documento.createElement(nombre);
        elemento.appendChild(documento.createTextNode(valor));
        return elemento;
    }

    /** Returns child elements with the given tag name (direct children only). */
    public static List<Element> hijos(Element padre, String nombre) {
        List<Element> resultado = new ArrayList<>();
        NodeList nodos = padre.getChildNodes();
        for (int i = 0; i < nodos.getLength(); i++) {
            Node nodo = nodos.item(i);
            if (nodo.getNodeType() == Node.ELEMENT_NODE
                    && nombre.equals(nodo.getNodeName())) {
                resultado.add((Element) nodo);
            }
        }
        return resultado;
    }

    /** Text of a descendant element, or {@code null} when it is absent. */
    public static String texto(Element padre, String nombre) {
        NodeList nodos = padre.getElementsByTagName(nombre);
        return nodos.getLength() == 0 ? null : nodos.item(0).getTextContent();
    }

    public static String textoRequerido(Element padre, String nombre) throws PersistenciaException {
        String valor = texto(padre, nombre);
        if (valor == null) {
            throw new PersistenciaException("Falta el elemento <" + nombre + ">.");
        }
        return valor;
    }

    public static String atributoRequerido(Element elemento, String nombre) throws PersistenciaException {
        if (!elemento.hasAttribute(nombre)) {
            throw new PersistenciaException(
                    "Falta el atributo \"" + nombre + "\" en <" + elemento.getTagName() + ">.");
        }
        return elemento.getAttribute(nombre);
    }

    public static int leerEntero(String valor, String campo) throws PersistenciaException {
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new PersistenciaException("Valor entero inválido en " + campo + ": " + valor, e);
        }
    }

    public static BigDecimal leerDecimal(String valor, String campo) throws PersistenciaException {
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            throw new PersistenciaException("Valor decimal inválido en " + campo + ": " + valor, e);
        }
    }

    public static boolean leerBooleano(String valor, String campo) throws PersistenciaException {
        if ("true".equals(valor)) {
            return true;
        }
        if ("false".equals(valor)) {
            return false;
        }
        throw new PersistenciaException("Valor booleano inválido en " + campo + ": " + valor);
    }

    public static LocalDate leerFecha(String valor, String campo) throws PersistenciaException {
        try {
            return LocalDate.parse(valor.trim());
        } catch (RuntimeException e) {
            throw new PersistenciaException("Fecha inválida en " + campo + ": " + valor, e);
        }
    }

    public static LocalDateTime leerFechaHora(String valor, String campo) throws PersistenciaException {
        try {
            return LocalDateTime.parse(valor.trim());
        } catch (RuntimeException e) {
            throw new PersistenciaException("Fecha y hora inválidas en " + campo + ": " + valor, e);
        }
    }

    public static <E extends Enum<E>> E leerEnum(String valor, Class<E> tipo) throws PersistenciaException {
        try {
            return Enum.valueOf(tipo, valor.trim());
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Valor desconocido en " + tipo.getSimpleName() + ": " + valor, e);
        }
    }

    /** Creates an empty document; used by the repository serializer. */
    public static Document nuevoDocumento() throws PersistenciaException {
        try {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        } catch (ParserConfigurationException e) {
            throw new PersistenciaException("No se pudo crear el documento XML: " + e.getMessage(), e);
        }
    }
}
