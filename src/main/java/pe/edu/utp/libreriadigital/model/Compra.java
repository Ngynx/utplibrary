package pe.edu.utp.libreriadigital.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * A purchase: an immutable set of item snapshots with subtotal, 18% IGV and
 * total, all rounded to two decimal places (HALF_UP).
 */
public class Compra implements Identificable {

    /** IGV rate required by the specification: 18%. */
    public static final BigDecimal TASA_IGV = new BigDecimal("0.18");

    private final String id;
    private final String idCliente;
    private final LocalDateTime fecha;
    private final List<ItemCompra> items;
    private final BigDecimal subtotal;
    private final BigDecimal igv;
    private final BigDecimal total;

    public Compra(String idCliente, List<ItemCompra> items) {
        this(UUID.randomUUID().toString(), idCliente, LocalDateTime.now(), items);
    }

    public Compra(String id, String idCliente, LocalDateTime fecha, List<ItemCompra> items) {
        Validaciones.exigirTextoNoVacio(id, "Id");
        Validaciones.exigirTextoNoVacio(idCliente, "Id del cliente");
        if (fecha == null) {
            throw new DatoInvalidoException("La fecha de la compra no puede ser nula.");
        }
        if (items == null || items.isEmpty()) {
            throw new DatoInvalidoException("Una compra debe contener al menos un libro.");
        }
        for (ItemCompra item : items) {
            if (item == null) {
                throw new DatoInvalidoException("Una compra no puede contener ítems vacíos.");
            }
        }

        Totales calculados = totalesDe(items);
        this.id = id;
        this.idCliente = idCliente;
        this.fecha = fecha;
        this.items = List.copyOf(items);
        this.subtotal = calculados.subtotal();
        this.igv = calculados.igv();
        this.total = calculados.total();
    }

    /**
     * Totals for the given item snapshots — subtotal, 18% IGV and total, all
     * rounded to two decimals (HALF_UP). The single source of truth for money
     * math: purchases and the shopping cart both call this.
     *
     * @param items snapshot lines; {@code null} or empty yields zero totals
     */
    public static Totales totalesDe(List<ItemCompra> items) {
        BigDecimal suma = BigDecimal.ZERO;
        if (items != null) {
            for (ItemCompra item : items) {
                if (item == null) {
                    throw new DatoInvalidoException("Una compra no puede contener ítems vacíos.");
                }
                suma = suma.add(item.getSubtotal());
            }
        }
        BigDecimal subtotal = suma.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igv = subtotal.multiply(TASA_IGV).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(igv).setScale(2, RoundingMode.HALF_UP);
        return new Totales(subtotal, igv, total);
    }

    /** Money totals of a set of item snapshots. */
    public record Totales(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
    }

    @Override
    public String getId() {
        return id;
    }

    public String getIdCliente() {
        return idCliente;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public List<ItemCompra> getItems() {
        return items;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
