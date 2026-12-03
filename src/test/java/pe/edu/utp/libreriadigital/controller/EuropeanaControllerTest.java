package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.ExternalBook;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.service.EuropeanaApiClient;
import pe.edu.utp.libreriadigital.service.EuropeanaService;

/**
 * T4 (fase 11, S4-S7): the Europeana screen — FXML structure, async search
 * against a fake local server (never the real API, S7), pagination,
 * detail panel and end-to-end metadata import through the injected
 * {@link BookImportService}.
 */
class EuropeanaControllerTest {

    private static final String UN_RESULTADO = """
            {"success":true,"totalResults":1,"items":[{
              "id":"/90462/text/1","type":"TEXT",
              "title":["Don Quijote de la Mancha"],
              "dcCreator":["Miguel de Cervantes"],
              "dcDescription":["Primera edición"],
              "year":"1605","language":["es"],
              "edmIsShownAt":["https://biblioteca.example/q"],
              "provider":["Biblioteca Nacional"]
            }]}
            """;

    private static final String CUARENTA_Y_CINCO = """
            {"success":true,"totalResults":45,"items":[{
              "id":"/90462/text/1","type":"TEXT",
              "title":["Don Quijote de la Mancha"],
              "dcCreator":["Miguel de Cervantes"],
              "year":"1605"
            }]}
            """;

    @TempDir
    Path directorio;

    private AppContext contexto;
    private HttpServer servidor;
    private String baseUrl;
    private final AtomicReference<String> ultimoStart = new AtomicReference<>();
    private volatile String cuerpo = UN_RESULTADO;
    private volatile int codigo = 200;
    private Usuario admin;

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

    // No @AfterAll Platform.exit() here: this class runs before the view
    // package (alphabetical order), and only ViewLoadingTest — the last FX
    // class — owns the final toolkit shutdown. Exiting twice (or too early)
    // leaves later FX tests with a dead Glass toolkit.

    @BeforeEach
    void configurar() throws Exception {
        contexto = new AppContext(directorio);
        admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        ultimoStart.set(null);
        cuerpo = UN_RESULTADO;
        codigo = 200;
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/record/v2/search.json", intercambio -> {
            String consulta = intercambio.getRequestURI().getQuery();
            if (consulta != null) {
                for (String par : consulta.split("&")) {
                    String[] claveValor = par.split("=", 2);
                    if (claveValor.length == 2 && "start".equals(claveValor[0])) {
                        ultimoStart.set(claveValor[1]);
                    }
                }
            }
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type",
                    "application/json;charset=utf-8");
            intercambio.sendResponseHeaders(codigo, bytes.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(bytes);
            }
        });
        servidor.start();
        baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void apagarServidor() {
        servidor.stop(0);
    }

    @Test
    @DisplayName("europeana-view.fxml loads and starts in its initial state")
    void laVistaCargaConSusControles() throws Exception {
        AtomicBoolean volvio = new AtomicBoolean(false);
        Cargado cargado = cargar(() -> volvio.set(true));

        assertNotNull(cargado.controlador());
        assertNotNull(cargado.vista().lookup("#campoBusqueda"));
        assertNotNull(cargado.vista().lookup("#botonBuscar"));
        assertNotNull(cargado.vista().lookup("#cuadriculaResultados"));
        enHiloFx(() -> {
            Label estado = (Label) cargado.vista().lookup("#etiquetaEstado");
            assertTrue(estado.isVisible(), "el estado inicial debe verse");
            ScrollPane scroll = (ScrollPane) cargado.vista().lookup("#scrollResultados");
            assertFalse(scroll.isVisible(), "sin resultados aún no hay lista");
            Label error = (Label) cargado.vista().lookup("#etiquetaError");
            assertFalse(error.isVisible(), "sin error no debe verse el aviso");
            ((Button) cargado.vista().lookup("#botonVolver")).fire();
        });
        assertTrue(volvio.get(), "volver debe invocar el callback de salida");
    }

    @Test
    @DisplayName("A blank search shows an inline message and hits no server")
    void unaBusquedaVaciaMuestraUnMensaje() throws Exception {
        Cargado cargado = cargar(() -> { });
        enHiloFx(() -> {
            TextField campo = (TextField) cargado.vista().lookup("#campoBusqueda");
            campo.setText("   ");
            ((Button) cargado.vista().lookup("#botonBuscar")).fire();
        });
        enHiloFx(() -> {
            Label error = (Label) cargado.vista().lookup("#etiquetaError");
            assertTrue(error.isVisible(), "una búsqueda vacía debe avisar");
            assertTrue(error.getText().contains("palabra clave"));
        });
        assertNull(ultimoStart.get(), "una búsqueda vacía no debe consultar el servidor");
    }

    @Test
    @DisplayName("A successful search renders the result cards")
    void unaBusquedaMuestraLosResultados() throws Exception {
        Cargado cargado = cargar(() -> { });
        enHiloFx(() -> {
            ((TextField) cargado.vista().lookup("#campoBusqueda")).setText("quijote");
            ((Button) cargado.vista().lookup("#botonBuscar")).fire();
        });
        esperarEnFx(() -> ((FlowPane) cargado.vista().lookup("#cuadriculaResultados"))
                .getChildren().size() == 1, "la tarjeta del resultado debe aparecer");
        enHiloFx(() -> {
            FlowPane cuadricula =
                    (FlowPane) cargado.vista().lookup("#cuadriculaResultados");
            VBox tarjeta = (VBox) cuadricula.getChildren().get(0);
            String textos = tarjeta.getChildren().stream()
                    .filter(nodo -> nodo instanceof Label)
                    .map(nodo -> ((Label) nodo).getText())
                    .reduce("", (a, b) -> a + " | " + b);
            assertTrue(textos.contains("Don Quijote de la Mancha"),
                    "la tarjeta debe mostrar el título: " + textos);
            Label error = (Label) cargado.vista().lookup("#etiquetaError");
            assertFalse(error.isVisible(), "no debe haber error");
            Label estado = (Label) cargado.vista().lookup("#etiquetaEstado");
            assertFalse(estado.isVisible(), "el estado oculto tras los resultados");
            ScrollPane scroll = (ScrollPane) cargado.vista().lookup("#scrollResultados");
            assertTrue(scroll.isVisible(), "la lista de resultados debe verse");
        });
        assertEquals("1", ultimoStart.get(),
                "la primera página empieza en start=1 (base-1, S2)");
    }

    @Test
    @DisplayName("A failing search shows the error and keeps no spinner")
    void unaBusquedaFallidaMuestraUnMensaje() throws Exception {
        codigo = 500;
        cuerpo = "";
        Cargado cargado = cargar(() -> { });
        enHiloFx(() -> {
            ((TextField) cargado.vista().lookup("#campoBusqueda")).setText("quijote");
            ((Button) cargado.vista().lookup("#botonBuscar")).fire();
        });
        esperarEnFx(() -> ((Label) cargado.vista().lookup("#etiquetaError")).isVisible(),
                "el error de búsqueda debe aparecer");
        enHiloFx(() -> {
            Label error = (Label) cargado.vista().lookup("#etiquetaError");
            assertFalse(error.getText().isBlank(), "el error debe explicar qué falló");
            assertFalse(((Button) cargado.vista().lookup("#botonBuscar")).isDisable(),
                    "el botón debe reactivarse tras el fallo");
        });
    }

    @Test
    @DisplayName("The next-page button requests start=21")
    void laPaginacionAvanzaALaSiguientePagina() throws Exception {
        cuerpo = CUARENTA_Y_CINCO;
        Cargado cargado = cargar(() -> { });
        enHiloFx(() -> {
            ((TextField) cargado.vista().lookup("#campoBusqueda")).setText("quijote");
            ((Button) cargado.vista().lookup("#botonBuscar")).fire();
        });
        esperarEnFx(() -> ((FlowPane) cargado.vista().lookup("#cuadriculaResultados"))
                .getChildren().size() > 0, "la primera página debe renderizar");
        assertEquals("1", ultimoStart.get());
        enHiloFx(() -> ((Button) cargado.vista().lookup("#botonSiguiente")).fire());
        esperar(() -> "21".equals(ultimoStart.get()),
                "la segunda página debe pedir start=21");
        enHiloFx(() -> {
            Label pagina = (Label) cargado.vista().lookup("#etiquetaPagina");
            assertTrue(pagina.getText().contains("2"),
                    "la paginación debe mostrar la página 2: " + pagina.getText());
        });
    }

    @Test
    @DisplayName("Selecting a record opens the detail panel with its data")
    void mostrarDetalleMuestraElPanel() throws Exception {
        Cargado cargado = cargar(() -> { });
        ExternalBook registro = registro();
        enHiloFx(() -> cargado.controlador().mostrarDetalle(registro));
        enHiloFx(() -> {
            ScrollPane detalle =
                    (ScrollPane) cargado.vista().lookup("#scrollDetalle");
            assertTrue(detalle.isVisible(), "el detalle debe verse");
            ScrollPane lista =
                    (ScrollPane) cargado.vista().lookup("#scrollResultados");
            assertFalse(lista.isVisible(), "la lista se oculta al detalle");
            Label titulo = (Label) cargado.vista().lookup("#tituloDetalle");
            assertEquals("Don Quijote de la Mancha", titulo.getText());
            Label proveedor = (Label) cargado.vista().lookup("#proveedorDetalle");
            assertTrue(proveedor.getText().contains("Biblioteca Nacional"));
            Label derechos = (Label) cargado.vista().lookup("#derechosDetalle");
            assertTrue(derechos.getText().contains("creativecommons"));
        });
    }

    @Test
    @DisplayName("importarConfirmado registers the record as a metadata-only book")
    void importarConfirmadoRegistraElLibro() throws Exception {
        Cargado cargado = cargar(() -> { });
        ExternalBook registro = registro();
        FormularioImportacion.DatosImportacion datos =
                new FormularioImportacion.DatosImportacion(
                        "Don Quijote de la Mancha", "Miguel de Cervantes",
                        "Editorial UTP", null, new BigDecimal("45.50"),
                        "Primera edición", FormatoLibro.PDF);

        // Pure service call: no UI touched, so it runs on the test thread.
        cargado.controlador().importarConfirmado(registro, datos);

        List<Libro> guardados = contexto.getRepositorioLibros().obtenerTodos();
        assertEquals(1, guardados.size(), "el libro debe quedar registrado");
        Libro libro = guardados.get(0);
        assertEquals("europeana:/90462/text/1", libro.getOrigenExterno(),
                "el registro conserva su procedencia");
        assertEquals(new BigDecimal("45.50"), libro.getPrecio());
        assertEquals(FormatoLibro.PDF, libro.getFormato());
        assertNull(libro.getRutaArchivo(),
                "un registro de Europeana no tiene archivo local");
    }

    private ExternalBook registro() {
        return new ExternalBook("/90462/text/1", "Don Quijote de la Mancha",
                List.of("Miguel de Cervantes"), "Primera edición", "1605", "es",
                null, "https://biblioteca.example/q",
                "http://creativecommons.org/publicdomain/zero/1.0/",
                "Biblioteca Nacional");
    }

    private Cargado cargar(Runnable alVolver) throws Exception {
        URL recurso = getClass()
                .getResource("/pe/edu/utp/libreriadigital/view/europeana-view.fxml");
        assertNotNull(recurso, "europeana-view.fxml debe existir");
        FXMLLoader loader = new FXMLLoader(recurso);
        Parent vista = loader.load();
        // A Scene + CSS pass installs the ScrollPane skins, so their content
        // (the results grid and the detail panel) is part of the tree, just
        // like on a real stage.
        new Scene(vista);
        vista.applyCss();
        EuropeanaController controlador = loader.getController();
        controlador.preparar(
                new EuropeanaService(new EuropeanaApiClient(baseUrl, () -> "clave")),
                contexto.getBookImportService(), admin, alVolver);
        return new Cargado(vista, controlador);
    }

    private record Cargado(Parent vista, EuropeanaController controlador) {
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
        assertTrue(listo.await(10, TimeUnit.SECONDS),
                "la acción en el hilo FX no terminó");
        if (fallo.get() instanceof Error error) {
            throw error;
        }
        if (fallo.get() instanceof Exception excepcion) {
            throw excepcion;
        }
        if (fallo.get() != null) {
            throw new IllegalStateException(fallo.get());
        }
    }

    /** Polls a condition on the FX thread until it holds (or times out). */
    private void esperarEnFx(BooleanSupplier condicion, String mensaje)
            throws Exception {
        esperar(() -> {
            AtomicReference<Boolean> valor = new AtomicReference<>(false);
            CountDownLatch listo = new CountDownLatch(1);
            Platform.runLater(() -> {
                valor.set(condicion.getAsBoolean());
                listo.countDown();
            });
            try {
                return listo.await(2, TimeUnit.SECONDS)
                        && Boolean.TRUE.equals(valor.get());
            } catch (InterruptedException interrumpido) {
                Thread.currentThread().interrupt();
                return false;
            }
        }, mensaje);
    }

    private void esperar(BooleanSupplier condicion, String mensaje)
            throws Exception {
        long limite = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < limite && !condicion.getAsBoolean()) {
            Thread.sleep(50);
        }
        assertTrue(condicion.getAsBoolean(), mensaje);
    }
}
