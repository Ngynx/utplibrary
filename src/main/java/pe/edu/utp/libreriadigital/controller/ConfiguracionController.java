package pe.edu.utp.libreriadigital.controller;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.TamanoFuente;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.TipografiaLectura;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;

/**
 * Preferences screen (DESIGN §11): five groups whose changes apply live
 * through shell callbacks and persist to {@code preferencias.xml} through
 * the preferences service.
 */
public class ConfiguracionController {

    // Combo labels (Spanish UI copy); the maps below keep them in sync.
    static final String TEMA_CLARO = "Claro";
    static final String TEMA_OSCURO = "Oscuro";
    static final String TAMANO_PEQUENO = "Pequeño (13 px)";
    static final String TAMANO_NORMAL = "Normal (15 px)";
    static final String TAMANO_GRANDE = "Grande (17 px)";
    static final String TAMANO_MUY_GRANDE = "Muy grande (19 px)";
    static final String TIPOGRAFIA_SERIF = "Serif";
    static final String TIPOGRAFIA_SANS = "Sans-serif";
    static final String TIPOGRAFIA_MONO = "Monoespaciada";
    static final String VISTA_TODOS = "Todos los libros";
    static final String VISTA_RECIENTES = "Recientes";
    static final String VISTA_FAVORITOS = "Favoritos";
    static final String VISTA_DESCARGADOS = "Descargados";
    static final String VISTA_LEIDOS = "Leídos";
    static final String VISTA_NO_LEIDOS = "No leídos";

    private AppContext contexto;
    private Runnable alVolver;
    private Consumer<TemaVisual> alAplicarTema;
    private Consumer<TamanoFuente> alAplicarTamano;
    /** True while {@link #cargarEstado()} seeds the controls, so seeding
     *  never fires a save. */
    private boolean cargando;

    @FXML
    private ComboBox<String> temaCombo;
    @FXML
    private ComboBox<String> tamanoCombo;
    @FXML
    private ComboBox<String> tipografiaCombo;
    @FXML
    private CheckBox progresoCheck;
    @FXML
    private ComboBox<String> vistaCombo;

    @FXML
    private void initialize() {
        temaCombo.getItems().addAll(TEMA_CLARO, TEMA_OSCURO);
        tamanoCombo.getItems().addAll(TAMANO_PEQUENO, TAMANO_NORMAL,
                TAMANO_GRANDE, TAMANO_MUY_GRANDE);
        tipografiaCombo.getItems().addAll(TIPOGRAFIA_SERIF, TIPOGRAFIA_SANS,
                TIPOGRAFIA_MONO);
        vistaCombo.getItems().addAll(VISTA_TODOS, VISTA_RECIENTES,
                VISTA_FAVORITOS, VISTA_DESCARGADOS, VISTA_LEIDOS, VISTA_NO_LEIDOS);

        temaCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            if (!cargando && nuevo != null) {
                TemaVisual tema = temaDe(nuevo);
                guardar(preferencias -> preferencias.conTema(tema));
                alAplicarTema.accept(tema);
            }
        });
        tamanoCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            if (!cargando && nuevo != null) {
                TamanoFuente tamano = tamanoDe(nuevo);
                guardar(preferencias -> preferencias.conTamanoFuente(tamano));
                alAplicarTamano.accept(tamano);
            }
        });
        tipografiaCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            if (!cargando && nuevo != null) {
                TipografiaLectura tipografia = tipografiaDe(nuevo);
                guardar(preferencias -> preferencias.conTipografiaLectura(tipografia));
            }
        });
        progresoCheck.selectedProperty().addListener((obs, anterior, nuevo) -> {
            if (!cargando) {
                guardar(preferencias -> preferencias.conMostrarProgreso(nuevo));
            }
        });
        vistaCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            if (!cargando && nuevo != null) {
                VistaBiblioteca vista = vistaDe(nuevo);
                guardar(preferencias -> preferencias.conVistaInicial(vista));
            }
        });
    }

    /**
     * Binds the screen and seeds every control with the stored values.
     *
     * @param contexto       application context (preferences service)
     * @param usuario        logged-in user (consistency with sibling screens)
     * @param alVolver       shell callback returning to the library
     * @param alAplicarTema  shell callback applying the theme live
     * @param alAplicarTamano shell callback applying the font size live
     */
    public void preparar(AppContext contexto, Usuario usuario, Runnable alVolver,
            Consumer<TemaVisual> alAplicarTema,
            Consumer<TamanoFuente> alAplicarTamano) {
        this.contexto = Objects.requireNonNull(contexto);
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        this.alVolver = Objects.requireNonNull(alVolver);
        this.alAplicarTema = Objects.requireNonNull(alAplicarTema);
        this.alAplicarTamano = Objects.requireNonNull(alAplicarTamano);
        cargarEstado();
    }

    private void cargarEstado() {
        Preferencias guardadas = contexto.getServicioPreferencias().obtener();
        cargando = true;
        try {
            temaCombo.setValue(etiquetaTema(guardadas.getTema()));
            tamanoCombo.setValue(etiquetaTamano(guardadas.getTamanoFuente()));
            tipografiaCombo.setValue(etiquetaTipografia(
                    guardadas.getTipografiaLectura()));
            progresoCheck.setSelected(guardadas.isMostrarProgreso());
            vistaCombo.setValue(etiquetaVista(guardadas.getVistaInicial()));
        } finally {
            cargando = false;
        }
    }

    private void guardar(UnaryOperator<Preferencias> cambio) {
        try {
            Preferencias actuales = contexto.getServicioPreferencias().obtener();
            contexto.getServicioPreferencias().guardar(cambio.apply(actuales));
        } catch (PersistenciaException fallo) {
            mostrarError("No se pudo guardar la preferencia", fallo.getMessage());
        }
    }

    @FXML
    private void volver() {
        alVolver.run();
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }

    // --- label <-> enum maps ---------------------------------------------

    private static String etiquetaTema(TemaVisual tema) {
        return tema == TemaVisual.OSCURO ? TEMA_OSCURO : TEMA_CLARO;
    }

    private static TemaVisual temaDe(String etiqueta) {
        return TEMA_OSCURO.equals(etiqueta) ? TemaVisual.OSCURO : TemaVisual.CLARO;
    }

    static String etiquetaTamano(TamanoFuente tamano) {
        return switch (tamano) {
            case PEQUENO -> TAMANO_PEQUENO;
            case NORMAL -> TAMANO_NORMAL;
            case GRANDE -> TAMANO_GRANDE;
            case MUY_GRANDE -> TAMANO_MUY_GRANDE;
        };
    }

    static TamanoFuente tamanoDe(String etiqueta) {
        if (TAMANO_PEQUENO.equals(etiqueta)) {
            return TamanoFuente.PEQUENO;
        }
        if (TAMANO_GRANDE.equals(etiqueta)) {
            return TamanoFuente.GRANDE;
        }
        if (TAMANO_MUY_GRANDE.equals(etiqueta)) {
            return TamanoFuente.MUY_GRANDE;
        }
        return TamanoFuente.NORMAL;
    }

    static String etiquetaTipografia(TipografiaLectura tipografia) {
        return switch (tipografia) {
            case SERIF -> TIPOGRAFIA_SERIF;
            case SANS -> TIPOGRAFIA_SANS;
            case MONO -> TIPOGRAFIA_MONO;
        };
    }

    static TipografiaLectura tipografiaDe(String etiqueta) {
        if (TIPOGRAFIA_SANS.equals(etiqueta)) {
            return TipografiaLectura.SANS;
        }
        if (TIPOGRAFIA_MONO.equals(etiqueta)) {
            return TipografiaLectura.MONO;
        }
        return TipografiaLectura.SERIF;
    }

    private static String etiquetaVista(VistaBiblioteca vista) {
        return switch (vista) {
            case TODOS -> VISTA_TODOS;
            case RECIENTES -> VISTA_RECIENTES;
            case FAVORITOS -> VISTA_FAVORITOS;
            case DESCARGADOS -> VISTA_DESCARGADOS;
            case LEIDOS -> VISTA_LEIDOS;
            case NO_LEIDOS -> VISTA_NO_LEIDOS;
        };
    }

    private static VistaBiblioteca vistaDe(String etiqueta) {
        if (VISTA_RECIENTES.equals(etiqueta)) {
            return VistaBiblioteca.RECIENTES;
        }
        if (VISTA_FAVORITOS.equals(etiqueta)) {
            return VistaBiblioteca.FAVORITOS;
        }
        if (VISTA_DESCARGADOS.equals(etiqueta)) {
            return VistaBiblioteca.DESCARGADOS;
        }
        if (VISTA_LEIDOS.equals(etiqueta)) {
            return VistaBiblioteca.LEIDOS;
        }
        if (VISTA_NO_LEIDOS.equals(etiqueta)) {
            return VistaBiblioteca.NO_LEIDOS;
        }
        return VistaBiblioteca.TODOS;
    }
}
