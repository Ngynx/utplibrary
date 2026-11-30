package pe.edu.utp.libreriadigital.persistence;

import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Preferencias;

/**
 * XML mapping for the singleton {@link Preferencias} record. Unknown or
 * missing values fall back to the defaults instead of failing, so older or
 * hand-edited files stay readable.
 */
public class PreferenciasConversor implements Conversor<Preferencias> {

    private static final String TAG_PREFERENCIA = "preferencia";

    @Override
    public String nombreRaiz() {
        return "preferencias";
    }

    @Override
    public Element crearElemento(Document documento, Preferencias entidad) {
        Element elemento = documento.createElement(TAG_PREFERENCIA);
        elemento.setAttribute("id", entidad.getId());
        elemento.appendChild(XmlSoporte.crear(documento, "tema",
                entidad.getTema().name()));
        elemento.appendChild(XmlSoporte.crear(documento, "tamanoFuente",
                entidad.getTamanoFuente().name()));
        elemento.appendChild(XmlSoporte.crear(documento, "tipografiaLectura",
                entidad.getTipografiaLectura().name()));
        elemento.appendChild(XmlSoporte.crear(documento, "mostrarProgreso",
                Boolean.toString(entidad.isMostrarProgreso())));
        elemento.appendChild(XmlSoporte.crear(documento, "vistaInicial",
                entidad.getVistaInicial().name()));
        return elemento;
    }

    @Override
    public List<Preferencias> leerTodos(Element raiz) throws PersistenciaException {
        Element elemento = XmlSoporte.hijos(raiz, TAG_PREFERENCIA).isEmpty()
                ? raiz
                : XmlSoporte.hijos(raiz, TAG_PREFERENCIA).get(0);
        String id = elemento.hasAttribute("id")
                ? elemento.getAttribute("id")
                : Preferencias.ID_UNICA;
        boolean mostrarProgreso = true;
        String textoProgreso = XmlSoporte.texto(elemento, "mostrarProgreso");
        if (textoProgreso != null) {
            mostrarProgreso = XmlSoporte.leerBooleano(textoProgreso, "mostrarProgreso");
        }
        return List.of(Preferencias.desdeValores(
                id,
                XmlSoporte.texto(elemento, "tema"),
                XmlSoporte.texto(elemento, "tamanoFuente"),
                XmlSoporte.texto(elemento, "tipografiaLectura"),
                mostrarProgreso,
                XmlSoporte.texto(elemento, "vistaInicial")));
    }
}
