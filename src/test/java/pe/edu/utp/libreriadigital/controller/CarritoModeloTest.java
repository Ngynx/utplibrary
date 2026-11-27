package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.service.ItemSolicitud;

/**
 * Cart logic in isolation (S3): line snapshots, quantity aggregation per
 * book, totals reused from {@code Compra} (18% IGV, two decimals) and the
 * request mapping used when the purchase is confirmed.
 */
class CarritoModeloTest {

    private Libro cleanCode;
    private Libro refactoring;
    private CarritoModelo carrito;

    @BeforeEach
    void preparar() {
        cleanCode = new Libro("Clean Code", "Robert C. Martin", "Prentice Hall",
                null, FormatoLibro.EPUB, new BigDecimal("19.90"));
        refactoring = new Libro("Refactoring", "Martin Fowler", "Addison-Wesley",
                null, FormatoLibro.EPUB, new BigDecimal("45.50"));
        carrito = new CarritoModelo();
    }

    @Test
    @DisplayName("Agregar un libro crea una línea con instantánea de título y precio")
    void agregarCreaLineaConInstantanea() {
        carrito.agregar(cleanCode);

        List<ItemCompra> items = carrito.getItems();
        assertEquals(1, items.size());
        assertEquals(cleanCode.getId(), items.get(0).getIdLibro());
        assertEquals("Clean Code", items.get(0).getTitulo());
        assertEquals(new BigDecimal("19.90"), items.get(0).getPrecioUnitario());
        assertEquals(1, items.get(0).getCantidad());
    }

    @Test
    @DisplayName("Agregar el mismo libro otra vez incrementa su cantidad")
    void agregarElMismoLibroIncrementaLaCantidad() {
        carrito.agregar(cleanCode);
        carrito.agregar(cleanCode);

        assertEquals(1, carrito.getItems().size());
        assertEquals(2, carrito.getItems().get(0).getCantidad());
    }

    @Test
    @DisplayName("Libros distintos quedan en líneas separadas")
    void librosDistintosQuedanEnLineasSeparadas() {
        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);

        assertEquals(2, carrito.getItems().size());
    }

    @Test
    @DisplayName("Un carrito vacío lo está y no ofrece solicitudes")
    void carritoVacio() {
        assertTrue(carrito.estaVacio());
        assertTrue(carrito.getSolicitudes().isEmpty());
    }

    @Test
    @DisplayName("Los totales vacíos son cero con dos decimales")
    void totalesVaciosSonCero() {
        assertEquals(new BigDecimal("0.00"), carrito.getTotales().subtotal());
        assertEquals(new BigDecimal("0.00"), carrito.getTotales().igv());
        assertEquals(new BigDecimal("0.00"), carrito.getTotales().total());
    }

    @Test
    @DisplayName("Totales: subtotal, IGV del 18% y total con dos decimales")
    void totalesConIgv() {
        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);
        carrito.agregar(refactoring); // 19.90 + 45.50 x2 = 110.90

        assertEquals(new BigDecimal("110.90"), carrito.getTotales().subtotal());
        assertEquals(new BigDecimal("19.96"), carrito.getTotales().igv());
        assertEquals(new BigDecimal("130.86"), carrito.getTotales().total());
    }

    @Test
    @DisplayName("Los totales del carrito coinciden con los de una compra real")
    void totalesReutilizanElCalculoDeCompra() {
        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);

        Compra compra = new Compra("cliente-1", carrito.getItems());
        assertEquals(compra.getSubtotal(), carrito.getTotales().subtotal());
        assertEquals(compra.getIgv(), carrito.getTotales().igv());
        assertEquals(compra.getTotal(), carrito.getTotales().total());
    }

    @Test
    @DisplayName("Las solicitudes mapean id de libro y cantidad por línea")
    void solicitudesMapeanLibroYCantidad() {
        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);
        carrito.agregar(refactoring);

        List<ItemSolicitud> solicitudes = carrito.getSolicitudes();
        assertEquals(2, solicitudes.size());
        assertEquals(new ItemSolicitud(cleanCode.getId(), 1), solicitudes.get(0));
        assertEquals(new ItemSolicitud(refactoring.getId(), 2), solicitudes.get(1));
    }

    @Test
    @DisplayName("Vaciar deja el carrito vacío con totales en cero")
    void vaciarDejaElCarritoVacio() {
        carrito.agregar(cleanCode);
        carrito.vaciar();

        assertTrue(carrito.estaVacio());
        assertEquals(new BigDecimal("0.00"), carrito.getTotales().total());
    }

    @Test
    @DisplayName("La línea conserva el precio capturado al agregar el libro")
    void lineaConservaElPrecioAlAgregarlo() {
        carrito.agregar(cleanCode);
        cleanCode.setPrecio(new BigDecimal("99.99"));

        assertEquals(new BigDecimal("19.90"), carrito.getItems().get(0).getPrecioUnitario());
        assertEquals(new BigDecimal("19.90"), carrito.getTotales().subtotal());
    }

    @Test
    @DisplayName("La cantidad de artículos suma las unidades de cada línea")
    void cantidadArticulosSumaUnidades() {
        assertEquals(0, carrito.cantidadArticulos());
        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);
        carrito.agregar(refactoring);

        assertEquals(3, carrito.cantidadArticulos());
    }

    @Test
    @DisplayName("Se notifica cada cambio para que la interfaz se refresque")
    void notificaCadaCambio() {
        AtomicInteger cambios = new AtomicInteger();
        carrito.setAlCambiar(cambios::incrementAndGet);

        carrito.agregar(cleanCode);
        carrito.agregar(refactoring);
        carrito.vaciar();

        assertEquals(3, cambios.get());
    }

    @Test
    @DisplayName("La lista de ítems expuesta no se puede modificar")
    void listaDeItemsDeSoloLectura() {
        carrito.agregar(cleanCode);

        assertThrows(UnsupportedOperationException.class,
                () -> carrito.getItems().clear());
    }
}
