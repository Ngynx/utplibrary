package pe.edu.utp.libreriadigital.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.SeccionEpub;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Reader screen (DESIGN §6): a distraction-free area that renders the
 * EPUB sections supplied by {@link pe.edu.utp.libreriadigital.service.ServicioLectura}.
 * Personalisation (size, typography, line spacing, theme and margins) is
 * session-only; the starting values come from the saved preferences (S8).
 * Pure coordination — no XML parsing happens here.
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

    private AppContext contexto;
    private Usuario usuario;
    private Libro libro;
    private List<SeccionEpub> secciones;
    private Runnable alVolver;
    private int indice;
    /** True after a state-update failure was already reported (alert once). */
    private boolean avisoEstadoFallido;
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
    private FlowPane controlesPersonalizacion;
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

    /**
     * Binds context, user, book, sections and the back action, seeds the
     * personalisation controls from the saved preferences, records the
     * reading opening (S1) and shows the first section.
     *
     * @param secciones readable sections in order; must not be empty
     */
    public void preparar(AppContext contexto, Usuario usuario, Libro libro,
            List<SeccionEpub> secciones, Runnable alVolver) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.libro = Objects.requireNonNull(libro);
        Objects.requireNonNull(secciones, "Las secciones son obligatorias");
        if (secciones.isEmpty()) {
            throw new DatoInvalidoException(
                    "El libro no contiene secciones legibles.");
        }
        this.secciones = List.copyOf(secciones);
        this.alVolver = Objects.requireNonNull(alVolver);
        this.indice = 0;

        tituloLibro.setText(libro.getTitulo());
        sembrarControles();
        vincularControles();
        aplicarEstilo();
        aplicarTema();
        registrarApertura();
        mostrarSeccion();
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
        aplicarMargenes();
    }

    /** Applies size, family and line spacing to the reading text (§6.2). */
    private void aplicarEstilo() {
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
        double ancho = MARGENES.getOrDefault(margenesCombo.getValue(), 640.0);
        lecturaFlujo.setMaxWidth(ancho);
    }

    /** Renders the current section and updates navigation state (§6.1). */
    private void mostrarSeccion() {
        SeccionEpub seccion = secciones.get(indice);
        textoLectura.setText(seccion.texto());
        seccionLabel.setText(
                "Sección " + (indice + 1) + " de " + secciones.size());
        progresoBarra.setProgress((indice + 1.0) / secciones.size());
        botonAnterior.setDisable(indice == 0);
        botonSiguiente.setDisable(indice == secciones.size() - 1);
        panelLectura.setVvalue(0);
        marcarLeidoSiEsUltima();
        transicionSuave();
    }

    /**
     * Reaching the last section records LEIDO (S1), unless the book was
     * already finished or a previous update already failed (alert once).
     */
    private void marcarLeidoSiEsUltima() {
        if (indice != secciones.size() - 1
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
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }

    /** Fades the text in on every section change (§6.3 smooth transitions). */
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
        if (indice < secciones.size() - 1) {
            indice++;
            mostrarSeccion();
        }
    }

    @FXML
    private void anterior() {
        if (indice > 0) {
            indice--;
            mostrarSeccion();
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
        alVolver.run();
    }
}
