package pe.edu.utp.libreriadigital.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.stage.Window;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.controller.MainController;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;
import pe.edu.utp.libreriadigital.service.EpubsDePrueba;

/**
 * S1: a persistence failure while opening the reader shows one error dialog,
 * leaves the reader usable, and never corrupts the data file.
 */
class LectorFalloPersistenciaTest {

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
        if (!listo.await(20, TimeUnit.SECONDS)) {
            throw new AssertionError("accion FX no termino en 20 s (hilo FX bloqueado)");
        }
        if (fallo.get() != null) {
            throw new IllegalStateException(fallo.get());
        }
    }

    private URL recurso(String ruta) {
        URL url = LectorFalloPersistenciaTest.class.getResource(ruta);
        assertNotNull(url, "recurso no encontrado: " + ruta);
        return url;
    }

    @Test
    @DisplayName("Fallo de persistencia al abrir el lector no lo bloquea")
    void falloDePersistenciaNoBloqueaElLector(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = EpubsDePrueba.crear(directorio.resolve("origen.epub"),
                EpubsDePrueba.capitulo("Capitulo uno", "Primer texto."),
                EpubsDePrueba.capitulo("Capitulo dos", "Segundo texto."));
        Libro libro = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Fallo", "Autor", "Editorial", null, new BigDecimal("10.00"), "desc");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });
        new Scene(vista, 1100, 800);
        vista.applyCss();
        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta debe existir");

        // Fuerza el fallo: el directorio de datos pierde permiso de escritura.
        Set<PosixFilePermission> permisosOriginales =
                Files.getPosixFilePermissions(directorio);
        Files.setPosixFilePermissions(directorio, EnumSet.of(
                PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));
        try {
            enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED,
                    5, 5, 5, 5, MouseButton.PRIMARY, 1, false, false, false, false, false,
                    false, false, false, false, false, new PickResult(tarjeta, 5, 5))));

            // "Leer ahora." en el hilo FX sin esperar: preparar() queda en el
            // diálogo de error (showAndWait anida un bucle de eventos).
            Platform.runLater(() -> {
                vista.applyCss();
                ((Button) vista.lookup("#botonLeer")).fire();
            });

            AtomicReference<Window> dialogo = new AtomicReference<>();
            long limite = System.currentTimeMillis() + 8000;
            while (System.currentTimeMillis() < limite && dialogo.get() == null) {
                Platform.runLater(() -> {
                    for (Window ventana : Window.getWindows()) {
                        if (ventana.isShowing()) {
                            dialogo.compareAndSet(null, ventana);
                            return;
                        }
                    }
                });
                Thread.sleep(100);
            }
            Window ventana = dialogo.get();
            assertNotNull(ventana, "S1: debe mostrarse un dialogo de error");
            enHiloFx(ventana::hide);

            // El hilo FX queda libre y el lector sigue usable.
            enHiloFx(() -> vista.applyCss());
            assertNotNull(vista.lookup("#textoLectura"),
                    "S1: el lector debe quedar usable tras el fallo");
            assertNotNull(vista.lookup("#botonSiguiente"),
                    "S1: la navegacion del lector debe existir");

            // El disco no cambio: la escritura fallo y el archivo quedo integro.
            Libro enDisco = new RepositorioXml<>(directorio.resolve("libros.xml"),
                    new LibroConversor()).buscarPorId(libro.getId()).orElseThrow();
            assertEquals(EstadoLectura.SIN_LEER, enDisco.getEstadoLectura(),
                    "S1: el archivo no cambia si la escritura fallo");
            assertEquals(null, enDisco.getFechaUltimaLectura(),
                    "S1: la fecha no se persiste si la escritura fallo");
        } finally {
            Files.setPosixFilePermissions(directorio, permisosOriginales);
        }
    }
}
