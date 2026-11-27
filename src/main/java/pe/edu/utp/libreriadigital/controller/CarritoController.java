package pe.edu.utp.libreriadigital.controller;

import java.util.Objects;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Shopping cart screen (S3): one row per snapshot line, subtotal and 18% IGV
 * totals reused from {@link Compra}, and confirmation through
 * {@link pe.edu.utp.libreriadigital.service.ServicioCompras}. Pure
 * coordination — money math lives in the model, never here. An empty cart
 * hides the purchase block, so no disabled or dead button is shown.
 */
public class CarritoController {

    @FXML
    private Label vacioLabel;
    @FXML
    private ScrollPane scroll;
    @FXML
    private VBox listaItems;
    @FXML
    private VBox resumen;
    @FXML
    private Label subtotalLabel;
    @FXML
    private Label igvLabel;
    @FXML
    private Label totalLabel;
    @FXML
    private HBox acciones;
    @FXML
    private Button botonConfirmar;

    private AppContext contexto;
    private Usuario usuario;
    private CarritoModelo carrito;
    private Runnable alVolver;

    /** Binds context, user, cart and back action, then paints the screen. */
    public void preparar(AppContext contexto, Usuario usuario, CarritoModelo carrito,
            Runnable alVolver) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.carrito = Objects.requireNonNull(carrito);
        this.alVolver = Objects.requireNonNull(alVolver);
        refrescar();
    }

    /** Re-renders rows, totals and the empty state after any cart change. */
    public void refrescar() {
        boolean vacio = carrito.estaVacio();
        vacioLabel.setVisible(vacio);
        vacioLabel.setManaged(vacio);
        scroll.setVisible(!vacio);
        scroll.setManaged(!vacio);
        resumen.setVisible(!vacio);
        resumen.setManaged(!vacio);
        acciones.setVisible(!vacio);
        acciones.setManaged(!vacio);

        listaItems.getChildren().clear();
        for (ItemCompra item : carrito.getItems()) {
            listaItems.getChildren().add(fila(item));
        }

        Compra.Totales totales = carrito.getTotales();
        subtotalLabel.setText("Subtotal: " + totales.subtotal().toPlainString());
        igvLabel.setText("IGV (18%): " + totales.igv().toPlainString());
        totalLabel.setText("Total: " + totales.total().toPlainString());
    }

    private Node fila(ItemCompra item) {
        Label izquierda = new Label(item.getTitulo() + " × " + item.getCantidad());
        izquierda.getStyleClass().add("carrito-item-titulo");
        izquierda.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        Label derecha = new Label(item.getSubtotal().toPlainString());
        derecha.getStyleClass().add("carrito-item-importe");

        HBox fila = new HBox(12, izquierda, derecha);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("carrito-item");
        return fila;
    }

    @FXML
    private void confirmar() {
        if (carrito.estaVacio()) {
            return;
        }
        try {
            contexto.getServicioCompras()
                    .registrarCompra(usuario, carrito.getSolicitudes());
            carrito.vaciar();
            refrescar();
            Alert confirmacion = new Alert(Alert.AlertType.INFORMATION);
            confirmacion.setTitle("Confirmar compra");
            confirmacion.setHeaderText("Compra registrada");
            confirmacion.setContentText("La compra se registró correctamente.");
            confirmacion.showAndWait();
        } catch (AutenticacionException | PersistenciaException fallo) {
            mostrarError("No se pudo registrar la compra", fallo.getMessage());
        }
    }

    @FXML
    private void volver() {
        alVolver.run();
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }
}
