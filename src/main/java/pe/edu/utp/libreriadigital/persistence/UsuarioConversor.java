package pe.edu.utp.libreriadigital.persistence;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * XML mapping for {@link Usuario}, discriminated by the {@code rol} attribute.
 */
public class UsuarioConversor implements Conversor<Usuario> {

    private static final String TAG_USUARIO = "usuario";

    @Override
    public String nombreRaiz() {
        return "usuarios";
    }

    @Override
    public Element crearElemento(Document documento, Usuario entidad) {
        Element elemento = documento.createElement(TAG_USUARIO);
        elemento.setAttribute("id", entidad.getId());
        elemento.setAttribute("rol", entidad.getRol().name());
        elemento.appendChild(XmlSoporte.crear(documento, "dni", entidad.getDni()));
        elemento.appendChild(XmlSoporte.crear(documento, "nombre", entidad.getNombre()));
        elemento.appendChild(XmlSoporte.crear(documento, "telefono", entidad.getTelefono()));
        if (entidad.getClaveHash() != null) {
            elemento.appendChild(XmlSoporte.crear(documento, "claveHash", entidad.getClaveHash()));
        }
        return elemento;
    }

    @Override
    public List<Usuario> leerTodos(Element raiz) throws PersistenciaException {
        List<Usuario> usuarios = new ArrayList<>();
        for (Element elemento : XmlSoporte.hijos(raiz, TAG_USUARIO)) {
            usuarios.add(leerUsuario(elemento));
        }
        return usuarios;
    }

    private Usuario leerUsuario(Element elemento) throws PersistenciaException {
        String id = XmlSoporte.atributoRequerido(elemento, "id");
        RolUsuario rol = XmlSoporte.leerEnum(
                XmlSoporte.atributoRequerido(elemento, "rol"), RolUsuario.class);

        String dni = XmlSoporte.textoRequerido(elemento, "dni");
        String nombre = XmlSoporte.textoRequerido(elemento, "nombre");
        String telefono = XmlSoporte.textoRequerido(elemento, "telefono");

        Usuario usuario = switch (rol) {
            case CLIENTE -> new Cliente(id, dni, nombre, telefono);
            case ADMINISTRADOR -> new Administrador(id, dni, nombre, telefono);
        };

        String claveHash = XmlSoporte.texto(elemento, "claveHash");
        if (claveHash != null) {
            usuario.establecerClaveHash(claveHash);
        }
        return usuario;
    }
}
