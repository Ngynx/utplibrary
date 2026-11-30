package pe.edu.utp.libreriadigital.controller;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import pe.edu.utp.libreriadigital.model.ItemCompra;

/**
 * Shared renderer for one snapshot line: title with quantity on the left,
 * line subtotal on the right. Used by the cart (S3) and the purchase history
 * (S5) so both screens render money rows identically.
 */
final class LineasItem {

    private LineasItem() {
    }

    /**
     * Builds one row, tagging it with the caller's container style class so
     * each screen can target its own rows.
     */
    static HBox fila(ItemCompra item, String claseFila) {
        Label izquierda = new Label(item.getTitulo() + " × " + item.getCantidad());
        izquierda.getStyleClass().add("linea-titulo");
        izquierda.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        Label derecha = new Label(item.getSubtotal().toPlainString());
        derecha.getStyleClass().add("linea-importe");

        HBox fila = new HBox(12, izquierda, derecha);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add(claseFila);
        return fila;
    }
}
