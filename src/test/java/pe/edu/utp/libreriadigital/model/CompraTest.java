package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class CompraTest {

    private ItemCompra item(String titulo, String precio) {
        return new ItemCompra("libro-1", titulo, new BigDecimal(precio), 1);
    }

    @Test
    @DisplayName("Una compra debe contener al menos un libro")
    void rechazaCompraVacia() {
        assertThrows(DatoInvalidoException.class,
                () -> new Compra("cliente-1", Collections.emptyList()));
        assertThrows(DatoInvalidoException.class,
                () -> new Compra("cliente-1", null));
    }

    @Test
    @DisplayName("Rechaza cliente en blanco")
    void rechazaClienteEnBlanco() {
        assertThrows(DatoInvalidoException.class,
                () -> new Compra("  ", List.of(item("A", "10.00"))));
    }

    @Test
    @DisplayName("Rechaza cantidad menor a 1 y precio negativo")
    void rechazaItemInvalido() {
        assertThrows(DatoInvalidoException.class,
                () -> new ItemCompra("libro-1", "A", new BigDecimal("10.00"), 0));
        assertThrows(DatoInvalidoException.class,
                () -> new ItemCompra("libro-1", "A", new BigDecimal("-1.00"), 1));
    }

    @Test
    @DisplayName("Calcula subtotal, IGV 18% y total a dos decimales")
    void calculaTotalesConIgv() {
        Compra compra = new Compra("cliente-1",
                List.of(item("A", "10.00"), item("B", "20.00")));

        assertEquals(new BigDecimal("30.00"), compra.getSubtotal());
        assertEquals(new BigDecimal("5.40"), compra.getIgv());
        assertEquals(new BigDecimal("35.40"), compra.getTotal());
    }

    @Test
    @DisplayName("Redondea el IGV a dos decimales (HALF_UP)")
    void redondeaIgv() {
        Compra compra = new Compra("cliente-1", List.of(item("A", "9.99")));

        assertEquals(new BigDecimal("1.80"), compra.getIgv());
        assertEquals(new BigDecimal("11.79"), compra.getTotal());
    }

    @Test
    @DisplayName("Conserva la instantánea del título y precio aunque el libro cambie")
    void conservaInstantanea() {
        Libro libro = new Libro("T", "A", "E", null, FormatoLibro.EPUB, new BigDecimal("30.00"));
        Compra compra = new Compra("cliente-1", List.of(ItemCompra.desdeLibro(libro, 1)));

        libro.setPrecio(new BigDecimal("50.00"));
        libro.setTitulo("Titulo cambiado");

        ItemCompra item = compra.getItems().get(0);
        assertEquals("T", item.getTitulo());
        assertEquals(new BigDecimal("30.00"), item.getPrecioUnitario());
        assertEquals(new BigDecimal("35.40"), compra.getTotal());
    }

    @Test
    @DisplayName("Multiplica por cantidad cuando hay más de una unidad")
    void multiplicaPorCantidad() {
        ItemCompra item = new ItemCompra("libro-1", "A", new BigDecimal("10.50"), 3);

        assertEquals(new BigDecimal("31.50"), item.getSubtotal());
        assertTrue(item.getSubtotal().scale() <= 2);
    }

    @Test
    @DisplayName("Se puede restaurar con id y fecha conocidos (persistencia)")
    void restauraConIdYFecha() {
        Compra compra = new Compra("compra-1", "cliente-1",
                java.time.LocalDateTime.of(2026, 1, 15, 10, 30),
                List.of(item("A", "10.00")));

        assertEquals("compra-1", compra.getId());
        assertEquals(2026, compra.getFecha().getYear());
        assertEquals(new BigDecimal("11.80"), compra.getTotal());
    }

    @Test
    @DisplayName("totalesDe sin ítems devuelve ceros con dos decimales")
    void totalesDeSinItemsDaCero() {
        assertEquals(new BigDecimal("0.00"), Compra.totalesDe(null).subtotal());
        assertEquals(new BigDecimal("0.00"), Compra.totalesDe(List.of()).subtotal());
        assertEquals(new BigDecimal("0.00"), Compra.totalesDe(List.of()).total());
    }

    @Test
    @DisplayName("totalesDe coincide con los de la compra construida con esos ítems")
    void totalesDeCoincideConLaCompra() {
        List<ItemCompra> items = List.of(item("A", "10.00"), item("B", "20.50"));
        Compra compra = new Compra("cliente-1", items);
        Compra.Totales totales = Compra.totalesDe(items);

        assertEquals(compra.getSubtotal(), totales.subtotal());
        assertEquals(compra.getIgv(), totales.igv());
        assertEquals(compra.getTotal(), totales.total());
    }
}
