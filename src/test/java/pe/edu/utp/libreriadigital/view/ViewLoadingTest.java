package pe.edu.utp.libreriadigital.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.controller.BibliotecaController;
import pe.edu.utp.libreriadigital.controller.CarritoController;
import pe.edu.utp.libreriadigital.controller.CarritoModelo;
import pe.edu.utp.libreriadigital.controller.ComprasController;
import pe.edu.utp.libreriadigital.controller.ConfiguracionController;
import pe.edu.utp.libreriadigital.controller.DetalleController;
import pe.edu.utp.libreriadigital.controller.LectorController;
import pe.edu.utp.libreriadigital.controller.MainController;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.SeccionEpub;
import pe.edu.utp.libreriadigital.model.TamanoFuente;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.TipografiaLectura;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;
import pe.edu.utp.libreriadigital.service.EpubsDePrueba;
import pe.edu.utp.libreriadigital.service.ItemSolicitud;
import pe.edu.utp.libreriadigital.service.PdfsDePrueba;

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
    @DisplayName("The sort combo offers Última lectura and orders the grid by it")
    void ordenUltimaLecturaEnCombo(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro leidoViejo = contexto.getServicioLibros().registrar(admin, "Leido Viejo",
                "Autor", "Editorial", null, FormatoLibro.EPUB, new BigDecimal("10.00"));
        Libro leidoReciente = contexto.getServicioLibros().registrar(admin, "Leido Reciente",
                "Autor", "Editorial", null, FormatoLibro.EPUB, new BigDecimal("10.00"));
        contexto.getServicioLibros().registrar(admin, "Nunca Leido",
                "Autor", "Editorial", null, FormatoLibro.EPUB, new BigDecimal("10.00"));
        // Fechas distintas sobre las instancias en memoria del repositorio.
        contexto.getServicioLibros().listar(admin).stream()
                .filter(libro -> libro.getId().equals(leidoViejo.getId()))
                .findFirst().orElseThrow()
                .setFechaUltimaLectura(LocalDate.of(2026, 5, 1));
        contexto.getServicioLibros().listar(admin).stream()
                .filter(libro -> libro.getId().equals(leidoReciente.getId()))
                .findFirst().orElseThrow()
                .setFechaUltimaLectura(LocalDate.of(2026, 9, 1));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        Parent vista = loader.load();
        BibliotecaController controlador = loader.getController();
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"));

        @SuppressWarnings("unchecked")
        ComboBox<String> comboOrden = (ComboBox<String>) vista.lookup("#ordenCombo");
        assertTrue(comboOrden.getItems().contains("Última lectura"),
                "el combo de orden debe ofrecer Última lectura");

        enHiloFx(() -> comboOrden.setValue("Última lectura"));

        // Scene + CSS: the library grid lives behind a ScrollPane (see L11).
        new Scene(vista, 1100, 800);
        vista.applyCss();
        FlowPane cuadricula = (FlowPane) vista.lookup("#cuadricula");
        assertNotNull(cuadricula, "la cuadricula debe existir");
        List<String> titulos = cuadricula.getChildren().stream()
                .map(nodo -> ((Label) nodo.lookup(".book-title")).getText())
                .toList();
        assertEquals(List.of("Leido Reciente", "Leido Viejo", "Nunca Leido"), titulos,
                "el orden Última lectura rige la cuadricula");
    }

    @Test
    @DisplayName("Details offers the manual read toggle (S2)")
    void botonManualEstadoEnDetalles(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent vista = loader.load();
        DetalleController controlador = loader.getController();
        controlador.preparar(contexto, admin, new CarritoModelo(), libro,
                () -> { }, () -> { });

        Button boton = (Button) vista.lookup("#botonEstado");
        assertNotNull(boton, "el botón manual de estado debe existir");
        assertEquals("Marcar como leído.", boton.getText());

        enHiloFx(boton::fire);

        assertEquals("Estado de lectura: Leído",
                ((Label) vista.lookup("#estadoLabel")).getText());
        assertEquals("Marcar como sin leer.", boton.getText(),
                "tras marcar, el botón ofrece revertir");
        assertEquals(EstadoLectura.LEIDO, libro.getEstadoLectura());

        enHiloFx(boton::fire);

        assertEquals("Estado de lectura: Sin leer",
                ((Label) vista.lookup("#estadoLabel")).getText());
        assertEquals("Marcar como leído.", boton.getText());
        assertEquals(EstadoLectura.SIN_LEER, libro.getEstadoLectura());
    }

    @Test
    @DisplayName("The reader records opening and reaching the last section (S1)")
    void lectorActualizaEstadoDeLectura(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = EpubsDePrueba.crear(directorio.resolve("origen.epub"),
                EpubsDePrueba.capitulo("Capítulo uno", "Primer texto del libro."),
                EpubsDePrueba.capitulo("Capítulo dos", "Segundo texto del libro."));
        Libro libro = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Clean Code", "Robert C. Martin", "Prentice Hall", null,
                new BigDecimal("19.90"), "Un libro de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });

        // Scene + CSS: the library grid lives behind a ScrollPane (see L11).
        new Scene(vista, 1100, 800);
        vista.applyCss();
        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta del libro importado debe existir");
        enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                MouseButton.PRIMARY, 1, false, false, false, false, false, false, false,
                false, false, false, new PickResult(tarjeta, 5, 5))));
        enHiloFx(() -> ((Button) vista.lookup("#botonLeer")).fire());
        vista.applyCss();

        assertEquals(EstadoLectura.EN_LECTURA, libro.getEstadoLectura(),
                "abrir el lector registra EN_LECTURA");
        assertNotNull(libro.getFechaUltimaLectura(),
                "abrir el lector estampa la fecha de última lectura");

        Button siguiente = (Button) vista.lookup("#botonSiguiente");
        enHiloFx(siguiente::fire);

        assertEquals(EstadoLectura.LEIDO, libro.getEstadoLectura(),
                "llegar a la última sección registra LEIDO");
        assertNotNull(libro.getFechaUltimaLectura());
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
        controlador.preparar(contexto, cliente, () -> { });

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
    @DisplayName("The top-bar options menu offers Cerrar sesión and fires it")
    void cerrarSesionDesdeElMenuSuperior(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");
        AtomicReference<Boolean> cerro = new AtomicReference<>(false);

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente,
                () -> cerro.set(true));

        MenuButton botonOpciones = (MenuButton) vista.lookup("#botonOpciones");
        assertNotNull(botonOpciones, "la barra superior debe tener el menu de opciones");
        MenuItem cerrar = botonOpciones.getItems().stream()
                .filter(item -> "Cerrar sesión".equals(item.getText()))
                .findFirst()
                .orElseThrow();
        assertFalse(cerro.get(), "antes de usarlo la sesion sigue abierta");

        enHiloFx(cerrar::fire);

        assertTrue(cerro.get(), "cerrar sesión debe invocar la navegación de salida");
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
        assertTrue(vista.lookup("#vacioLabel").isVisible(),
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

        assertFalse(vista.lookup("#vacioLabel").isVisible(),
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
        controlador.preparar(contexto, cliente, () -> { });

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

        // Desde Compras, un item de biblioteca tambien devuelve el contenido.
        enHiloFx(botonCompras::fire);
        Button botonRecientes = (Button) vista.lookup("#botonRecientes");
        enHiloFx(botonRecientes::fire);
        assertNull(vista.lookup(".compras-root"),
                "elegir una seccion de biblioteca debe volver a mostrar la biblioteca");
        assertTrue(botonRecientes.getStyleClass().contains("seleccionado"),
                "la seccion elegida debe quedar marcada");
    }

    @Test
    @DisplayName("Collection view supports rename, add, remove and delete")
    void gestionDeColeccionesEnLaVista(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro cleanCode = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        Libro efectivo = contexto.getServicioLibros().registrar(admin, "Código Efectivo",
                "Kent Beck", "Addison-Wesley", null, FormatoLibro.EPUB,
                new BigDecimal("25.00"));
        Cliente ana = new Cliente("12345678", "Ana Torres", "987654321");
        Coleccion coleccion = contexto.getServicioColecciones().crear(ana, "Lecturas");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        Parent vista = loader.load();
        BibliotecaController controlador = loader.getController();
        controlador.preparar(contexto, ana);

        Node acciones = vista.lookup("#accionesColeccion");
        assertNotNull(acciones, "la barra de gestion de coleccion debe existir");
        assertFalse(acciones.isVisible(), "oculta en la vista de biblioteca");

        controlador.mostrarColeccion(coleccion);
        assertTrue(acciones.isVisible(), "visible al ver una coleccion");

        List<Coleccion> avisos = new ArrayList<>();
        controlador.alCambiarColeccion(avisos::add);

        // Agregar libros (la accion pura; el selector es un dialogo fino).
        controlador.agregarLibrosA(List.of(cleanCode, efectivo));
        assertEquals(2, contexto.getServicioColecciones()
                .buscarPara(ana, coleccion.getId()).orElseThrow().getIdsLibros().size(),
                "agregar debe incorporar ambos libros");
        assertEquals(1, avisos.size(), "agregar avisa al shell");

        // Lista vacia: no-op sin aviso (Cancelar no debe refrescar de mas).
        controlador.agregarLibrosA(List.of());
        assertEquals(1, avisos.size(), "una seleccion vacia no notifica cambio");

        // Quitar libros.
        controlador.quitarLibrosDe(List.of(cleanCode));
        assertEquals(1, contexto.getServicioColecciones()
                .buscarPara(ana, coleccion.getId()).orElseThrow().getIdsLibros().size(),
                "quitar debe dejar solo el libro restante");
        assertEquals(2, avisos.size(), "quitar avisa al shell");

        // Renombrar: servicio, encabezado interno y aviso.
        controlador.renombrarColeccion("Favoritas de Ana");
        assertEquals("Favoritas de Ana", contexto.getServicioColecciones()
                .buscarPara(ana, coleccion.getId()).orElseThrow().getNombre(),
                "renombrar debe persistir el nuevo nombre");
        assertEquals("Favoritas de Ana",
                ((Label) vista.lookup("#tituloSeccion")).getText(),
                "el encabezado de la vista debe mostrar el nuevo nombre");
        assertEquals(3, avisos.size(), "renombrar avisa al shell");

        // Eliminar: se va de la coleccion, el shell recibe null.
        controlador.eliminarColeccion();
        assertTrue(contexto.getServicioColecciones()
                .buscarPara(ana, coleccion.getId()).isEmpty(),
                "eliminar debe borrar la coleccion");
        assertNull(avisos.get(3), "eliminar avisa con null para volver a la biblioteca");
        assertFalse(acciones.isVisible(), "sin coleccion la barra de gestion se oculta");
    }

    @Test
    @DisplayName("Import buttons are visible only to administrators")
    void botonesDeImportacionSoloParaAdmin(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador carlos = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Cliente ana = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader adminLoader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vistaAdmin = adminLoader.load();
        adminLoader.<MainController>getController().preparar(contexto, carlos, () -> { });
        Node importar = vistaAdmin.lookup("#botonImportar");
        assertNotNull(importar, "la barra superior debe tener el boton importar");
        assertTrue(importar.isVisible(), "el administrador ve importar en la barra superior");
        Node importarVacio = vistaAdmin.lookup("#botonImportarVacio");
        assertNotNull(importarVacio, "el estado vacio debe tener el boton importar");
        assertTrue(importarVacio.isVisible(),
                "con el catalogo vacio el administrador ve importar");

        FXMLLoader clienteLoader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vistaCliente = clienteLoader.load();
        clienteLoader.<MainController>getController().preparar(contexto, ana, () -> { });
        assertFalse(vistaCliente.lookup("#botonImportar").isVisible(),
                "el cliente no ve importar en la barra superior");
        assertFalse(vistaCliente.lookup("#botonImportarVacio").isVisible(),
                "el cliente no ve importar en el estado vacio");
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
                new CarritoModelo(), libro, () -> { }, () -> { });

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

    @Test
    @DisplayName("Configuration screen exposes the five preference groups (DESIGN §11)")
    void pantallaDeConfiguracionExponeLosCincoGrupos(@TempDir Path directorio)
            throws Exception {
        AppContext contexto = new AppContext(directorio);
        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/configuracion-view.fxml"));
        Parent vista = loader.load();
        ConfiguracionController controlador = loader.getController();
        assertNotNull(controlador, "el controlador de configuracion debe instanciarse");
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"),
                () -> { }, tema -> { }, tamano -> { });

        // Los cinco grupos de DESIGN §11.
        ComboBox<?> tema = (ComboBox<?>) vista.lookup("#temaCombo");
        assertNotNull(tema, "Tema visual");
        assertEquals(List.of("Claro", "Oscuro"), tema.getItems(),
                "el combo de tema ofrece claro y oscuro");
        ComboBox<?> tamano = (ComboBox<?>) vista.lookup("#tamanoCombo");
        assertNotNull(tamano, "Tamano predeterminado de fuente");
        assertEquals(List.of("Pequeño (13 px)", "Normal (15 px)",
                "Grande (17 px)", "Muy grande (19 px)"), tamano.getItems(),
                "el combo de tamano ofrece los cuatro preset");
        ComboBox<?> tipografia = (ComboBox<?>) vista.lookup("#tipografiaCombo");
        assertNotNull(tipografia, "Tipografia de lectura");
        assertEquals(List.of("Serif", "Sans-serif", "Monoespaciada"),
                tipografia.getItems(), "el combo de tipografia ofrece las tres familias");
        assertNotNull(vista.lookup("#progresoCheck"), "Preferencias de visualizacion");
        ComboBox<?> vistaInicial = (ComboBox<?>) vista.lookup("#vistaCombo");
        assertNotNull(vistaInicial, "Configuracion de biblioteca");
        assertEquals(List.of("Todos los libros", "Recientes", "Favoritos", "Descargados",
                "Leídos", "No leídos"),
                vistaInicial.getItems(), "el combo de vista inicial ofrece las secciones");
        assertNotNull(vista.lookup("#botonVolver"),
                "la pantalla debe poder volver a la biblioteca");

        // Los controles arrancan con los valores almacenados.
        assertEquals("Claro", tema.getValue(), "el tema almacenado es el default");
        assertEquals("Normal (15 px)", tamano.getValue(), "el tamano default");
        assertEquals("Serif", tipografia.getValue(), "la tipografia default");
        assertTrue(((CheckBox) vista.lookup("#progresoCheck")).isSelected(),
                "el progreso se muestra por defecto");
        assertEquals("Todos los libros", vistaInicial.getValue(), "la vista default");
    }

    @Test
    @DisplayName("Changing preferences applies them live and persists them")
    void cambiosEnConfiguracionSeAplicanYPersisten(@TempDir Path directorio)
            throws Exception {
        AppContext contexto = new AppContext(directorio);
        AtomicReference<TemaVisual> temaAplicado = new AtomicReference<>();
        AtomicReference<TamanoFuente> tamanoAplicado = new AtomicReference<>();
        AtomicReference<Boolean> volvio = new AtomicReference<>(false);

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/configuracion-view.fxml"));
        Parent vista = loader.load();
        ConfiguracionController controlador = loader.getController();
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"),
                () -> volvio.set(true), temaAplicado::set, tamanoAplicado::set);

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#temaCombo")).setValue("Oscuro"));
        assertEquals(TemaVisual.OSCURO, temaAplicado.get(),
                "elegir oscuro debe aplicar el tema en el shell");
        assertEquals(TemaVisual.OSCURO, contexto.getServicioPreferencias().obtener().getTema(),
                "el tema elegido debe persistir en preferencias.xml");

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#tamanoCombo"))
                .setValue("Grande (17 px)"));
        assertEquals(TamanoFuente.GRANDE, tamanoAplicado.get(),
                "elegir grande debe aplicar el tamano en el shell");
        assertEquals(TamanoFuente.GRANDE,
                contexto.getServicioPreferencias().obtener().getTamanoFuente(),
                "el tamano elegido debe persistir");

        enHiloFx(() -> ((CheckBox) vista.lookup("#progresoCheck")).setSelected(false));
        assertFalse(contexto.getServicioPreferencias().obtener().isMostrarProgreso(),
                "la preferencia de visualizacion debe persistir");

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#tipografiaCombo"))
                .setValue("Monoespaciada"));
        assertEquals(TipografiaLectura.MONO,
                contexto.getServicioPreferencias().obtener().getTipografiaLectura(),
                "la tipografia de lectura debe persistir (consumida por el lector T9)");

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#vistaCombo"))
                .setValue("Favoritos"));
        assertEquals(VistaBiblioteca.FAVORITOS,
                contexto.getServicioPreferencias().obtener().getVistaInicial(),
                "la vista inicial debe persistir");

        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        assertTrue(volvio.get(), "volver debe notificar al shell");
    }

    @Test
    @DisplayName("The default library view preference applies at startup")
    void vistaInicialPredeterminadaSeAplicaAlArrancar(@TempDir Path directorio)
            throws Exception {
        AppContext contexto = new AppContext(directorio);
        contexto.getServicioPreferencias().guardar(
                Preferencias.porDefecto().conVistaInicial(VistaBiblioteca.RECIENTES));

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto,
                new Cliente("12345678", "Ana Torres", "987654321"), () -> { });

        assertEquals("Recientes", ((Label) vista.lookup("#tituloSeccion")).getText(),
                "la vista inicial predeterminada define la seccion al arrancar");
        assertTrue(((Button) vista.lookup("#botonRecientes")).getStyleClass()
                .contains("seleccionado"),
                "el item de la vista inicial debe quedar marcado");
    }

    @Test
    @DisplayName("Leídos and No leídos sidebar views switch the section title")
    void vistasLeidosYNoLeidosEnSidebar(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto,
                new Cliente("12345678", "Ana Torres", "987654321"), () -> { });

        enHiloFx(() -> ((Button) vista.lookup("#botonLeidos")).fire());
        assertEquals("Leídos", ((Label) vista.lookup("#tituloSeccion")).getText());

        enHiloFx(() -> ((Button) vista.lookup("#botonNoLeidos")).fire());
        assertEquals("No leídos", ((Label) vista.lookup("#tituloSeccion")).getText());
    }

    @Test
    @DisplayName("The display preference toggles the reading-progress bar on cards")
    void preferenciaDeProgresoControlaLaBarraEnTarjetas(@TempDir Path directorio)
            throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        contexto.getServicioLibros().setEstadoLectura(admin, libro.getId(),
                EstadoLectura.EN_LECTURA);

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        Parent vista = loader.load();
        BibliotecaController controlador = loader.getController();
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"));

        new Scene(vista, 1100, 800);
        vista.applyCss();
        assertNotNull(vista.lookup(".book-progress"),
                "con la preferencia activa la barra de progreso se muestra");

        contexto.getServicioPreferencias().guardar(
                Preferencias.porDefecto().conMostrarProgreso(false));
        enHiloFx(controlador::actualizar);
        vista.applyCss();
        assertNull(vista.lookup(".book-progress"),
                "con la preferencia desactivada la barra no se muestra");
    }

    @Test
    @DisplayName("The top-bar theme toggle applies and persists the preference")
    void alternarTemaPersisteLaPreferencia(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto,
                new Cliente("12345678", "Ana Torres", "987654321"), () -> { });

        assertEquals(TemaVisual.CLARO, contexto.getServicioPreferencias().obtener().getTema(),
                "la aplicacion arranca en el tema claro");

        Button botonTema = (Button) vista.lookup("#botonTema");
        enHiloFx(botonTema::fire);
        assertEquals(TemaVisual.OSCURO,
                contexto.getServicioPreferencias().obtener().getTema(),
                "el toggle de la barra superior debe persistir el tema");
        assertTrue(vista.getStyleClass().contains("tema-oscuro"),
                "el toggle debe aplicar la clase de tema a la raiz");
        assertEquals("Modo claro", botonTema.getText(),
                "el texto del toggle refleja el tema activo");

        enHiloFx(botonTema::fire);
        assertEquals(TemaVisual.CLARO,
                contexto.getServicioPreferencias().obtener().getTema(),
                "un segundo toggle vuelve al tema claro y lo persiste");
    }

    @Test
    @DisplayName("Details' Leer ahora opens the reader and sections navigate (DESIGN §6)")
    void abrirLectorDesdeDetallesYNavegarSecciones(@TempDir Path directorio)
            throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = EpubsDePrueba.crear(directorio.resolve("origen.epub"),
                EpubsDePrueba.capitulo("Capítulo uno", "Primer texto del libro."),
                EpubsDePrueba.capitulo("Capítulo dos", "Segundo texto del libro."));
        contexto.getServicioLibros().registrarImportado(admin, origen, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, new BigDecimal("19.90"),
                "Un libro de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });

        // Scene + CSS: the library grid lives behind a ScrollPane (see L11).
        new Scene(vista, 1100, 800);
        vista.applyCss();

        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta del libro importado debe existir");
        enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                MouseButton.PRIMARY, 1, false, false, false, false, false, false, false,
                false, false, false, new PickResult(tarjeta, 5, 5))));

        Node leer = vista.lookup("#botonLeer");
        assertNotNull(leer, "los detalles de un EPUB importado ofrecen Leer ahora");
        assertTrue(leer.isVisible(), "Leer ahora debe verse para un EPUB con archivo");
        enHiloFx(() -> ((Button) leer).fire());

        // Scene + CSS after the swap: the reader's ScrollPane only realises
        // its content (the TextFlow with the reading text) once it has a
        // skin, so a fresh applyCss is required (same gotcha as L11/L13).
        vista.applyCss();

        assertNotNull(vista.lookup(".lector-root"),
                "el lector debe ocupar el area de contenido");
        assertEquals("Lector", ((Label) vista.lookup("#tituloSeccion")).getText());
        assertEquals("Clean Code", ((Label) vista.lookup("#tituloLibro")).getText(),
                "la barra del lector muestra el titulo del libro (§6.1)");
        Text texto = (Text) vista.lookup("#textoLectura");
        assertNotNull(texto, "el area de lectura debe existir tras aplicar CSS");
        assertTrue(texto.getText().contains("Primer texto"),
                "la primera seccion se muestra: " + texto.getText());

        Button anterior = (Button) vista.lookup("#botonAnterior");
        Button siguiente = (Button) vista.lookup("#botonSiguiente");
        Label seccion = (Label) vista.lookup("#seccionLabel");
        ProgressBar barra = (ProgressBar) vista.lookup("#progresoBarra");
        assertTrue(anterior.isDisable(), "en la primera seccion no hay anterior");
        assertFalse(siguiente.isDisable());
        assertEquals("Sección 1 de 2", seccion.getText());
        assertEquals(0.5, barra.getProgress(), 0.01,
                "el indicador de progreso refleja la seccion actual");

        enHiloFx(siguiente::fire);
        assertTrue(texto.getText().contains("Segundo texto"),
                "siguiente avanza a la segunda seccion: " + texto.getText());
        assertEquals("Sección 2 de 2", seccion.getText());
        assertEquals(1.0, barra.getProgress(), 0.01);
        assertTrue(siguiente.isDisable(), "en la ultima seccion no hay siguiente");
        assertFalse(anterior.isDisable());

        enHiloFx(anterior::fire);
        assertTrue(texto.getText().contains("Primer texto"),
                "anterior vuelve a la primera seccion");

        // §6.1: regresar a la biblioteca, no a los detalles.
        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        assertNotNull(vista.lookup(".book-card"),
                "volver debe regresar a la biblioteca");
    }

    @Test
    @DisplayName("PDF opens the reader with real pages, navigation and zoom (fase 10 S1/S2)")
    void lectorPdfAbrePaginasNavegaYZoom(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = PdfsDePrueba.escribir(directorio.resolve("origen.pdf"), 2);
        Libro pdf = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Attention is all you need", "Autor", "Editorial", null,
                new BigDecimal("10.00"), "Un PDF de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });
        new Scene(vista, 1100, 800);
        vista.applyCss();

        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta del PDF importado debe existir");
        enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                MouseButton.PRIMARY, 1, false, false, false, false, false, false, false,
                false, false, false, new PickResult(tarjeta, 5, 5))));

        Node leer = vista.lookup("#botonLeer");
        assertNotNull(leer, "los detalles de un PDF importado ofrecen Leer ahora");
        assertTrue(leer.isVisible(), "Leer ahora debe verse para un PDF con archivo");
        enHiloFx(() -> ((Button) leer).fire());
        vista.applyCss();

        assertNotNull(vista.lookup(".lector-root"),
                "el lector PDF debe ocupar el area de contenido");
        Label seccion = (Label) vista.lookup("#seccionLabel");
        ProgressBar barra = (ProgressBar) vista.lookup("#progresoBarra");
        Button anterior = (Button) vista.lookup("#botonAnterior");
        Button siguiente = (Button) vista.lookup("#botonSiguiente");
        assertEquals("Página 1 de 2", seccion.getText(),
                "el modo PDF etiqueta páginas, no secciones");
        assertEquals(0.5, barra.getProgress(), 0.01,
                "el progreso refleja la página actual");
        assertTrue(anterior.isDisable(), "en la página 1 no hay anterior");
        assertFalse(siguiente.isDisable());

        ImageView imagen = (ImageView) vista.lookup("#imagenLectura");
        assertNotNull(imagen, "el area de página del modo PDF debe existir");
        // Rendering is asynchronous (background thread, FX swap): wait for it.
        double ancho100 = esperarImagenPresente(imagen);
        assertTrue(ancho100 > 0, "el render tiene ancho real");

        // El panel de personalización muestra zoom y oculta tipografía (S3).
        enHiloFx(() -> ((Button) vista.lookup("#botonPersonalizar")).fire());
        assertTrue(vista.lookup("#controlesPersonalizacion").isVisible(),
                "Personalizar muestra los controles en el modo PDF");
        assertTrue(vista.lookup("#zoomContenedor").isVisible(),
                "el PDF muestra el control de zoom");
        assertFalse(vista.lookup("#fuenteContenedor").isVisible(),
                "el PDF oculta la tipografía (fijo por diseño)");
        assertFalse(vista.lookup("#margenesContenedor").isVisible(),
                "el PDF oculta los márgenes (la página ya tiene su tamaño)");

        // 200 % vuelve a renderizar la página al doble de ancho (nítido).
        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#zoomCombo"))
                .setValue("200%"));
        double ancho200 = esperarAnchoImagen(imagen, ancho100 * 2);
        assertEquals(ancho100 * 2, ancho200, 1.0,
                "el zoom 200% duplica el ancho del render");

        enHiloFx(siguiente::fire);
        assertEquals("Página 2 de 2", seccion.getText(),
                "siguiente avanza a la última página");
        assertEquals(1.0, barra.getProgress(), 0.01);
        assertTrue(siguiente.isDisable(), "en la última página no hay siguiente");
        assertFalse(anterior.isDisable());
        assertEquals(EstadoLectura.LEIDO,
                contexto.getRepositorioLibros().buscarPorId(pdf.getId())
                        .orElseThrow().getEstadoLectura(),
                "la última página registra LEIDO con fechaUltimaLectura (S5)");

        enHiloFx(anterior::fire);
        assertEquals("Página 1 de 2", seccion.getText(),
                "anterior vuelve a la página inicial");

        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        assertNotNull(vista.lookup(".book-card"),
                "volver debe regresar a la biblioteca");
    }

    @Test
    @DisplayName("Reader personalisation: size, type, spacing, theme, margins (§6.2)")
    void personalizacionDelLector(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Libro libro = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        libro.setRutaArchivo("libros/clean.epub");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/lector-view.fxml"));
        Parent vista = loader.load();
        LectorController controlador = loader.getController();
        assertNotNull(controlador, "el controlador del lector debe instanciarse");
        controlador.preparar(contexto, new Cliente("12345678", "Ana Torres", "987654321"),
                libro, List.of(
                new SeccionEpub("Uno", "Texto de lectura."),
                new SeccionEpub("Dos", "Otro texto.")), () -> { });

        new Scene(vista, 1000, 800);
        vista.applyCss();

        Text texto = (Text) vista.lookup("#textoLectura");
        assertTrue(texto.getStyle().contains("15px"),
                "arranca con el tamano por defecto de las preferencias: "
                        + texto.getStyle());
        assertTrue(texto.getStyle().contains("Georgia"),
                "arranca con la tipografia serif por defecto: " + texto.getStyle());

        Node controles = vista.lookup("#controlesPersonalizacion");
        assertNotNull(controles, "el panel de personalizacion debe existir");
        assertFalse(controles.isVisible(),
                "los controles son discretos: ocultos al entrar (§6.3)");
        enHiloFx(() -> ((Button) vista.lookup("#botonPersonalizar")).fire());
        assertTrue(controles.isVisible(), "el boton muestra los controles");

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#fuenteCombo"))
                .setValue("Grande (17 px)"));
        assertTrue(texto.getStyle().contains("17px"), texto.getStyle());

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#tipografiaCombo"))
                .setValue("Monoespaciada"));
        assertTrue(texto.getStyle().contains("Menlo"), texto.getStyle());

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#interlineadoCombo"))
                .setValue("Amplio (1.8)"));
        assertTrue(texto.getStyle().contains("1.8"), texto.getStyle());

        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#temaLectorCombo"))
                .setValue("Sepia"));
        assertTrue(vista.getStyleClass().contains("lector-sepia"),
                "el tema sepia se aplica a la raiz: " + vista.getStyleClass());
        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#temaLectorCombo"))
                .setValue("Oscuro"));
        assertTrue(vista.getStyleClass().contains("lector-oscuro"),
                "el tema oscuro se aplica a la raiz: " + vista.getStyleClass());

        TextFlow flujo = (TextFlow) vista.lookup("#lecturaFlujo");
        enHiloFx(() -> ((ComboBox<String>) vista.lookup("#margenesCombo"))
                .setValue("Estrecho"));
        assertEquals(760.0, flujo.getMaxWidth(), 0.01,
                "los margenes estrechos amplian el ancho de lectura");

        Node zoomContenedor = vista.lookup("#zoomContenedor");
        assertNotNull(zoomContenedor, "el control de zoom existe en el FXML");
        assertFalse(zoomContenedor.isVisible(),
                "EPUB no muestra zoom: su ancho lo da el margen (fase 10 S3)");
    }

    @Test
    @DisplayName("Leer ahora appears for imported EPUB and PDF files (fase 10 S1)")
    void botonLeerApareceParaArchivosImportados(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        // Sin archivo importado no hay nada que leer.
        Libro sinArchivo = contexto.getServicioLibros().registrar(admin, "Clean Code",
                "Robert C. Martin", "Prentice Hall", null, FormatoLibro.EPUB,
                new BigDecimal("19.90"));
        FXMLLoader primer = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent primera = primer.load();
        primer.<DetalleController>getController().preparar(contexto, cliente,
                new CarritoModelo(), sinArchivo, () -> { }, () -> { });
        Node leerSinArchivo = primera.lookup("#botonLeer");
        assertNotNull(leerSinArchivo, "el boton existe en el FXML");
        assertFalse(leerSinArchivo.isVisible(),
                "sin archivo importado no se ofrece leer");

        // Un EPUB importado si ofrece leer.
        Path origen = EpubsDePrueba.crear(directorio.resolve("libro.epub"),
                EpubsDePrueba.capitulo("Uno", "Texto."));
        Libro epub = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Clean Code II", "Robert C. Martin", "Prentice Hall", null,
                new BigDecimal("19.90"), "Otro libro.");
        FXMLLoader segundo = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent segunda = segundo.load();
        segundo.<DetalleController>getController().preparar(contexto, cliente,
                new CarritoModelo(), epub, () -> { }, () -> { });
        assertTrue(segunda.lookup("#botonLeer").isVisible(),
                "un EPUB importado ofrece Leer ahora");

        // Un PDF importado tambien ofrece leer (fase 10, S1).
        Libro pdf = contexto.getServicioLibros().registrar(admin, "Documento",
                "Autor", "Editorial", null, FormatoLibro.PDF,
                new BigDecimal("10.00"));
        pdf.setRutaArchivo("libros/doc.pdf");
        FXMLLoader tercero = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/detalles-view.fxml"));
        Parent tercera = tercero.load();
        tercero.<DetalleController>getController().preparar(contexto, cliente,
                new CarritoModelo(), pdf, () -> { }, () -> { });
        assertTrue(tercera.lookup("#botonLeer").isVisible(),
                "un PDF importado ofrece Leer ahora (fase 10 S1)");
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

    /**
     * Waits for the asynchronous PDF render to publish an image and returns
     * its width. Reads the view on the FX thread (safe publication), polls
     * from the test thread.
     */
    private double esperarImagenPresente(ImageView imagen) throws Exception {
        long limite = System.currentTimeMillis() + 5000;
        while (true) {
            AtomicReference<Double> ancho = new AtomicReference<>(null);
            enHiloFx(() -> {
                if (imagen.getImage() != null) {
                    ancho.set(imagen.getImage().getWidth());
                }
            });
            if (ancho.get() != null && ancho.get() > 0) {
                return ancho.get();
            }
            if (System.currentTimeMillis() > limite) {
                fail("la pagina PDF no se renderizo a tiempo");
            }
            Thread.sleep(20);
        }
    }

    /** Waits until the async render reaches the expected width (zoom/page). */
    private double esperarAnchoImagen(ImageView imagen, double anchoEsperado)
            throws Exception {
        long limite = System.currentTimeMillis() + 5000;
        while (true) {
            AtomicReference<Double> ancho = new AtomicReference<>(null);
            enHiloFx(() -> {
                if (imagen.getImage() != null) {
                    ancho.set(imagen.getImage().getWidth());
                }
            });
            if (ancho.get() != null
                    && Math.abs(ancho.get() - anchoEsperado) < 0.5) {
                return ancho.get();
            }
            if (System.currentTimeMillis() > limite) {
                fail("la imagen de página no alcanzó el ancho "
                        + anchoEsperado + " (actual " + ancho.get() + ")");
            }
            Thread.sleep(20);
        }
    }

    private URL recurso(String ruta) {
        URL url = ViewLoadingTest.class.getResource(ruta);
        assertNotNull(url, "Recurso no encontrado: " + ruta);
        return url;
    }
}
