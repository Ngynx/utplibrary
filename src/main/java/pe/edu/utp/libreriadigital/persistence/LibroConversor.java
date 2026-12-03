package pe.edu.utp.libreriadigital.persistence;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * XML mapping for {@link Libro}. {@code fechaPublicacion}, {@code rutaPortada},
 * {@code descripcion}, {@code rutaArchivo} and {@code origenExterno} are
 * optional (legacy files without them load with empty/null values); the rest
 * are required.
 */
public class LibroConversor implements Conversor<Libro> {

    private static final String TAG_LIBRO = "libro";

    @Override
    public String nombreRaiz() {
        return "libros";
    }

    @Override
    public Element crearElemento(Document documento, Libro entidad) {
        Element elemento = documento.createElement(TAG_LIBRO);
        elemento.setAttribute("id", entidad.getId());
        elemento.appendChild(XmlSoporte.crear(documento, "titulo", entidad.getTitulo()));
        elemento.appendChild(XmlSoporte.crear(documento, "autor", entidad.getAutor()));
        elemento.appendChild(XmlSoporte.crear(documento, "editorial", entidad.getEditorial()));
        if (entidad.getFechaPublicacion() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "fechaPublicacion",
                    entidad.getFechaPublicacion().toString()));
        }
        elemento.appendChild(XmlSoporte.crear(documento, "formato", entidad.getFormato().name()));
        elemento.appendChild(XmlSoporte.crear(documento, "precio", entidad.getPrecio().toString()));
        elemento.appendChild(XmlSoporte.crear(documento, "favorito", Boolean.toString(entidad.isFavorito())));
        elemento.appendChild(XmlSoporte.crear(documento, "descargado", Boolean.toString(entidad.isDescargado())));
        elemento.appendChild(XmlSoporte.crear(documento, "estadoLectura", entidad.getEstadoLectura().name()));
        if (entidad.getRutaPortada() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "rutaPortada", entidad.getRutaPortada()));
        }
        if (!entidad.getDescripcion().isEmpty()) {
            elemento.appendChild(XmlSoporte.crear(documento, "descripcion", entidad.getDescripcion()));
        }
        if (entidad.getRutaArchivo() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "rutaArchivo", entidad.getRutaArchivo()));
        }
        if (entidad.getOrigenExterno() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "origenExterno",
                    entidad.getOrigenExterno()));
        }
        elemento.appendChild(XmlSoporte.crear(documento, "fechaIncorporacion",
                entidad.getFechaIncorporacion().toString()));
        if (entidad.getFechaUltimaLectura() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "fechaUltimaLectura",
                    entidad.getFechaUltimaLectura().toString()));
        }
        return elemento;
    }

    @Override
    public List<Libro> leerTodos(Element raiz) throws PersistenciaException {
        List<Libro> libros = new ArrayList<>();
        for (Element elemento : XmlSoporte.hijos(raiz, TAG_LIBRO)) {
            libros.add(leerLibro(elemento));
        }
        return libros;
    }

    private Libro leerLibro(Element elemento) throws PersistenciaException {
        String id = XmlSoporte.atributoRequerido(elemento, "id");

        String fechaPublicacionTxt = XmlSoporte.texto(elemento, "fechaPublicacion");
        LocalDate fechaPublicacion = fechaPublicacionTxt == null
                ? null
                : XmlSoporte.leerFecha(fechaPublicacionTxt, "fechaPublicacion");

        Libro libro = new Libro(
                id,
                XmlSoporte.textoRequerido(elemento, "titulo"),
                XmlSoporte.textoRequerido(elemento, "autor"),
                XmlSoporte.textoRequerido(elemento, "editorial"),
                fechaPublicacion,
                XmlSoporte.leerEnum(XmlSoporte.textoRequerido(elemento, "formato"), FormatoLibro.class),
                XmlSoporte.leerDecimal(XmlSoporte.textoRequerido(elemento, "precio"), "precio"));

        libro.setFavorito(XmlSoporte.leerBooleano(
                XmlSoporte.textoRequerido(elemento, "favorito"), "favorito"));
        libro.setDescargado(XmlSoporte.leerBooleano(
                XmlSoporte.textoRequerido(elemento, "descargado"), "descargado"));
        libro.setEstadoLectura(XmlSoporte.leerEnum(
                XmlSoporte.textoRequerido(elemento, "estadoLectura"), EstadoLectura.class));

        String rutaPortada = XmlSoporte.texto(elemento, "rutaPortada");
        if (rutaPortada != null) {
            libro.setRutaPortada(rutaPortada);
        }
        String descripcion = XmlSoporte.texto(elemento, "descripcion");
        if (descripcion != null) {
            libro.setDescripcion(descripcion);
        }
        String rutaArchivo = XmlSoporte.texto(elemento, "rutaArchivo");
        if (rutaArchivo != null) {
            libro.setRutaArchivo(rutaArchivo);
        }
        String origenExterno = XmlSoporte.texto(elemento, "origenExterno");
        if (origenExterno != null) {
            libro.setOrigenExterno(origenExterno);
        }
        libro.setFechaIncorporacion(XmlSoporte.leerFecha(
                XmlSoporte.textoRequerido(elemento, "fechaIncorporacion"), "fechaIncorporacion"));
        String fechaUltimaLecturaTxt = XmlSoporte.texto(elemento, "fechaUltimaLectura");
        if (fechaUltimaLecturaTxt != null) {
            libro.setFechaUltimaLectura(
                    XmlSoporte.leerFecha(fechaUltimaLecturaTxt, "fechaUltimaLectura"));
        }
        return libro;
    }
}
