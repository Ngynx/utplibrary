package pe.edu.utp.libreriadigital.persistence;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.ItemCompra;

/**
 * XML mapping for {@link Compra}. Every item keeps its own snapshot of title
 * and unit price, independent of the current catalogue.
 */
public class CompraConversor implements Conversor<Compra> {

    private static final String TAG_COMPRA = "compra";
    private static final String TAG_ITEM = "item";

    @Override
    public String nombreRaiz() {
        return "compras";
    }

    @Override
    public Element crearElemento(Document documento, Compra entidad) {
        Element elemento = documento.createElement(TAG_COMPRA);
        elemento.setAttribute("id", entidad.getId());
        elemento.setAttribute("idCliente", entidad.getIdCliente());
        elemento.setAttribute("fecha", entidad.getFecha().toString());
        for (ItemCompra item : entidad.getItems()) {
            Element hijo = documento.createElement(TAG_ITEM);
            hijo.appendChild(XmlSoporte.crear(documento, "idLibro", item.getIdLibro()));
            hijo.appendChild(XmlSoporte.crear(documento, "titulo", item.getTitulo()));
            hijo.appendChild(XmlSoporte.crear(documento, "precioUnitario", item.getPrecioUnitario().toString()));
            hijo.appendChild(XmlSoporte.crear(documento, "cantidad", String.valueOf(item.getCantidad())));
            elemento.appendChild(hijo);
        }
        return elemento;
    }

    @Override
    public List<Compra> leerTodos(Element raiz) throws PersistenciaException {
        List<Compra> compras = new ArrayList<>();
        for (Element elemento : XmlSoporte.hijos(raiz, TAG_COMPRA)) {
            compras.add(leerCompra(elemento));
        }
        return compras;
    }

    private Compra leerCompra(Element elemento) throws PersistenciaException {
        String id = XmlSoporte.atributoRequerido(elemento, "id");
        String idCliente = XmlSoporte.atributoRequerido(elemento, "idCliente");
        LocalDateTime fecha = XmlSoporte.leerFechaHora(
                XmlSoporte.atributoRequerido(elemento, "fecha"), "fecha");

        List<ItemCompra> items = new ArrayList<>();
        for (Element hijo : XmlSoporte.hijos(elemento, TAG_ITEM)) {
            items.add(new ItemCompra(
                    XmlSoporte.textoRequerido(hijo, "idLibro"),
                    XmlSoporte.textoRequerido(hijo, "titulo"),
                    XmlSoporte.leerDecimal(XmlSoporte.textoRequerido(hijo, "precioUnitario"), "precioUnitario"),
                    XmlSoporte.leerEntero(XmlSoporte.textoRequerido(hijo, "cantidad"), "cantidad")));
        }
        return new Compra(id, idCliente, fecha, items);
    }
}
