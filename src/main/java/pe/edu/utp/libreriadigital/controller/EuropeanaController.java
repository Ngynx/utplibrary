package pe.edu.utp.libreriadigital.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.EuropeanaException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.ExternalBook;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.service.BookImportService;
import pe.edu.utp.libreriadigital.service.EuropeanaService;
import pe.edu.utp.libreriadigital.service.ResultadoBusqueda;

/**
 * Europeana search screen (fase 11, S4-S6): searches the Europeana API,
 * lists the results as cover cards, shows a detail panel and imports the
 * selected record as a metadata-only book through the existing form.
 *
 * <p>The search runs off the FX thread; every UI touch goes through
 * {@link Platform#runLater(Runnable)} guarded by a generation counter so a
 * stale response never overwrites a newer one (cancels previous searches,
 * S6). Cover images load asynchronously behind the initial placeholder and
 * are cached by URL so repeated results make no repeated requests.</p>
 */
public class EuropeanaController {

    private static final int ANCHO_PORTADA = 150;
    private static final int ALTO_PORTADA = 210;
    /** Cover images shared across cards, keyed by URL (S6: no repeat calls). */
    private static final Map<String, Image> CACHE_PORTADAS =
            new ConcurrentHashMap<>();
    private static final ExecutorService HILOS_BUSQUEDA =
            Executors.newFixedThreadPool(2, new HilosBusqueda());

    private EuropeanaService servicioEuropeana;
    private BookImportService importador;
    private Usuario usuario;
    private Runnable alVolver;

    private String consultaActual;
    private int paginaActual = 1;
    /** Bumped on every new search; stale responses are dropped (S6). */
    private int generacion;
    private ExternalBook seleccionado;

    @FXML
    private VBox raiz;
    @FXML
    private Button botonVolver;
    @FXML
    private TextField campoBusqueda;
    @FXML
    private Button botonBuscar;
    @FXML
    private ProgressIndicator indicadorCarga;
    @FXML
    private Label etiquetaError;
    @FXML
    private Label etiquetaEstado;
    @FXML
    private HBox barraPaginacion;
    @FXML
    private Button botonAnterior;
    @FXML
    private Label etiquetaPagina;
    @FXML
    private Button botonSiguiente;
    @FXML
    private ScrollPane scrollResultados;
    @FXML
    private FlowPane cuadriculaResultados;
    @FXML
    private ScrollPane scrollDetalle;
    @FXML
    private VBox panelDetalle;
    @FXML
    private StackPane contenedorDetalle;
    @FXML
    private Label tituloDetalle;
    @FXML
    private Label autorDetalle;
    @FXML
    private Label fechaDetalle;
    @FXML
    private Label proveedorDetalle;
    @FXML
    private Hyperlink enlaceEuropeana;
    @FXML
    private Label descripcionDetalle;
    @FXML
    private Label derechosDetalle;
    @FXML
    private Button botonImportar;

    /** Production wiring from the application shell (MainController). */
    public void preparar(AppContext contexto, Usuario usuario, Runnable alVolver) {
        preparar(contexto.getEuropeanaService(), contexto.getBookImportService(),
                usuario, alVolver);
    }

    /**
     * Test seam: inject a Europeana service backed by a fake server instead
     * of the real API key environment (S7: tests never hit the real API).
     */
    void preparar(EuropeanaService europeana, BookImportService importador,
            Usuario usuario, Runnable alVolver) {
        this.servicioEuropeana = Objects.requireNonNull(europeana,
                "El servicio Europeana es obligatorio");
        this.importador = Objects.requireNonNull(importador,
                "El servicio de importación es obligatorio");
        this.usuario = Objects.requireNonNull(usuario, "El usuario es obligatorio");
        this.alVolver = alVolver == null ? () -> { } : alVolver;
        estadoInicial();
    }

    private void estadoInicial() {
        consultaActual = null;
        paginaActual = 1;
        seleccionado = null;
        etiquetaError.setVisible(false);
        etiquetaError.setManaged(false);
        etiquetaEstado.setVisible(true);
        etiquetaEstado.setManaged(true);
        scrollResultados.setVisible(false);
        scrollResultados.setManaged(false);
        scrollDetalle.setVisible(false);
        scrollDetalle.setManaged(false);
        barraPaginacion.setVisible(false);
        barraPaginacion.setManaged(false);
        indicadorCarga.setVisible(false);
        indicadorCarga.setManaged(false);
        botonBuscar.setDisable(false);
    }

    @FXML
    private void volver() {
        alVolver.run();
    }

    @FXML
    private void buscar() {
        String consulta = campoBusqueda.getText();
        if (consulta == null || consulta.isBlank()) {
            mostrarError("Escribe una palabra clave para buscar.");
            return;
        }
        buscarPagina(consulta.trim(), 1);
    }

    @FXML
    private void paginaAnterior() {
        if (consultaActual != null && paginaActual > 1) {
            buscarPagina(consultaActual, paginaActual - 1);
        }
    }

    @FXML
    private void paginaSiguiente() {
        if (consultaActual != null) {
            buscarPagina(consultaActual, paginaActual + 1);
        }
    }

    /**
     * Runs one search off the FX thread and renders it on success (S6:
     * async, timeouts in the client, cancel previous searches). The
     * generation counter drops any response that belongs to an older
     * search, so only the latest request ever paints.
     */
    void buscarPagina(String consulta, int pagina) {
        final int generacionActual = ++generacion;
        consultaActual = consulta;
        paginaActual = pagina;
        etiquetaError.setVisible(false);
        etiquetaError.setManaged(false);
        cargando(true);
        HILOS_BUSQUEDA.submit(() -> {
            try {
                ResultadoBusqueda resultado = servicioEuropeana.buscar(consulta, pagina);
                Platform.runLater(() -> {
                    if (generacionActual == generacion) {
                        aplicarResultados(resultado);
                    }
                });
            } catch (EuropeanaException | DatoInvalidoException fallo) {
                Platform.runLater(() -> {
                    if (generacionActual == generacion) {
                        fallarBusqueda(fallo.getMessage());
                    }
                });
            } catch (RuntimeException inesperado) {
                Platform.runLater(() -> {
                    if (generacionActual == generacion) {
                        fallarBusqueda("No se pudo completar la búsqueda.");
                    }
                });
            }
        });
    }

    /** Paints one successful page of results (S6). */
    private void aplicarResultados(ResultadoBusqueda resultado) {
        cargando(false);
        cuadriculaResultados.getChildren().clear();
        if (resultado.resultados().isEmpty()) {
            etiquetaEstado.setText(
                    "Sin resultados para «" + consultaActual + "».");
            etiquetaEstado.setVisible(true);
            etiquetaEstado.setManaged(true);
            scrollResultados.setVisible(false);
            scrollResultados.setManaged(false);
            barraPaginacion.setVisible(false);
            barraPaginacion.setManaged(false);
            return;
        }
        etiquetaEstado.setVisible(false);
        etiquetaEstado.setManaged(false);
        for (ExternalBook registro : resultado.resultados()) {
            cuadriculaResultados.getChildren().add(crearTarjeta(registro));
        }
        scrollResultados.setVisible(true);
        scrollResultados.setManaged(true);
        barraPaginacion.setVisible(true);
        barraPaginacion.setManaged(true);
        etiquetaPagina.setText("Página " + resultado.pagina()
                + " de " + Math.max(1, resultado.totalPaginas()));
        botonAnterior.setDisable(!resultado.hayAnterior());
        botonSiguiente.setDisable(!resultado.haySiguiente());
    }

    private void fallarBusqueda(String mensaje) {
        cargando(false);
        mostrarError(mensaje == null || mensaje.isBlank()
                ? "No se pudo completar la búsqueda." : mensaje);
    }

    private void cargando(boolean activo) {
        indicadorCarga.setVisible(activo);
        indicadorCarga.setManaged(activo);
        botonBuscar.setDisable(activo);
    }

    /** One clickable result card: cover placeholder + title/author/date. */
    private VBox crearTarjeta(ExternalBook registro) {
        StackPane portada = new StackPane();
        portada.getStyleClass().add("book-cover");
        Label inicial = new Label(Portadas.inicialDe(registro.title()));
        inicial.getStyleClass().add("cover-inicial");
        ImageView imagen = nuevaVistaPortada();
        // Placeholder stays behind the (initially empty) image view until
        // the download finishes; on error it simply remains visible.
        portada.getChildren().addAll(inicial, imagen);
        cargarPortada(imagen, registro.coverUrl());

        Label titulo = new Label(registro.title());
        titulo.getStyleClass().add("book-title");
        Label autor = new Label(String.join(", ", registro.authors()));
        autor.getStyleClass().add("book-author");
        Label fecha = new Label(registro.publicationDate() == null
                ? ""
                : registro.publicationDate());
        fecha.getStyleClass().add("texto-secundario");

        VBox tarjeta = new VBox(8, portada, titulo, autor, fecha);
        tarjeta.setAlignment(Pos.TOP_CENTER);
        tarjeta.getStyleClass().add("book-card");
        tarjeta.setOnMouseClicked(evento -> {
            if (evento.getButton() == MouseButton.PRIMARY
                    && evento.getClickCount() == 1) {
                mostrarDetalle(registro);
            }
        });
        return tarjeta;
    }

    private ImageView nuevaVistaPortada() {
        ImageView imagen = new ImageView();
        imagen.setFitWidth(ANCHO_PORTADA);
        imagen.setFitHeight(ALTO_PORTADA);
        imagen.setPreserveRatio(true);
        imagen.getStyleClass().add("book-cover-image");
        return imagen;
    }

    /**
     * Attaches the cover for {@code url}, loading it once per URL behind
     * the shared cache (S6: repeated results make no repeated requests).
     */
    private void cargarPortada(ImageView vista, String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        Image imagen = CACHE_PORTADAS.computeIfAbsent(url,
                u -> new Image(u, ANCHO_PORTADA, ALTO_PORTADA, true, true, true));
        vista.setImage(imagen);
    }

    /** Shows the record detail panel (S6). */
    void mostrarDetalle(ExternalBook registro) {
        seleccionado = registro;
        tituloDetalle.setText(registro.title());
        autorDetalle.setText(String.join(", ", registro.authors()));
        fechaDetalle.setText(textoFechaYIdioma(registro));
        proveedorDetalle.setText(registro.provider() == null
                ? ""
                : "Proveedor: " + registro.provider());
        descripcionDetalle.setText(registro.description() == null
                ? ""
                : registro.description());
        derechosDetalle.setText(registro.rights() == null
                ? ""
                : "Derechos: " + registro.rights());
        configurarEnlace(registro.sourceUrl());

        contenedorDetalle.getChildren().clear();
        Label inicial = new Label(Portadas.inicialDe(registro.title()));
        inicial.getStyleClass().add("cover-inicial");
        ImageView imagen = nuevaVistaPortada();
        contenedorDetalle.getChildren().addAll(inicial, imagen);
        cargarPortada(imagen, registro.coverUrl());

        scrollResultados.setVisible(false);
        scrollResultados.setManaged(false);
        scrollDetalle.setVisible(true);
        scrollDetalle.setManaged(true);
        scrollDetalle.setVvalue(0);
    }

    private static String textoFechaYIdioma(ExternalBook registro) {
        StringBuilder texto = new StringBuilder();
        if (registro.publicationDate() != null) {
            texto.append(registro.publicationDate());
        }
        if (registro.language() != null) {
            if (texto.length() > 0) {
                texto.append(" · ");
            }
            texto.append(registro.language());
        }
        return texto.toString();
    }

    private void configurarEnlace(String sourceUrl) {
        if (sourceUrl == null || sourceUrl.isBlank()) {
            enlaceEuropeana.setText("Sin enlace");
            enlaceEuropeana.setDisable(true);
            enlaceEuropeana.setOnAction(null);
            return;
        }
        enlaceEuropeana.setText("Ver en Europeana");
        enlaceEuropeana.setDisable(false);
        // ProcessBuilder instead of java.awt.Desktop: starting the AWT
        // toolkit next to JavaFX is what caused the fase-10 macOS hang.
        enlaceEuropeana.setOnAction(evento -> abrirEnlace(sourceUrl));
    }

    private void abrirEnlace(String enlace) {
        try {
            String sistema = System.getProperty("os.name", "").toLowerCase();
            ProcessBuilder proceso;
            if (sistema.contains("mac")) {
                proceso = new ProcessBuilder("open", enlace);
            } else if (sistema.contains("win")) {
                proceso = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler",
                        enlace);
            } else {
                proceso = new ProcessBuilder("xdg-open", enlace);
            }
            proceso.start();
        } catch (IOException fallo) {
            mostrarError("No se pudo abrir el enlace de Europeana.");
        }
    }

    @FXML
    private void volverAResultados() {
        scrollDetalle.setVisible(false);
        scrollDetalle.setManaged(false);
        scrollResultados.setVisible(true);
        scrollResultados.setManaged(true);
    }

    /**
     * Opens the existing metadata form pre-filled with the Europeana data
     * (S4: editorial, price and format are completed by the administrator).
     */
    @FXML
    private void importar() {
        if (seleccionado == null) {
            return;
        }
        FormularioImportacion.DatosImportacion precarga = precargaDe(seleccionado);
        Optional<FormularioImportacion.DatosImportacion> datos =
                FormularioImportacion.mostrar(raiz.getScene().getWindow(),
                        "Europeana", precarga, FormatoLibro.EPUB);
        if (datos.isEmpty()) {
            return;
        }
        try {
            importarConfirmado(seleccionado, datos.get());
            Alert confirmacion = new Alert(Alert.AlertType.INFORMATION);
            confirmacion.initOwner(raiz.getScene().getWindow());
            confirmacion.setTitle("Importar libro");
            confirmacion.setHeaderText("Libro importado");
            confirmacion.setContentText(
                    "«" + datos.get().titulo() + "» ya está en la biblioteca.");
            confirmacion.showAndWait();
            alVolver.run();
        } catch (DatoInvalidoException | AutenticacionException
                | AutorizacionException | PersistenciaException fallo) {
            Alert aviso = new Alert(Alert.AlertType.ERROR);
            aviso.initOwner(raiz.getScene().getWindow());
            aviso.setTitle("No se pudo importar");
            aviso.setHeaderText("Revisa los datos del formulario");
            aviso.setContentText(fallo.getMessage());
            aviso.showAndWait();
        }
    }

    /**
     * Prefill values: title and authors come from the record; editorial and
     * price stay empty for the administrator; the date is only carried when
     * Europeana gives a full ISO date (a bare year like {@code "1605"} is
     * never invented into {@code dd/MM/yyyy}).
     */
    private static FormularioImportacion.DatosImportacion precargaDe(
            ExternalBook registro) {
        LocalDate fecha = null;
        if (registro.publicationDate() != null
                && !registro.publicationDate().isBlank()) {
            try {
                fecha = LocalDate.parse(registro.publicationDate());
            } catch (DateTimeParseException sinFechaCompleta) {
                fecha = null;
            }
        }
        return new FormularioImportacion.DatosImportacion(
                registro.title(),
                String.join(", ", registro.authors()),
                "",
                fecha,
                null,
                registro.description() == null ? "" : registro.description(),
                null);
    }

    /**
     * Imports the selected record without any dialog; kept package-private
     * so tests can assert it end-to-end (S4).
     */
    void importarConfirmado(ExternalBook registro,
            FormularioImportacion.DatosImportacion datos) throws DatoInvalidoException,
            AutenticacionException, AutorizacionException, PersistenciaException {
        importador.importarDesdeEuropeana(usuario, registro,
                datos.titulo(), datos.autor(), datos.editorial(),
                datos.fechaPublicacion(), datos.precio(), datos.descripcion(),
                datos.formato());
    }

    private void mostrarError(String mensaje) {
        etiquetaError.setText(mensaje);
        etiquetaError.setVisible(true);
        etiquetaError.setManaged(true);
    }

    /** Daemon threads: a search must never keep the JVM alive. */
    private static final class HilosBusqueda implements ThreadFactory {
        private final AtomicInteger contador = new AtomicInteger();

        @Override
        public Thread newThread(Runnable tarea) {
            Thread hilo = new Thread(tarea,
                    "europeana-busqueda-" + contador.incrementAndGet());
            hilo.setDaemon(true);
            return hilo;
        }
    }
}
