package pe.edu.utp.libreriadigital.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.PosicionLectura;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.SeccionEpub;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Reader screen (DESIGN §6): a distraction-free area that renders EPUB
 * sections or PDF pages through a {@link ModoLectura} strategy, while
 * navigation and progress live behind {@link NavegacionLectura} (fase-10
 * S6). Personalisation (size, typography, line spacing, theme, margins;
 * zoom for PDF) is session-only; starting values come from the saved
 * preferences (S8). Pure coordination — no XML parsing or PDF rasterising
 * happens here.
 */
public class LectorController {

    /** Line-spacing presets of §6.2 with their CSS values. */
    private static final Map<String, Double> INTERLINEADOS = Map.of(
            "Compacto (1.2)", 1.2,
            "Normal (1.5)", 1.5,
            "Amplio (1.8)", 1.8);
    private static final String INTERLINEADO_NORMAL = "Normal (1.5)";

    /** Reader themes of §6.2 (the sepia theme only exists here). */
    private static final List<String> TEMAS = List.of("Claro", "Oscuro", "Sepia");
    private static final String TEMA_CLARO = "Claro";
    private static final String TEMA_OSCURO = "Oscuro";
    private static final String TEMA_SEPIA = "Sepia";

    /** Reading-column widths in pixels: narrower margin, wider column. */
    private static final Map<String, Double> MARGENES = Map.of(
            "Estrecho", 760.0,
            "Medio", 640.0,
            "Amplio", 520.0);
    private static final String MARGEN_MEDIO = "Medio";

    /** PDF zoom presets of fase-10 S2 (50 % to 300 %, default 100 %). */
    private static final List<String> ZOOMES =
            List.of("50%", "75%", "100%", "150%", "200%", "300%");
    private static final String ZOOM_NORMAL = "100%";

    /** Debounce before persisting a paused scroll (fase-10 S4). */
    private static final long PAUSA_GUARDADO_MS = 500;

    /** Shared daemon scheduler: time-based, no FX pulse required. */
    private static final ScheduledExecutorService APLAZA_GUARDADO =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread hilo = new Thread(runnable, "posicion-lector");
                hilo.setDaemon(true);
                return hilo;
            });

    private AppContext contexto;
    private Usuario usuario;
    private Libro libro;
    private Runnable alVolver;
    private NavegacionLectura navegacion;
    private ModoLectura modo;
    /** True after a state-update failure was already reported (alert once). */
    private boolean avisoEstadoFallido;
    /** True after a position-save failure was already reported (alert once). */
    private boolean avisoPosicionFallido;
    /** Saved scroll for the first paint; -1 when there is none (S4). */
    private double desplazamientoPendiente = -1;
    /** Pending debounced save of a paused scroll (S4). */
    private ScheduledFuture<?> guardadoPendiente;
    private FadeTransition transicion;

    @FXML
    private BorderPane raiz;
    @FXML
    private Label tituloLibro;
    @FXML
    private Label seccionLabel;
    @FXML
    private ProgressBar progresoBarra;
    @FXML
    private Button botonVolver;
    @FXML
    private Button botonAnterior;
    @FXML
    private Button botonSiguiente;
    @FXML
    private Button botonPersonalizar;
    @FXML
    private ScrollPane panelLectura;
    @FXML
    private TextFlow lecturaFlujo;
    @FXML
    private Text textoLectura;
    @FXML
    private ImageView imagenLectura;
    @FXML
    private FlowPane controlesPersonalizacion;
    @FXML
    private HBox fuenteContenedor;
    @FXML
    private HBox tipografiaContenedor;
    @FXML
    private HBox interlineadoContenedor;
    @FXML
    private HBox margenesContenedor;
    @FXML
    private HBox zoomContenedor;
    @FXML
    private ComboBox<String> fuenteCombo;
    @FXML
    private ComboBox<String> tipografiaCombo;
    @FXML
    private ComboBox<String> interlineadoCombo;
    @FXML
    private ComboBox<String> temaLectorCombo;
    @FXML
    private ComboBox<String> margenesCombo;
    @FXML
    private ComboBox<String> zoomCombo;

    /**
     * Binds context, user, book, sections and the back action, chooses the
     * reading mode by format (EPUB sections vs PDF pages), seeds the
     * personalisation controls from the saved preferences, records the
     * reading opening (S1) and shows the first item.
     *
     * @param secciones readable EPUB sections in order; required for EPUB,
     *                   ignored for PDF (its pages come from the file)
     */
    public void preparar(AppContext contexto, Usuario usuario, Libro libro,
            List<SeccionEpub> secciones, Runnable alVolver) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.libro = Objects.requireNonNull(libro);
        this.alVolver = Objects.requireNonNull(alVolver);
        this.avisoEstadoFallido = false;
        this.avisoPosicionFallido = false;
        this.desplazamientoPendiente = -1;

        if (libro.getFormato() == FormatoLibro.PDF) {
            int paginas = contexto.getServicioPdf().cantidadPaginas(libro);
            this.navegacion = new NavegacionLineal(paginas);
            this.modo = new ModoLecturaPdf(contexto.getServicioPdf(), libro,
                    panelLectura, lecturaFlujo, imagenLectura,
                    fallo -> avisarFalloEstado(
                            "No se pudo mostrar la página", fallo.getMessage()));
        } else {
            if (secciones == null || secciones.isEmpty()) {
                throw new DatoInvalidoException(
                        "El libro no contiene secciones legibles.");
            }
            this.navegacion = new NavegacionLineal(secciones.size());
            this.modo = new ModoLecturaEpub(textoLectura, imagenLectura,
                    secciones);
        }
        restaurarPosicion();

        tituloLibro.setText(libro.getTitulo());
        sembrarControles();
        vincularControles();
        aplicarEstilo();
        aplicarTema();
        registrarApertura();
        pintar();
        vincularGuardadoPosicion();
    }

    /**
     * Resumes the saved index and scroll fraction, if any (fase-10 S4). A
     * record pointing past the current book starts from the beginning; a
     * missing record simply means a fresh reading session.
     */
    private void restaurarPosicion() {
        PosicionLectura guardada = contexto.getServicioPosiciones()
                .obtener(libro.getId()).orElse(null);
        if (guardada == null) {
            return;
        }
        int indice = Math.min(guardada.getIndice(), navegacion.total() - 1);
        if (indice > 0) {
            navegacion.irA(indice);
        }
        desplazamientoPendiente = guardada.getDesplazamiento();
    }

    /**
     * Stamps the latest-read date and moves a never-read book into
     * EN_LECTURA (S1). A persistence failure never blocks reading: it is
     * reported once and the reader stays usable.
     */
    private void registrarApertura() {
        try {
            contexto.getServicioLibros()
                    .registrarAperturaLectura(usuario, libro.getId());
        } catch (AutenticacionException | PersistenciaException
                | DatoInvalidoException fallo) {
            avisarFalloEstado("No se pudo registrar la lectura", fallo.getMessage());
        }
    }

    /** Seeds the combos: preferences first, session defaults for the rest. */
    private void sembrarControles() {
        Preferencias guardadas = contexto.getServicioPreferencias().obtener();
        fuenteCombo.getItems().setAll(ConfiguracionController.TAMANO_PEQUENO,
                ConfiguracionController.TAMANO_NORMAL,
                ConfiguracionController.TAMANO_GRANDE,
                ConfiguracionController.TAMANO_MUY_GRANDE);
        fuenteCombo.setValue(ConfiguracionController
                .etiquetaTamano(guardadas.getTamanoFuente()));
        tipografiaCombo.getItems().setAll(ConfiguracionController.TIPOGRAFIA_SERIF,
                ConfiguracionController.TIPOGRAFIA_SANS,
                ConfiguracionController.TIPOGRAFIA_MONO);
        tipografiaCombo.setValue(ConfiguracionController
                .etiquetaTipografia(guardadas.getTipografiaLectura()));
        interlineadoCombo.getItems().setAll(INTERLINEADOS.keySet());
        interlineadoCombo.setValue(INTERLINEADO_NORMAL);
        temaLectorCombo.getItems().setAll(TEMAS);
        temaLectorCombo.setValue(guardadas.getTema() == TemaVisual.OSCURO
                ? TEMA_OSCURO
                : TEMA_CLARO);
        margenesCombo.getItems().setAll(MARGENES.keySet());
        margenesCombo.setValue(MARGEN_MEDIO);
        zoomCombo.getItems().setAll(ZOOMES);
        zoomCombo.setValue(ZOOM_NORMAL);

        // Format capabilities: PDF renders fixed pages (zoom only), EPUB
        // reflows text (typography and margins only).
        boolean tipografia = modo.admiteTipografia();
        fuenteContenedor.setVisible(tipografia);
        fuenteContenedor.setManaged(tipografia);
        tipografiaContenedor.setVisible(tipografia);
        tipografiaContenedor.setManaged(tipografia);
        interlineadoContenedor.setVisible(tipografia);
        interlineadoContenedor.setManaged(tipografia);
        margenesContenedor.setVisible(tipografia);
        margenesContenedor.setManaged(tipografia);
        boolean zoom = modo.admiteZoom();
        zoomContenedor.setVisible(zoom);
        zoomContenedor.setManaged(zoom);
    }

    /** Attaches the live-application listeners once the seed is in place. */
    private void vincularControles() {
        fuenteCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarEstilo());
        tipografiaCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarEstilo());
        interlineadoCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarEstilo());
        temaLectorCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarTema());
        margenesCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarMargenes());
        zoomCombo.valueProperty()
                .addListener((obs, anterior, nuevo) -> aplicarZoom());
        aplicarMargenes();
    }

    /** Applies size, family and line spacing to the reading text (§6.2). */
    private void aplicarEstilo() {
        if (!modo.admiteTipografia()) {
            return;
        }
        int pixeles = ConfiguracionController.tamanoDe(fuenteCombo.getValue())
                .getPixeles();
        String familia = ConfiguracionController
                .tipografiaDe(tipografiaCombo.getValue()).getFamilia();
        double espacio = INTERLINEADOS.getOrDefault(interlineadoCombo.getValue(),
                1.5);
        textoLectura.setStyle("-fx-font-size: " + pixeles + "px; "
                + "-fx-font-family: '" + familia + "'; "
                + "-fx-line-spacing: " + espacio + ";");
    }

    /** Swaps the clear/sepia/dark background classes on the screen root. */
    private void aplicarTema() {
        raiz.getStyleClass().removeAll(TEMA_OSCURO.toLowerCase(),
                TEMA_SEPIA.toLowerCase());
        String tema = temaLectorCombo.getValue();
        if (TEMA_OSCURO.equals(tema)) {
            raiz.getStyleClass().add("lector-oscuro");
        } else if (TEMA_SEPIA.equals(tema)) {
            raiz.getStyleClass().add("lector-sepia");
        }
    }

    /** Caps the reading column at the selected margin width (§6.2/§6.3). */
    private void aplicarMargenes() {
        if (!modo.admiteTipografia()) {
            return;
        }
        double ancho = MARGENES.getOrDefault(margenesCombo.getValue(), 640.0);
        lecturaFlujo.setMaxWidth(ancho);
    }

    /**
     * Re-renders the current PDF page at the selected zoom (fase-10 S2).
     * Scroll position is kept: only the raster changes.
     */
    private void aplicarZoom() {
        if (!modo.admiteZoom() || navegacion == null) {
            return;
        }
        String valor = zoomCombo.getValue();
        if (valor == null || valor.isBlank()) {
            return;
        }
        double escala = Double.parseDouble(valor.replace("%", "").trim()) / 100.0;
        modo.aplicarZoom(escala);
        modo.pintar(navegacion.indiceActual());
    }

    /** Renders the current item and updates navigation chrome (§6.1). */
    private void pintar() {
        int indice = navegacion.indiceActual();
        modo.pintar(indice);
        seccionLabel.setText(modo.etiqueta(indice, navegacion.total()));
        progresoBarra.setProgress(navegacion.progreso());
        botonAnterior.setDisable(!navegacion.puedeRetroceder());
        botonSiguiente.setDisable(!navegacion.puedeAvanzar());
        aplicarDesplazamiento();
        marcarLeidoSiEsUltima();
        transicionSuave();
    }

    /**
     * Applies the resumed scroll on the first paint and resets every later
     * paint to the top of the new section/page (fase-10 S4).
     */
    private void aplicarDesplazamiento() {
        if (desplazamientoPendiente >= 0) {
            double guardado = desplazamientoPendiente;
            desplazamientoPendiente = -1;
            panelLectura.setVvalue(guardado);
        } else {
            panelLectura.setVvalue(0);
        }
    }

    /**
     * Reaching the last section or page records LEIDO (S1/S5), unless the
     * book was already finished or a previous update already failed
     * (alert once).
     */
    private void marcarLeidoSiEsUltima() {
        if (navegacion.indiceActual() != navegacion.total() - 1
                || libro.getEstadoLectura() == EstadoLectura.LEIDO
                || avisoEstadoFallido) {
            return;
        }
        try {
            contexto.getServicioLibros().marcarLeido(usuario, libro.getId());
        } catch (AutenticacionException | PersistenciaException
                | DatoInvalidoException fallo) {
            avisarFalloEstado("No se pudo actualizar el estado de lectura",
                    fallo.getMessage());
        }
    }

    /** Reports a state-update failure once; reading continues either way. */
    private void avisarFalloEstado(String encabezado, String detalle) {
        avisoEstadoFallido = true;
        mostrarError(encabezado, detalle);
    }

    /** Reports a position-save failure once; reading continues (fase-10 S4). */
    private void avisarFalloPosicion(String detalle) {
        if (avisoPosicionFallido) {
            return;
        }
        avisoPosicionFallido = true;
        mostrarError("No se pudo guardar la posición de lectura", detalle);
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }

    /**
     * Persists the current section/page and scroll fraction (fase-10 S4).
     * Always called on the FX thread; a failure never blocks reading.
     */
    private void guardarPosicion() {
        if (navegacion == null) {
            return;
        }
        try {
            contexto.getServicioPosiciones().guardar(libro.getId(),
                    navegacion.indiceActual(), panelLectura.getVvalue());
        } catch (PersistenciaException | DatoInvalidoException fallo) {
            avisarFalloPosicion(fallo.getMessage());
        }
    }

    /**
     * Debounces scroll pauses into a save (fase-10 S4): every change
     * restarts a 500 ms timer; the save itself hops back to the FX thread.
     * Attached after the first paint so merely opening never writes.
     */
    private void vincularGuardadoPosicion() {
        panelLectura.vvalueProperty().addListener((obs, anterior, nuevo) -> {
            if (guardadoPendiente != null) {
                guardadoPendiente.cancel(false);
            }
            guardadoPendiente = APLAZA_GUARDADO.schedule(
                    () -> Platform.runLater(this::guardarPosicion),
                    PAUSA_GUARDADO_MS, TimeUnit.MILLISECONDS);
        });
    }

    /** Fades the text in on every item change (§6.3 smooth transitions). */
    private void transicionSuave() {
        if (transicion != null) {
            transicion.stop();
        }
        transicion = new FadeTransition(Duration.millis(150), lecturaFlujo);
        transicion.setFromValue(0.35);
        transicion.setToValue(1.0);
        transicion.play();
    }

    @FXML
    private void siguiente() {
        if (navegacion.puedeAvanzar()) {
            navegacion.siguiente();
            pintar();
            guardarPosicion();
        }
    }

    @FXML
    private void anterior() {
        if (navegacion.puedeRetroceder()) {
            navegacion.anterior();
            pintar();
            guardarPosicion();
        }
    }

    /** Toggles the discreet personalisation panel (§6.3). */
    @FXML
    private void alternarPersonalizacion() {
        boolean mostrar = !controlesPersonalizacion.isVisible();
        controlesPersonalizacion.setVisible(mostrar);
        controlesPersonalizacion.setManaged(mostrar);
    }

    @FXML
    private void volver() {
        if (guardadoPendiente != null) {
            guardadoPendiente.cancel(false);
        }
        guardarPosicion();
        alVolver.run();
    }
}
