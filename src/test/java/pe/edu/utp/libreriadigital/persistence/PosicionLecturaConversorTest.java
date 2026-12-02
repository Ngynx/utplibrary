package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.model.PosicionLectura;

/**
 * Phase 10 (fase-10 S4/S8): {@code posiciones.xml} mapping. The file is
 * additive: absent file means "no saved position", never an error.
 */
class PosicionLecturaConversorTest {

    private final PosicionLecturaConversor conversor = new PosicionLecturaConversor();

    private Document documento() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
    }

    @Test
    @DisplayName("La raíz del documento es <posiciones>")
    void nombreRaizEsPosiciones() {
        assertEquals("posiciones", conversor.nombreRaiz(),
                "el archivo nuevo se llama posiciones.xml");
    }

    @Test
    @DisplayName("Id, índice, desplazamiento y fecha sobreviven el viaje de ida y vuelta")
    void roundTripCompleto() throws Exception {
        PosicionLectura original = new PosicionLectura("libro-001", 3, 0.75,
                LocalDate.of(2026, 12, 1));

        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));

        List<PosicionLectura> posiciones = conversor.leerTodos(raiz);

        assertEquals(1, posiciones.size(), "una posición persistida se lee una vez");
        PosicionLectura restaurada = posiciones.get(0);
        assertEquals("libro-001", restaurada.getId(), "el id del libro debe volver");
        assertEquals(3, restaurada.getIndice(), "el índice debe volver");
        assertEquals(0.75, restaurada.getDesplazamiento(), 1e-9,
                "el desplazamiento debe volver");
        assertEquals(LocalDate.of(2026, 12, 1), restaurada.getFechaActualizacion(),
                "la fecha debe volver");
    }

    @Test
    @DisplayName("Una posición sin campos opcionales cae en los valores iniciales")
    void camposFaltantesCaenEnLosDefaults() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        Element posicion = doc.createElement("posicion");
        posicion.setAttribute("id", "libro-002");
        raiz.appendChild(posicion);

        List<PosicionLectura> posiciones = conversor.leerTodos(raiz);

        assertEquals(1, posiciones.size(), "la posición sigue siendo legible");
        PosicionLectura leida = posiciones.get(0);
        assertEquals("libro-002", leida.getId(), "el id es obligatorio y se conserva");
        assertEquals(0, leida.getIndice(), "sin índice se lee desde el inicio");
        assertEquals(0.0, leida.getDesplazamiento(), 1e-9,
                "sin desplazamiento se lee desde arriba");
        assertTrue(leida.getFechaActualizacion() != null,
                "sin fecha se usa la de hoy");
    }
}
