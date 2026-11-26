package pe.edu.utp.libreriadigital.controller;

import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Login and registration screen controller.
 *
 * <p>Coordinates form state with {@link AppContext} services only: validation
 * and password hashing live in the services, and no XML file is touched
 * directly from here.</p>
 */
public class LoginController {

    private AppContext contexto;
    private Consumer<Usuario> alIniciarSesion;

    @FXML
    private VBox panelLogin;
    @FXML
    private VBox panelRegistro;
    @FXML
    private TextField dniField;
    @FXML
    private PasswordField contrasenaField;
    @FXML
    private TextField registroDniField;
    @FXML
    private TextField nombreField;
    @FXML
    private TextField telefonoField;
    @FXML
    private PasswordField registroContrasenaField;
    @FXML
    private ComboBox<String> rolCombo;
    @FXML
    private Label errorLabel;

    /** Binds the context and the success callback before any user action. */
    public void preparar(AppContext contexto, Consumer<Usuario> alIniciarSesion) {
        this.contexto = contexto;
        this.alIniciarSesion = alIniciarSesion;
        if (ModeloRegistro.rolVisible(contexto.contarUsuarios())) {
            rolCombo.getItems().setAll("CLIENTE", "ADMINISTRADOR");
            rolCombo.getSelectionModel().select("CLIENTE");
            rolCombo.setVisible(true);
            rolCombo.setManaged(true);
        }
    }

    @FXML
    private void iniciarSesion() {
        try {
            Usuario usuario = contexto.getServicioAutenticacion()
                    .iniciarSesion(dniField.getText(), contrasenaField.getText());
            limpiarError();
            alIniciarSesion.accept(usuario);
        } catch (AutenticacionException | PersistenciaException fallo) {
            mostrarError(fallo.getMessage());
        }
    }

    @FXML
    private void registrar() {
        try {
            boolean visible = ModeloRegistro.rolVisible(contexto.contarUsuarios());
            RolUsuario rol = ModeloRegistro.rolAlRegistrar(
                    visible, visible ? rolCombo.getValue() : null);
            contexto.getServicioAutenticacion().registrar(
                    registroDniField.getText(),
                    nombreField.getText(),
                    telefonoField.getText(),
                    rol,
                    registroContrasenaField.getText());
            limpiarError();
            Usuario usuario = contexto.getServicioAutenticacion()
                    .iniciarSesion(registroDniField.getText(), registroContrasenaField.getText());
            alIniciarSesion.accept(usuario);
        } catch (AutenticacionException | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError(fallo.getMessage());
        }
    }

    @FXML
    private void mostrarRegistro() {
        panelLogin.setVisible(false);
        panelLogin.setManaged(false);
        panelRegistro.setVisible(true);
        panelRegistro.setManaged(true);
        limpiarError();
    }

    @FXML
    private void mostrarLogin() {
        panelRegistro.setVisible(false);
        panelRegistro.setManaged(false);
        panelLogin.setVisible(true);
        panelLogin.setManaged(true);
        limpiarError();
    }

    private void mostrarError(String mensaje) {
        errorLabel.setText(mensaje == null ? "Error inesperado." : mensaje);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void limpiarError() {
        errorLabel.setText(null);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
