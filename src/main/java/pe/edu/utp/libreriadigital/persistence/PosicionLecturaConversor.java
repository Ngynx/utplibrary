package pe.edu.utp.libreriadigital.persistence;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.PosicionLectura;

/**
 * XML mapping for {@link PosicionLectura}. The file is additive: a data
 * directory without {@code posiciones.xml} simply has no saved positions,
 * and missing optional fields fall back to the initial reading state.
 */
public class PosicionLecturaConversor implements Conversor<PosicionLectura> {

    private static final String TAG_POSICION = "posicion";

    @Override
    public String nombreRaiz() {
        return "posiciones";
    }

    @Override
    public Element crearElemento(Document documento, PosicionLectura entidad) {
        Element elemento = documento.createElement(TAG_POSICION);
        elemento.setAttribute("id", entidad.getId());
        elemento.appendChild(XmlSoporte.crear(documento, "indice",
                String.valueOf(entidad.getIndice())));
        elemento.appendChild(XmlSoporte.crear(documento, "desplazamiento",
                Double.toString(entidad.getDesplazamiento())));
        elemento.appendChild(XmlSoporte.crear(documento, "fechaActualizacion",
                entidad.getFechaActualizacion().toString()));
        return elemento;
    }

    @Override
    public List<PosicionLectura> leerTodos(Element raiz) throws PersistenciaException {
        List<PosicionLectura> posiciones = new ArrayList<>();
        for (Element elemento : XmlSoporte.hijos(raiz, TAG_POSICION)) {
            String id = XmlSoporte.atributoRequerido(elemento, "id");
            posiciones.add(PosicionLectura.desdeValores(id,
                    XmlSoporte.texto(elemento, "indice"),
                    XmlSoporte.texto(elemento, "desplazamiento"),
                    XmlSoporte.texto(elemento, "fechaActualizacion")));
        }
        return posiciones;
    }
}
