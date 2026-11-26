package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.model.Coleccion;

class ColeccionConversorTest {

    private final ColeccionConversor conversor = new ColeccionConversor();

    @Test
    @DisplayName("Conserva nombre, propietario y el orden de los libros")
    void roundTripCompleto() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);

        Coleccion original = new Coleccion("coleccion-001", "Ciencia ficción", "cliente-001");
        original.agregarLibro("libro-002");
        original.agregarLibro("libro-001");
        raiz.appendChild(conversor.crearElemento(doc, original));

        List<Coleccion> colecciones = conversor.leerTodos(raiz);

        assertEquals(1, colecciones.size());
        Coleccion restaurada = colecciones.get(0);
        assertEquals("coleccion-001", restaurada.getId());
        assertEquals("Ciencia ficción", restaurada.getNombre());
        assertEquals("cliente-001", restaurada.getIdPropietario());
        assertEquals(List.of("libro-002", "libro-001"), restaurada.getIdsLibros());
    }

    @Test
    @DisplayName("Una colección vacía se restaura vacía")
    void coleccionVacia() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc,
                new Coleccion("coleccion-002", "Vacía", "cliente-002")));

        Coleccion restaurada = conversor.leerTodos(raiz).get(0);

        assertEquals("Vacía", restaurada.getNombre());
        assertEquals(true, restaurada.getIdsLibros().isEmpty());
    }
}
