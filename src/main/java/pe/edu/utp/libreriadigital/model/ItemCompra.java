package pe.edu.utp.libreriadigital.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * Immutable snapshot of a book inside a purchase: title and unit price are
 * copied at purchase time, so later changes to the catalogue never alter
 * historical purchases.
 */
public final class ItemCompra {

    private final String idLibro;
    private final String titulo;
    private final BigDecimal precioUnitario;
    private final int cantidad;

    public ItemCompra(String idLibro, String titulo, BigDecimal precioUnitario, int cantidad) {
        Validaciones.exigirTextoNoVacio(idLibro, "Id del libro");
        Validaciones.exigirTextoNoVacio(titulo, "Título");
        if (precioUnitario == null) {
            throw new DatoInvalidoException("El precio no puede ser nulo.");
        }
        if (precioUnitario.signum() < 0) {
            throw new DatoInvalidoException("El precio no puede ser negativo.");
        }
        if (cantidad < 1) {
            throw new DatoInvalidoException("La cantidad debe ser al menos 1.");
        }
        this.idLibro = idLibro;
        this.titulo = titulo;
        this.precioUnitario = precioUnitario.setScale(2, RoundingMode.HALF_UP);
        this.cantidad = cantidad;
    }

    /** Builds a snapshot from the current state of the given book. */
    public static ItemCompra desdeLibro(Libro libro, int cantidad) {
        if (libro == null) {
            throw new DatoInvalidoException("El libro no puede ser nulo.");
        }
        return new ItemCompra(libro.getId(), libro.getTitulo(), libro.getPrecio(), cantidad);
    }

    public String getIdLibro() {
        return idLibro;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
