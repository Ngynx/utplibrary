package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;

class UsuarioConversorTest {

    private final UsuarioConversor conversor = new UsuarioConversor();

    private Document documento() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
    }

    @Test
    @DisplayName("Usa 'usuarios' como raíz y conserva clientes y administradores")
    void roundTripCompleto() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);

        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");
        cliente.establecerClaveHash("pbkdf2$abc123");
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");

        raiz.appendChild(conversor.crearElemento(doc, cliente));
        raiz.appendChild(conversor.crearElemento(doc, admin));

        List<Usuario> usuarios = conversor.leerTodos(raiz);

        assertEquals(2, usuarios.size());

        Usuario u1 = usuarios.get(0);
        assertInstanceOf(Cliente.class, u1);
        assertEquals(cliente.getId(), u1.getId());
        assertEquals("12345678", u1.getDni());
        assertEquals("Ana Torres", u1.getNombre());
        assertEquals("987654321", u1.getTelefono());
        assertEquals(RolUsuario.CLIENTE, u1.getRol());
        assertEquals("pbkdf2$abc123", u1.getClaveHash());

        Usuario u2 = usuarios.get(1);
        assertInstanceOf(Administrador.class, u2);
        assertEquals(RolUsuario.ADMINISTRADOR, u2.getRol());
        assertEquals("Carlos Ruiz", u2.getNombre());
    }

    @Test
    @DisplayName("Un usuario sin clave hash se restaura sin clave")
    void claveOpcional() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, new Cliente("12345678", "Ana", "987654321")));

        List<Usuario> usuarios = conversor.leerTodos(raiz);

        assertEquals(null, usuarios.get(0).getClaveHash());
    }

    @Test
    @DisplayName("Rechaza un XML con roles desconocidos")
    void rechazaRolDesconocido() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        Element usuario = doc.createElement("usuario");
        usuario.setAttribute("id", "u-1");
        usuario.setAttribute("rol", "SUPERVISOR");
        raiz.appendChild(usuario);

        assertThrows(PersistenciaException.class, () -> conversor.leerTodos(raiz));
    }
}
