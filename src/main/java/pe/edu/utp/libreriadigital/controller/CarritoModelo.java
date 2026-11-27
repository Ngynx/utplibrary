package pe.edu.utp.libreriadigital.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.service.ItemSolicitud;

/**
 * Shopping cart state as pure presentation logic (no JavaFX). Lines are
 * {@link ItemCompra} snapshots taken when a book is added, adding the same
 * book again increments its quantity, and every money total comes from
 * {@link Compra#totalesDe(List)} — the same calculation a real purchase
 * performs, never a second implementation.
 */
public class CarritoModelo {

    private final List<ItemCompra> items = new ArrayList<>();
    private Runnable alCambiar = () -> { };

    /** Sets the notifier run after every change (interface refresh hook). */
    public void setAlCambiar(Runnable alCambiar) {
        this.alCambiar = Objects.requireNonNull(alCambiar);
    }

    /** Adds a book (quantity 1), or increments its quantity when already present. */
    public void agregar(Libro libro) {
        for (int i = 0; i < items.size(); i++) {
            ItemCompra existente = items.get(i);
            if (existente.getIdLibro().equals(libro.getId())) {
                items.set(i, new ItemCompra(existente.getIdLibro(), existente.getTitulo(),
                        existente.getPrecioUnitario(), existente.getCantidad() + 1));
                alCambiar.run();
                return;
            }
        }
        items.add(ItemCompra.desdeLibro(libro, 1));
        alCambiar.run();
    }

    /** Removes every line; used after a confirmed purchase. */
    public void vaciar() {
        items.clear();
        alCambiar.run();
    }

    /** Total units across every line (the top bar counter). */
    public int cantidadArticulos() {
        int total = 0;
        for (ItemCompra item : items) {
            total += item.getCantidad();
        }
        return total;
    }

    public boolean estaVacio() {
        return items.isEmpty();
    }

    /** Snapshot lines, unmodifiable. */
    public List<ItemCompra> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** Subtotal, IGV and total for the current lines. */
    public Compra.Totales getTotales() {
        return Compra.totalesDe(items);
    }

    /** The purchase request each line maps to when the cart is confirmed. */
    public List<ItemSolicitud> getSolicitudes() {
        List<ItemSolicitud> solicitudes = new ArrayList<>(items.size());
        for (ItemCompra item : items) {
            solicitudes.add(new ItemSolicitud(item.getIdLibro(), item.getCantidad()));
        }
        return solicitudes;
    }
}
