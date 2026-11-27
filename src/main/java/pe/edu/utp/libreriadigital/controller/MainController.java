package pe.edu.utp.libreriadigital.controller;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Application shell controller: sidebar navigation, top bar (search, theme
 * toggle, overflow menu) and content-area view switching. Coordination only;
 * all data access goes through the services in {@link AppContext}.
 */
public class MainController {

    private static final String BIBLIOTECA_VIEW =
            "/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml";
    private static final String DETALLES_VIEW =
            "/pe/edu/utp/libreriadigital/view/detalles-view.fxml";
    private static final String CARRITO_VIEW =
            "/pe/edu/utp/libreriadigital/view/carrito-view.fxml";

    private AppContext contexto;
    private Usuario usuario;
    private BibliotecaController biblioteca;
    private VBox vistaBiblioteca;
    private String seccionActual = "Biblioteca";
    private TemaVisual tema = TemaVisual.porDefecto();
    private Button itemSeleccionado;
    /** Session-wide cart shared by details, top bar counter and cart screen. */
    private final CarritoModelo carrito = new CarritoModelo();

    @FXML
    private BorderPane raiz;
    @FXML
    private Button botonTodos;
    @FXML
    private Button botonRecientes;
    @FXML
    private Button botonFavoritos;
    @FXML
    private Button botonDescargados;
    @FXML
    private VBox panelColecciones;
    @FXML
    private Button botonCrearColeccion;
    @FXML
    private Button botonInformacion;
    @FXML
    private Label tituloSeccion;
    @FXML
    private TextField campoBusqueda;
    @FXML
    private Button botonCarrito;
    @FXML
    private Button botonTema;
    @FXML
    private StackPane areaContenido;

    /** Binds the context, loads the library view and sets the first section. */
    public void preparar(AppContext contexto, Usuario usuario) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);

        carrito.setAlCambiar(this::actualizarContadorCarrito);
        actualizarContadorCarrito();

        cargarVistaBiblioteca();
        refrescarColecciones();
        seleccionarVista(VistaBiblioteca.TODOS, botonTodos);

        campoBusqueda.textProperty().addListener((obs, anterior, texto) -> {
            if (biblioteca.estaEnColeccion()) {
                seleccionarVista(VistaBiblioteca.TODOS, botonTodos);
            }
            biblioteca.buscar(texto);
        });
    }

    private void cargarVistaBiblioteca() {
        try {
            URL recurso = getClass().getResource(BIBLIOTECA_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + BIBLIOTECA_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            VBox vista = loader.load();
            biblioteca = loader.getController();
            biblioteca.preparar(contexto, usuario);
            biblioteca.alAbrirLibro(this::abrirDetalles);
            vistaBiblioteca = vista;
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            throw new IllegalStateException("No se pudo cargar la vista de biblioteca.", fallo);
        }
    }

    @FXML
    private void seleccionarTodos() {
        seleccionarVista(VistaBiblioteca.TODOS, botonTodos);
    }

    @FXML
    private void seleccionarRecientes() {
        seleccionarVista(VistaBiblioteca.RECIENTES, botonRecientes);
    }

    @FXML
    private void seleccionarFavoritos() {
        seleccionarVista(VistaBiblioteca.FAVORITOS, botonFavoritos);
    }

    @FXML
    private void seleccionarDescargados() {
        seleccionarVista(VistaBiblioteca.DESCARGADOS, botonDescargados);
    }

    private void seleccionarVista(VistaBiblioteca vista, Button item) {
        marcarSeleccionado(item);
        seccionActual = etiquetaDeVista(vista);
        tituloSeccion.setText(seccionActual);
        biblioteca.seleccionarVista(vista);
    }

    private String etiquetaDeVista(VistaBiblioteca vista) {
        return switch (vista) {
            case TODOS -> "Biblioteca";
            case RECIENTES -> "Recientes";
            case FAVORITOS -> "Favoritos";
            case DESCARGADOS -> "Descargados";
        };
    }

    @FXML
    private void crearColeccion() {
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.setTitle("Nueva colección");
        dialogo.setHeaderText("Crear una colección");
        dialogo.setContentText("Nombre:");
        dialogo.showAndWait().ifPresent(nombre -> {
            try {
                contexto.getServicioColecciones().crear(usuario, nombre);
                refrescarColecciones();
            } catch (AutenticacionException | DatoInvalidoException
                    | PersistenciaException fallo) {
                mostrarError("No se pudo crear la colección", fallo.getMessage());
            }
        });
    }

    private void refrescarColecciones() {
        panelColecciones.getChildren().clear();
        try {
            for (Coleccion coleccion
                    : contexto.getServicioColecciones().listar(usuario)) {
                Button item = new Button(etiquetaColeccion(coleccion));
                item.setMaxWidth(Double.MAX_VALUE);
                item.getStyleClass().add("sidebar-item");
                item.setOnAction(evento -> abrirColeccion(coleccion, item));
                panelColecciones.getChildren().add(item);
            }
        } catch (AutenticacionException fallo) {
            mostrarError("No se pudieron cargar las colecciones", fallo.getMessage());
        }
    }

    private String etiquetaColeccion(Coleccion coleccion) {
        int cantidad = coleccion.getIdsLibros().size();
        return coleccion.getNombre() + "  ·  " + (cantidad == 1 ? "1 libro" : cantidad + " libros");
    }

    private void abrirColeccion(Coleccion coleccion, Button item) {
        campoBusqueda.clear();
        marcarSeleccionado(item);
        seccionActual = coleccion.getNombre();
        tituloSeccion.setText(seccionActual);
        biblioteca.mostrarColeccion(coleccion);
    }

    /** Replaces the content area with the book's details screen (DESIGN §5). */
    private void abrirDetalles(Libro libro) {
        try {
            URL recurso = getClass().getResource(DETALLES_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + DETALLES_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            VBox vista = loader.load();
            DetalleController controlador = loader.getController();
            controlador.preparar(contexto, usuario, carrito, libro, this::volverABiblioteca);
            tituloSeccion.setText(libro.getTitulo());
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudieron cargar los detalles", fallo.getMessage());
        }
    }

    /** Replaces the content area with the cart screen (S4). */
    @FXML
    private void abrirCarrito() {
        try {
            URL recurso = getClass().getResource(CARRITO_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + CARRITO_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            Parent vista = loader.load();
            CarritoController controlador = loader.getController();
            controlador.preparar(contexto, usuario, carrito, this::volverABiblioteca);
            tituloSeccion.setText("Carrito");
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudo cargar el carrito", fallo.getMessage());
        }
    }

    /** Returns to the library, refreshing it so changes show up. */
    private void volverABiblioteca() {
        areaContenido.getChildren().setAll(vistaBiblioteca);
        tituloSeccion.setText(seccionActual);
        biblioteca.actualizar();
    }

    private void actualizarContadorCarrito() {
        botonCarrito.setText("Carrito (" + carrito.cantidadArticulos() + ")");
    }

    private void marcarSeleccionado(Button item) {
        if (itemSeleccionado != null) {
            itemSeleccionado.getStyleClass().remove("seleccionado");
        }
        item.getStyleClass().add("seleccionado");
        itemSeleccionado = item;
    }

    @FXML
    private void alternarTema() {
        tema = TemaVisual.siguiente(tema);
        botonTema.setText(tema == TemaVisual.CLARO ? "Modo oscuro" : "Modo claro");
        Parent raizEscena = raiz.getScene().getRoot();
        raizEscena.getStyleClass().remove(TemaVisual.CLARO.getClaseEstilo());
        raizEscena.getStyleClass().remove(TemaVisual.OSCURO.getClaseEstilo());
        raizEscena.getStyleClass().add(tema.getClaseEstilo());
    }

    @FXML
    private void mostrarInformacion() {
        Alert informacion = new Alert(Alert.AlertType.INFORMATION);
        informacion.setTitle("Información");
        informacion.setHeaderText("Librería Digital UTP");
        informacion.setContentText("Prototipo académico de biblioteca digital.\n"
                + "Java " + System.getProperty("java.version")
                + " · JavaFX " + System.getProperty("javafx.version", "desconocida"));
        informacion.showAndWait();
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }
}
