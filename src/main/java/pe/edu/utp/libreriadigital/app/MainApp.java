package pe.edu.utp.libreriadigital.app;

import java.io.IOException;
import java.net.URL;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Punto de entrada de la aplicacion Libreria Digital UTP.
 *
 * <p>Responsabilidad limitada a arrancar JavaFX y montar la ventana inicial.
 * Toda la logica de negocio vive fuera de este paquete.</p>
 */
public class MainApp extends Application {

    /** Titulo de la ventana principal. */
    public static final String APP_TITLE = "Librería Digital UTP";

    private static final String INITIAL_VIEW_FXML =
            "/pe/edu/utp/libreriadigital/view/initial-view.fxml";
    private static final String GLOBAL_STYLESHEET = "/styles/app.css";

    @Override
    public void start(Stage stage) throws IOException {
        Parent root = loadResource(INITIAL_VIEW_FXML);

        Scene scene = new Scene(root);
        URL stylesheet = getClass().getResource(GLOBAL_STYLESHEET);
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }

        stage.setTitle(APP_TITLE);
        stage.setScene(scene);
        stage.setMinWidth(520);
        stage.setMinHeight(360);
        stage.show();
    }

    private Parent loadResource(String path) throws IOException {
        URL resource = getClass().getResource(path);
        if (resource == null) {
            throw new IOException("No se encontro el recurso: " + path);
        }
        FXMLLoader loader = new FXMLLoader(resource);
        return loader.load();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
