package pe.edu.utp.libreriadigital.app;

import java.io.IOException;
import java.net.URL;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import pe.edu.utp.libreriadigital.controller.LoginController;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Punto de entrada de la aplicacion Libreria Digital UTP.
 *
 * <p>Responsabilidad limitada a arrancar JavaFX, construir el contexto de la
 * aplicacion y encadenar las vistas principales. Toda la logica de negocio
 * vive fuera de este paquete.</p>
 */
public class MainApp extends Application {

    /** Titulo de la ventana principal. */
    public static final String APP_TITLE = "Librería Digital UTP";

    /** Viewport por defecto (decision del usuario): 600 x 1000. */
    public static final int ANCHO_VENTANA = 600;
    public static final int ALTO_VENTANA = 1000;

    private static final String LOGIN_VIEW_FXML =
            "/pe/edu/utp/libreriadigital/view/login-view.fxml";
    private static final String MAIN_VIEW_FXML =
            "/pe/edu/utp/libreriadigital/view/main-view.fxml";
    private static final String GLOBAL_STYLESHEET = "/styles/app.css";

    private AppContext contexto;

    @Override
    public void start(Stage stage) throws Exception {
        contexto = AppContext.enDirectorioPorDefecto();
        mostrarLogin(stage);
        stage.setTitle(APP_TITLE);
        stage.setWidth(ANCHO_VENTANA);
        stage.setHeight(ALTO_VENTANA);
        stage.setMinWidth(520);
        stage.setMinHeight(360);
        stage.show();
    }

    private void mostrarLogin(Stage stage) {
        try {
            FXMLLoader loader = crearLoader(LOGIN_VIEW_FXML);
            Parent raiz = loader.load();
            // The stored preferences apply from the very first screen (S8).
            Preferencias preferencias = contexto.getServicioPreferencias().obtener();
            raiz.getStyleClass().add(preferencias.getTema().getClaseEstilo());
            raiz.setStyle("-fx-font-size: " + preferencias.getTamanoFuente().getPixeles() + "px;");
            LoginController controlador = loader.getController();
            controlador.preparar(contexto, usuario -> mostrarVistaPrincipal(stage, usuario));
            aplicarEscena(stage, raiz);
        } catch (IOException fallo) {
            falloCritico("No se pudo cargar la pantalla de inicio.", fallo);
        }
    }

    private void mostrarVistaPrincipal(Stage stage, Usuario usuario) {
        try {
            FXMLLoader loader = crearLoader(MAIN_VIEW_FXML);
            Parent raiz = loader.load();
            pe.edu.utp.libreriadigital.controller.MainController controlador =
                    loader.getController();
            controlador.preparar(contexto, usuario, () -> mostrarLogin(stage));
            aplicarEscena(stage, raiz);
        } catch (IOException fallo) {
            falloCritico("No se pudo cargar la vista principal.", fallo);
        }
    }

    private void aplicarEscena(Stage stage, Parent raiz) {
        // preparar/login already chose the stored theme; only screens without
        // one (e.g. login before preferences load) get the default class.
        boolean yaTieneTema = raiz.getStyleClass().stream()
                .anyMatch(clase -> clase.startsWith("tema-"));
        if (!yaTieneTema) {
            raiz.getStyleClass().add(TemaVisual.porDefecto().getClaseEstilo());
        }
        Scene escena = new Scene(raiz);
        URL stylesheet = getClass().getResource(GLOBAL_STYLESHEET);
        if (stylesheet != null) {
            escena.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setScene(escena);
    }

    private FXMLLoader crearLoader(String path) throws IOException {
        URL recurso = getClass().getResource(path);
        if (recurso == null) {
            throw new IOException("No se encontro el recurso: " + path);
        }
        // Explicit classloader: the FX dispatch thread may run with a null
        // context classloader on macOS once AWT natives initialise, and
        // FXMLLoader would otherwise NPE resolving fx:controller/imports.
        FXMLLoader loader = new FXMLLoader(recurso);
        loader.setClassLoader(getClass().getClassLoader());
        return loader;
    }

    private void falloCritico(String mensaje, IOException fallo) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setHeaderText(APP_TITLE);
        alerta.showAndWait();
        throw new IllegalStateException(mensaje, fallo);
    }

    public static void main(String[] args) {
        // PDFBox rasteriza con AWT sobre BufferedImage: en headless AWT nunca
        // crea NSApplication y no compite con el glass de JavaFX en macOS
        // (fase 10). Debe fijarse antes de cualquier uso de AWT.
        System.setProperty("java.awt.headless", "true");
        launch(args);
    }
}
