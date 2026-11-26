package pe.edu.utp.libreriadigital.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;

class CompraConversorTest {

    private final CompraConversor conversor = new CompraConversor();

    private Document documento() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
    }

    @Test
    @DisplayName("Conserva la instantánea de título y precio de cada ítem")
    void roundTripCompleto() throws Exception {
        Libro libro = new Libro("libro-001", "Clean Code", "Robert C. Martin", "Prentice Hall",
                null, FormatoLibro.EPUB, new BigDecimal("30.00"));
        Compra original = new Compra("compra-001", "cliente-001",
                LocalDateTime.of(2026, 3, 15, 14, 45, 30),
                List.of(ItemCompra.desdeLibro(libro, 1),
                        new ItemCompra("libro-002", "Refactoring", new BigDecimal("25.50"), 2)));

        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        raiz.appendChild(conversor.crearElemento(doc, original));

        List<Compra> compras = conversor.leerTodos(raiz);

        assertEquals(1, compras.size());
        Compra restaurada = compras.get(0);
        assertEquals("compra-001", restaurada.getId());
        assertEquals("cliente-001", restaurada.getIdCliente());
        assertEquals(LocalDateTime.of(2026, 3, 15, 14, 45, 30), restaurada.getFecha());

        assertEquals(2, restaurada.getItems().size());
        ItemCompra item1 = restaurada.getItems().get(0);
        assertEquals("libro-001", item1.getIdLibro());
        assertEquals("Clean Code", item1.getTitulo());
        assertEquals(new BigDecimal("30.00"), item1.getPrecioUnitario());
        assertEquals(1, item1.getCantidad());

        ItemCompra item2 = restaurada.getItems().get(1);
        assertEquals("Refactoring", item2.getTitulo());
        assertEquals(2, item2.getCantidad());
        assertEquals(new BigDecimal("51.00"), item2.getSubtotal());

        assertEquals(new BigDecimal("81.00"), restaurada.getSubtotal());
        assertEquals(new BigDecimal("14.58"), restaurada.getIgv());
        assertEquals(new BigDecimal("95.58"), restaurada.getTotal());
    }

    @Test
    @DisplayName("Una compra persistida sin ítems es un XML inválido")
    void rechazaCompraSinItems() throws Exception {
        Document doc = documento();
        Element raiz = doc.createElement(conversor.nombreRaiz());
        doc.appendChild(raiz);
        Element compra = doc.createElement("compra");
        compra.setAttribute("id", "c-1");
        compra.setAttribute("idCliente", "cliente-1");
        compra.setAttribute("fecha", "2026-01-01T10:00");
        raiz.appendChild(compra);

        assertThrows(pe.edu.utp.libreriadigital.exception.DatoInvalidoException.class,
                () -> conversor.leerTodos(raiz));
    }
}
