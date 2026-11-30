package pe.edu.utp.libreriadigital.controller;

import java.util.List;
import java.util.Objects;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.EstadoLectura;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Book details screen (DESIGN.md section 5): cover on the left, book
 * information on the right, favourite, add-to-cart and add-to-collection
 * actions. Pure coordination; every change goes through the services in
 * {@link AppContext}. Buttons whose screens do not exist yet are simply
 * not shown.
 */
public class DetalleController {

    /** Total horizontal padding of the screen (40 px on each side). */
    private static final double RELEVOES = 80;
    /** Cover width and gap used to decide the side-by-side layout. */
    private static final double PORTADA_ANCHO = 220;
    private static final double HUECO = 36;
    private static final double INFO_MINIMO = 380;
    private static final double INFO_MAXIMO = 640;

    private AppContext contexto;
    private Usuario usuario;
    private CarritoModelo carrito;
    private Libro libro;
    private Runnable alVolver;
    private Runnable alLeer;

    @FXML
    private VBox raiz;
    @FXML
    private Button botonVolver;
    @FXML
    private StackPane portada;
    @FXML
    private VBox detalleInfo;
    @FXML
    private Label tituloLabel;
    @FXML
    private Label autorLabel;
    @FXML
    private Label descripcionLabel;
    @FXML
    private Label editorialLabel;
    @FXML
    private Label fechaLabel;
    @FXML
    private Label formatoLabel;
    @FXML
    private Label precioLabel;
    @FXML
    private Label estadoLabel;
    @FXML
    private ProgressBar progresoBarra;
    @FXML
    private Button botonEstado;
    @FXML
    private Button botonFavorito;
    @FXML
    private Button botonAgregarCarrito;
    @FXML
    private Button botonLeer;
    @FXML
    private MenuButton botonColeccion;

    /**
     * Binds context, user, cart, book, the back action and the read action,
     * then paints the screen.
     */
    public void preparar(AppContext contexto, Usuario usuario, CarritoModelo carrito,
            Libro libro, Runnable alVolver, Runnable alLeer) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.carrito = Objects.requireNonNull(carrito);
        this.libro = Objects.requireNonNull(libro);
        this.alVolver = Objects.requireNonNull(alVolver);
        this.alLeer = Objects.requireNonNull(alLeer);
        pintar();
        refrescarColeccionesMenu();
        raiz.widthProperty().addListener((obs, anterior, nuevo) -> ajustarAlAncho(nuevo.doubleValue()));
        ajustarAlAncho(raiz.getWidth());
    }

    /**
     * Sizes the information column so the cover and the text sit side by
     * side (DESIGN.md §5) when there is room, and lets the FlowPane wrap the
     * text below the cover in the narrow 600 px default viewport.
     */
    private void ajustarAlAncho(double ancho) {
        double util = Math.max(0, ancho - RELEVOES);
        double paraLadoALado = util - PORTADA_ANCHO - HUECO;
        if (paraLadoALado >= INFO_MINIMO) {
            detalleInfo.setPrefWidth(Math.min(INFO_MAXIMO, paraLadoALado));
        } else {
            detalleInfo.setPrefWidth(util);
        }
    }

    private void pintar() {
        tituloLabel.setText(libro.getTitulo());
        autorLabel.setText(libro.getAutor());

        String descripcion = libro.getDescripcion();
        boolean hayDescripcion = !descripcion.isBlank();
        descripcionLabel.setText(descripcion);
        descripcionLabel.setVisible(hayDescripcion);
        descripcionLabel.setManaged(hayDescripcion);

        editorialLabel.setText("Editorial: " + libro.getEditorial());

        boolean hayFecha = libro.getFechaPublicacion() != null;
        fechaLabel.setText(hayFecha
                ? "Fecha de publicación: " + libro.getFechaPublicacion()
                : "");
        fechaLabel.setVisible(hayFecha);
        fechaLabel.setManaged(hayFecha);

        formatoLabel.setText("Formato: " + libro.getFormato().name());
        precioLabel.setText("Precio: " + libro.getPrecio().toPlainString());
        estadoLabel.setText("Estado de lectura: " + etiquetaEstado(libro.getEstadoLectura()));

        Double progreso = ModeloBiblioteca.progresoLectura(libro.getEstadoLectura());
        boolean hayProgreso = progreso != null;
        progresoBarra.setVisible(hayProgreso);
        progresoBarra.setManaged(hayProgreso);
        progresoBarra.setMaxWidth(Double.MAX_VALUE);
        if (hayProgreso) {
            progresoBarra.setProgress(progreso);
        }

        botonFavorito.setText(libro.isFavorito()
                ? "Quitar de favoritos."
                : "Marcar como favorito.");

        botonEstado.setText(libro.getEstadoLectura() == EstadoLectura.LEIDO
                ? "Marcar como sin leer."
                : "Marcar como leído.");

        // Only an imported EPUB can open the reader (S9); PDF stays hidden
        // until its dependency decision is made (log L8).
        boolean sePuedeLeer = libro.getFormato() == FormatoLibro.EPUB
                && libro.getRutaArchivo() != null
                && !libro.getRutaArchivo().isBlank();
        botonLeer.setVisible(sePuedeLeer);
        botonLeer.setManaged(sePuedeLeer);

        Portadas.rellenar(portada, libro, 220, 308);
    }

    private String etiquetaEstado(EstadoLectura estado) {
        return switch (estado) {
            case SIN_LEER -> "Sin leer";
            case EN_LECTURA -> "En lectura";
            case LEIDO -> "Leído";
        };
    }

    private void refrescarColeccionesMenu() {
        botonColeccion.getItems().clear();
        List<Coleccion> colecciones;
        try {
            colecciones = contexto.getServicioColecciones().listar(usuario);
        } catch (AutenticacionException fallo) {
            botonColeccion.setDisable(true);
            return;
        }
        botonColeccion.setDisable(colecciones.isEmpty());
        for (Coleccion coleccion : colecciones) {
            MenuItem item = new MenuItem(coleccion.getNombre());
            item.setOnAction(evento -> agregarAColeccion(coleccion));
            botonColeccion.getItems().add(item);
        }
    }

    private void agregarAColeccion(Coleccion coleccion) {
        try {
            contexto.getServicioColecciones()
                    .agregarLibro(usuario, coleccion.getId(), libro.getId());
            Alert confirmacion = new Alert(Alert.AlertType.INFORMATION);
            confirmacion.setTitle("Agregar a colección");
            confirmacion.setHeaderText("Agregado a la colección");
            confirmacion.setContentText("«" + libro.getTitulo() + "» se agregó a «"
                    + coleccion.getNombre() + "».");
            confirmacion.showAndWait();
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudo agregar a la colección", fallo.getMessage());
        }
    }

    @FXML
    private void alternarFavorito() {
        boolean nuevo = !libro.isFavorito();
        try {
            contexto.getServicioLibros().marcarFavorito(usuario, libro.getId(), nuevo);
            libro.setFavorito(nuevo);
            botonFavorito.setText(nuevo
                    ? "Quitar de favoritos."
                    : "Marcar como favorito.");
        } catch (AutenticacionException | PersistenciaException fallo) {
            mostrarError("No se pudo actualizar el favorito", fallo.getMessage());
        }
    }

    /** Manual reading-state toggle (S2): leído ⇄ sin leer. */
    @FXML
    private void alternarEstadoLectura() {
        boolean marcarLeido = libro.getEstadoLectura() != EstadoLectura.LEIDO;
        try {
            if (marcarLeido) {
                contexto.getServicioLibros().marcarLeido(usuario, libro.getId());
            } else {
                contexto.getServicioLibros().marcarSinLeido(usuario, libro.getId());
            }
            pintar();
        } catch (AutenticacionException | PersistenciaException fallo) {
            mostrarError("No se pudo actualizar el estado de lectura", fallo.getMessage());
        }
    }

    @FXML
    private void agregarAlCarrito() {
        carrito.agregar(libro);
    }

    /** Opens the reader for this imported EPUB (DESIGN §6, S9). */
    @FXML
    private void leer() {
        alLeer.run();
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
}
