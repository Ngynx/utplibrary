package pe.edu.utp.libreriadigital.controller;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.ItemCompra;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Purchase history screen (S5): one card per purchase showing its date,
 * snapshot lines (title and price captured at buy time), subtotal, 18% IGV
 * and total. The role filter lives in
 * {@link pe.edu.utp.libreriadigital.service.ServicioCompras#consultarCompras}
 * — clients only ever receive their own purchases, admins receive everyone's.
 * Coordination only: no money math, no repository access.
 */
public class ComprasController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private Label vacioLabel;
    @FXML
    private ScrollPane scroll;
    @FXML
    private VBox listaCompras;

    private AppContext contexto;
    private Usuario usuario;
    private Runnable alVolver;

    /** Binds context, user and back action, then paints the history. */
    public void preparar(AppContext contexto, Usuario usuario, Runnable alVolver) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.alVolver = Objects.requireNonNull(alVolver);
        refrescar();
    }

    /** Re-renders the cards from the role-filtered history. */
    public void refrescar() {
        try {
            List<Compra> compras = contexto.getServicioCompras().consultarCompras(usuario);
            boolean vacio = compras.isEmpty();
            vacioLabel.setVisible(vacio);
            vacioLabel.setManaged(vacio);
            scroll.setVisible(!vacio);
            scroll.setManaged(!vacio);

            listaCompras.getChildren().clear();
            for (Compra compra : compras) {
                listaCompras.getChildren().add(tarjetaDe(compra));
            }
        } catch (AutenticacionException fallo) {
            mostrarError("No se pudo cargar el historial de compras", fallo.getMessage());
        }
    }

    /** One card: date, snapshot rows, then subtotal / IGV / total. */
    private Node tarjetaDe(Compra compra) {
        VBox tarjeta = new VBox(8);
        tarjeta.getStyleClass().add("compra");
        tarjeta.getChildren().add(etiqueta(FORMATO_FECHA.format(compra.getFecha()),
                "compra-fecha"));
        for (ItemCompra item : compra.getItems()) {
            tarjeta.getChildren().add(LineasItem.fila(item, "compra-item"));
        }
        tarjeta.getChildren().add(etiqueta(
                "Subtotal: " + compra.getSubtotal().toPlainString(), "compra-campo"));
        tarjeta.getChildren().add(etiqueta(
                "IGV (18%): " + compra.getIgv().toPlainString(), "compra-campo"));
        tarjeta.getChildren().add(etiqueta(
                "Total: " + compra.getTotal().toPlainString(), "compra-total"));
        return tarjeta;
    }

    private Label etiqueta(String texto, String clase) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add(clase);
        return etiqueta;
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
