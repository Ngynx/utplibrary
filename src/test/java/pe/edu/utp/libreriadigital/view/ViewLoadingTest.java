package pe.edu.utp.libreriadigital.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.controller.BibliotecaController;
import pe.edu.utp.libreriadigital.controller.DetalleController;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * Phase 6-7 structural smoke: views load and instantiate their controllers
 * without errors, and a library card click opens the details screen. Boots
 * the JavaFX toolkit once for the suite.
 */
class ViewLoadingTest {

    @BeforeAll
    static void iniciarToolkitJavaFx() throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        try {
            Platform.startup(listo::countDown);
        } catch (IllegalStateException toolkitYaIniciado) {
            listo.countDown();
        }
        listo.await(10, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    @AfterAll
    static void cerrarToolkitJavaFx() {
        try {
            Platform.exit();
        } catch (IllegalStateException toolkitYaCerrado) {
            // nothing to close
        }
    }

    @Test
    @DisplayName("main-view.fxml loads and creates its controller")
    void cargaVistaPrincipal() throws Exception {
        FXMLLoader loader = new FXMLLoader(recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();

        assertNotNull(vista);
        assertNotNull(loader.getController());
    }

    @Test
    @DisplayName("biblioteca-view.fxml loads and creates its controller")
    void cargaVistaBiblioteca() throws Exception {
        FXMLLoader loader = new FXMLLoader(recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        Parent vista = loader.load();

        assertNotNull(vista);
        assertNotNull(loader.getController());
    }

    @Test
    @DisplayName("login-view.fxml loads and creates its controller")
    void cargaVistaLogin() throws Exception {
        FXMLLoader loader = new FXMLLoader(recurso("/pe/edu/utp/libreriadigital/view/login-view.fxml"));
        Parent vista = loader.load();

        assertNotNull(vista);
        assertNotNull(loader.getController());
    }

    @Test
    @DisplayName("detalles-view.fxml loads and creates its controller")
    void cargaVistaDetalles() throws Exception {
        FXMLLoader loader = new FXMLLoader(recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent vista = loader.load();

        assertNotNull(vista);
        assertNotNull(loader.getController());
    }

    @Test
    @DisplayName("Clicking a library card opens the details screen for that book")
    void clicEnTarjetaAbreLaVistaDeDetalles(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro registrado = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", LocalDate.of(2008, 8, 1),
                FormatoLibro.EPUB, new BigDecimal("19.90"));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        VBox vista = loader.load();
        BibliotecaController controlador = loader.getController();
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"));

        AtomicReference<Libro> abierto = new AtomicReference<>();
        controlador.alAbrirLibro(abierto::set);

        enHiloFx(() -> {
            // Attach to a Scene so the ScrollPane's skin realises its content
            // (without a Scene the grid is not part of the node tree).
            new Scene(vista, 1100, 800);
            vista.applyCss();
            Node tarjeta = vista.lookup(".book-card");
            assertNotNull(tarjeta, "deberia existir una tarjeta tras preparar la vista");
            tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                    MouseButton.PRIMARY, 1, false, false, false, false, false, false, false,
                    false, false, false, new PickResult(tarjeta, 5, 5)));
        });

        assertNotNull(abierto.get(), "el clic deberia abrir los detalles del libro");
        assertEquals(registrado.getId(), abierto.get().getId());
        assertEquals("Clean Code", abierto.get().getTitulo());
    }

    @Test
    @DisplayName("Details stack vertically in the narrow 600-wide viewport")
    void detallesSeApilanEnViewportAngosto(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent vista = loader.load();
        DetalleController controlador = loader.getController();
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"),
                libro, () -> { });

        StackPane portada = (StackPane) vista.lookup(".detalle-portada");
        VBox info = (VBox) vista.lookup(".detalle-info");
        if (portada == null) {
            dump("", vista);
            System.out.println("lookup todo: " + vista.lookupAll("*"));
        }
        assertNotNull(portada, "la portada de detalles debe existir");
        assertNotNull(info, "la columna de informacion debe existir");

        // Ventana de 600 px: el area de contenido queda en ~370 px -> la
        // informacion fluye debajo de la portada (wrapping del FlowPane).
        vista.resize(370, 800);
        vista.layout();
        assertTrue(info.getLayoutY() > portada.getLayoutY(),
                "con ~370 px la informacion debe quedar debajo de la portada");

        // Ventana de 1000 px: ~760 px de contenido -> lado a lado (§5).
        vista.resize(760, 800);
        vista.layout();
        assertTrue(info.getLayoutX() > portada.getLayoutX() + 200,
                "con ancho suficiente la informacion debe quedar a la derecha de la portada");
    }

    private void enHiloFx(Runnable accion) throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        AtomicReference<Throwable> fallo = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                accion.run();
            } catch (Throwable error) {
                fallo.set(error);
            } finally {
                listo.countDown();
            }
        });
        assertTrue(listo.await(10, TimeUnit.SECONDS), "la accion en el hilo FX no termino");
        if (fallo.get() != null) {
            if (fallo.get() instanceof Error error) {
                throw error;
            }
            if (fallo.get() instanceof Exception excepcion) {
                throw excepcion;
            }
            throw new IllegalStateException(fallo.get());
        }
    }

    private void dump(String prefijo, javafx.scene.Node nodo) {
        System.out.println(prefijo + nodo.getClass().getSimpleName()
                + " " + nodo.getStyleClass());
        if (nodo instanceof javafx.scene.Parent padre) {
            padre.getChildrenUnmodifiable().forEach(hijo -> dump(prefijo + "  ", hijo));
        }
    }

    private URL recurso(String ruta) {
        URL url = ViewLoadingTest.class.getResource(ruta);
        assertNotNull(url, "Recurso no encontrado: " + ruta);
        return url;
    }
}
