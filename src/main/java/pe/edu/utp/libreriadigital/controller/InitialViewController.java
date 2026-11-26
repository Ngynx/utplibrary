package pe.edu.utp.libreriadigital.controller;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/**
 * Controller for the initial verification window.
 *
 * <p>Only displays runtime information to confirm that JavaFX starts and
 * that UI events are dispatched on the FX application thread. It holds no
 * business rules and does not access persistent data.</p>
 */
public class InitialViewController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    private Label runtimeLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button verifyButton;

    @FXML
    private void initialize() {
        runtimeLabel.setText("Java " + System.getProperty("java.version")
                + " · JavaFX " + javaFxVersion());
    }

    /**
     * Handles the verification button by confirming that the interface
     * receives and processes events on the JavaFX thread.
     */
    @FXML
    private void onVerify(ActionEvent event) {
        statusLabel.setText("JavaFX operativo a las " + LocalTime.now().format(TIME_FORMAT));
    }

    private String javaFxVersion() {
        String version = System.getProperty("javafx.version");
        return version == null ? "desconocida" : version;
    }
}
