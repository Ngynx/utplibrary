package pe.edu.utp.libreriadigital.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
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
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.controller.BibliotecaController;
import pe.edu.utp.libreriadigital.controller.CarritoController;
import pe.edu.utp.libreriadigital.controller.CarritoModelo;
import pe.edu.utp.libreriadigital.controller.ComprasController;
import pe.edu.utp.libreriadigital.controller.DetalleController;
import pe.edu.utp.libreriadigital.controller.MainController;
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
        javafx.scene.Node campo = vista.lookup("#campoBusqueda");
        assertNotNull(campo, "el campo de busqueda debe existir");
        assertTrue(campo.getStyleClass().contains("search-field"),
                "el campo de busqueda debe tener la clase search-field");
    }

    @Test
    @DisplayName("biblioteca-view.fxml loads and creates its controller")
    void cargaVistaBiblioteca() throws Exception {
        FXMLLoader loader = new FXMLLoader(recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        Parent vista = loader.load();

        assertNotNull(vista);
        assertNotNull(loader.getController());
        javafx.scene.Node combo = vista.lookup("#ordenCombo");
        assertNotNull(combo, "el combo de orden debe existir");
        assertTrue(combo.getStyleClass().contains("orden-combo"),
                "el combo de orden debe tener la clase orden-combo");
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
    @DisplayName("carrito-view.fxml loads, shows empty state and totals with items")
    void cargaVistaCarrito(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");
        CarritoModelo carrito = new CarritoModelo();

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/carrito-view.fxml"));
        Parent vista = loader.load();
        CarritoController controlador = loader.getController();
        assertNotNull(controlador, "el controlador del carrito debe instanciarse");
        controlador.preparar(contexto, cliente, carrito, () -> { });

        // Estado vacío: mensaje visible y bloque de compra oculto.
        assertTrue(vista.lookup("#vacioLabel").isVisible(),
                "con el carrito vacio debe verse el mensaje de vacio");
        assertFalse(vista.lookup(".carrito-acciones").isVisible(),
                "con el carrito vacio el bloque de confirmar no se muestra");

        // Con un libro: filas, totales y confirmar visibles.
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        carrito.agregar(libro);
        controlador.refrescar();

        assertFalse(vista.lookup("#vacioLabel").isVisible(),
                "con items el mensaje de vacio desaparece");
        assertTrue(vista.lookup(".carrito-acciones").isVisible(),
                "con items el bloque de confirmar se muestra");

        // Scene + CSS so the ScrollPane realises its rows (see L11).
        new Scene(vista, 600, 1000);
        vista.applyCss();
        assertNotNull(vista.lookup(".carrito-item"),
                "debe existir una fila por item del carrito");

        Label subtotal = (Label) vista.lookup("#subtotalLabel");
        Label igv = (Label) vista.lookup("#igvLabel");
        Label total = (Label) vista.lookup("#totalLabel");
        assertTrue(subtotal.getText().contains("19.90"),
                "el subtotal debe mostrar 19.90: " + subtotal.getText());
        assertTrue(igv.getText().contains("3.58"),
                "el IGV del 18% debe mostrar 3.58: " + igv.getText());
        assertTrue(total.getText().contains("23.48"),
                "el total debe mostrar 23.48: " + total.getText());
    }

    @Test
    @DisplayName("Top bar cart button tracks items and opens the cart screen")
    void barraSuperiorCarrito(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        MainController controlador = loader.getController();
        controlador.preparar(contexto, cliente);

        // Scene + CSS: the library grid lives behind a ScrollPane (see L11).
        new Scene(vista, 1100, 800);
        vista.applyCss();

        Button botonCarrito = (Button) vista.lookup("#botonCarrito");
        assertNotNull(botonCarrito, "el boton de carrito debe estar en la barra superior");
        assertTrue(botonCarrito.getText().contains("0"),
                "con el carrito vacio el contador debe ser 0: " + botonCarrito.getText());

        // Abrir los detalles desde la tarjeta del libro.
        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta del libro debe existir");
        enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                MouseButton.PRIMARY, 1, false, false, false, false, false, false, false,
                false, false, false, new PickResult(tarjeta, 5, 5))));

        Node agregar = vista.lookup("#botonAgregarCarrito");
        assertNotNull(agregar, "los detalles deben ofrecer agregar al carrito");
        enHiloFx(() -> ((Button) agregar).fire());
        assertTrue(botonCarrito.getText().contains("1"),
                "el contador debe reflejar el articulo agregado: " + botonCarrito.getText());

        // El botón de la barra superior abre la vista del carrito.
        enHiloFx(botonCarrito::fire);
        assertNotNull(vista.lookup("#subtotalLabel"),
                "el carrito debe mostrarse en el area de contenido");
        assertEquals("Carrito", ((Label) vista.lookup("#tituloSeccion")).getText(),
                "el titulo de seccion debe ser Carrito");
    }

    @Test
    @DisplayName("compras-view shows purchases by role with title/price snapshots")
    void cargaVistaCompras(@TempDir Path directorio, @TempDir Path directorioVacio)
            throws Exception {
        // Estado vacío: una tienda sin compras.
        AppContext vacio = new AppContext(directorioVacio);
        FXMLLoader loaderVacia = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/compras-view.fxml"));
        Parent vista = loaderVacia.load();
        ComprasController controlador = loaderVacia.getController();
        assertNotNull(controlador, "el controlador de compras debe instanciarse");
        controlador.preparar(vacio, new Cliente("12345678", "Ana Torres", "987654321"),
                () -> { });
        assertTrue(vista.lookup("#comprasVacio").isVisible(),
                "sin compras debe verse el mensaje de vacio");

        // Tienda con dos compras de clientes distintos.
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        Cliente ana = new Cliente("12345678", "Ana Torres", "987654321");
        Cliente beto = new Cliente("23456789", "Beto Ramos", "998877665");
        contexto.getServicioCompras()
                .registrarCompra(ana, List.of(new ItemSolicitud(libro.getId(), 1)));
        contexto.getServicioCompras()
                .registrarCompra(beto, List.of(new ItemSolicitud(libro.getId(), 2)));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/compras-view.fxml"));
        vista = loader.load();
        controlador = loader.getController();
        controlador.preparar(contexto, ana, () -> { });

        assertFalse(vista.lookup("#comprasVacio").isVisible(),
                "con compras el mensaje de vacio desaparece");

        // Scene + CSS so the ScrollPane realises the cards (see L11).
        Scene escena = new Scene(vista, 900, 800);
        escena.getStylesheets().add(recurso("/styles/app.css").toExternalForm());
        vista.applyCss();

        assertEquals(1, vista.lookupAll(".compra").size(),
                "Ana solo ve sus propias compras");
        assertTrue(vista.lookup(".linea-titulo").toString().contains("Clean Code"),
                "la fila debe mostrar el titulo de la instantanea");
        Label fecha = (Label) vista.lookup(".compra-fecha");
        assertTrue(fecha.getText().matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}"),
                "la fecha debe ir dd/MM/yyyy HH:mm: " + fecha.getText());
        Label total = (Label) vista.lookup(".compra-total");
        assertTrue(total.getText().contains("23.48"),
                "el total de la compra de Ana debe ser 23.48: " + total.getText());

        // El administrador ve las compras de todos los clientes.
        controlador.preparar(contexto, admin, () -> { });
        vista.applyCss();
        assertEquals(2, vista.lookupAll(".compra").size(),
                "el administrador debe ver todas las compras");
    }

    @Test
    @DisplayName("Compras section in the sidebar opens the history and goes back")
    void seccionComprasEnBarraLateral(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        MainController controlador = loader.getController();
        controlador.preparar(contexto, cliente);

        Button botonCompras = (Button) vista.lookup("#botonCompras");
        assertNotNull(botonCompras, "la seccion Compras debe estar en la barra lateral");
        enHiloFx(botonCompras::fire);
        assertEquals("Compras", ((Label) vista.lookup("#tituloSeccion")).getText(),
                "el titulo de seccion debe ser Compras");
        assertNotNull(vista.lookup(".compras-root"),
                "la vista de compras debe ocupar el area de contenido");
        assertTrue(botonCompras.getStyleClass().contains("seleccionado"),
                "la seccion activa queda marcada en la barra lateral");

        // Volver restaura la biblioteca y la seleccion anterior.
        Button volver = (Button) vista.lookup("#botonVolver");
        enHiloFx(volver::fire);
        assertEquals("Biblioteca", ((Label) vista.lookup("#tituloSeccion")).getText(),
                "volver debe restaurar el titulo de biblioteca");
        assertTrue(((Button) vista.lookup("#botonTodos")).getStyleClass()
                .contains("seleccionado"),
                "volver debe restaurar la seleccion de la barra lateral");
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
                new CarritoModelo(), libro, () -> { });

        StackPane portada = (StackPane) vista.lookup(".detalle-portada");
        VBox info = (VBox) vista.lookup(".detalle-info");
        assertNotNull(portada, "la portada de detalles debe existir");
        assertNotNull(info, "la columna de informacion debe existir");

        // Scene + CSS: without them the cover keeps its content size instead
        // of the 220x308 that .detalle-portada declares.
        Scene escena = new Scene(vista, 600, 1000);
        escena.getStylesheets().add(recurso("/styles/app.css").toExternalForm());
        vista.applyCss();

        // Ventana de 600 px: el area de contenido queda en ~370 px -> la
        // informacion fluye debajo de la portada (wrapping del FlowPane).
        vista.resize(370, 800);
        vista.applyCss();
        vista.layout();
        assertTrue(info.getLayoutY() > portada.getLayoutY(),
                "con ~370 px la informacion debe quedar debajo de la portada");

        // Ventana de 1000 px: ~760 px de contenido -> lado a lado (§5).
        vista.resize(760, 800);
        vista.applyCss();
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

    private URL recurso(String ruta) {
        URL url = ViewLoadingTest.class.getResource(ruta);
        assertNotNull(url, "Recurso no encontrado: " + ruta);
        return url;
    }
}
