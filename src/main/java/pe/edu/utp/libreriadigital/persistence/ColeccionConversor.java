package pe.edu.utp.libreriadigital.persistence;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;

/**
 * XML mapping for {@link Coleccion}: owner and book identifiers in insertion
 * order.
 */
public class ColeccionConversor implements Conversor<Coleccion> {

    private static final String TAG_COLECCION = "coleccion";
    private static final String TAG_LIBRO = "idLibro";

    @Override
    public String nombreRaiz() {
        return "colecciones";
    }

    @Override
    public Element crearElemento(Document documento, Coleccion entidad) {
        Element elemento = documento.createElement(TAG_COLECCION);
        elemento.setAttribute("id", entidad.getId());
        elemento.setAttribute("idPropietario", entidad.getIdPropietario());
        elemento.appendChild(XmlSoporte.crear(documento, "nombre", entidad.getNombre()));
        for (String idLibro : entidad.getIdsLibros()) {
            elemento.appendChild(XmlSoporte.crear(documento, TAG_LIBRO, idLibro));
        }
        return elemento;
    }

    @Override
    public List<Coleccion> leerTodos(Element raiz) throws PersistenciaException {
        List<Coleccion> colecciones = new ArrayList<>();
        for (Element elemento : XmlSoporte.hijos(raiz, TAG_COLECCION)) {
            colecciones.add(leerColeccion(elemento));
        }
        return colecciones;
    }

    private Coleccion leerColeccion(Element elemento) throws PersistenciaException {
        Coleccion coleccion = new Coleccion(
                XmlSoporte.atributoRequerido(elemento, "id"),
                XmlSoporte.textoRequerido(elemento, "nombre"),
                XmlSoporte.atributoRequerido(elemento, "idPropietario"));
        for (Element libro : XmlSoporte.hijos(elemento, TAG_LIBRO)) {
            coleccion.agregarLibro(libro.getTextContent());
        }
        return coleccion;
    }
}
