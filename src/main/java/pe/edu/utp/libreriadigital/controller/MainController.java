package pe.edu.utp.libreriadigital.controller;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.SeccionEpub;
import pe.edu.utp.libreriadigital.model.TamanoFuente;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;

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
    private static final String COMPRAS_VIEW =
            "/pe/edu/utp/libreriadigital/view/compras-view.fxml";
    private static final String CONFIGURACION_VIEW =
            "/pe/edu/utp/libreriadigital/view/configuracion-view.fxml";
    private static final String LECTOR_VIEW =
            "/pe/edu/utp/libreriadigital/view/lector-view.fxml";
    private static final String EUROPEANA_VIEW =
            "/pe/edu/utp/libreriadigital/view/europeana-view.fxml";

    private AppContext contexto;
    private Usuario usuario;
    private Runnable alCerrarSesion;
    private BibliotecaController biblioteca;
    private VBox vistaBiblioteca;
    private String seccionActual = "Biblioteca";
    private TemaVisual tema = TemaVisual.porDefecto();
    private Button itemSeleccionado;
    /** Last library sidebar item; restored when leaving the Compras section. */
    private Button itemBiblioteca;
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
    private Button botonLeidos;
    @FXML
    private Button botonNoLeidos;
    @FXML
    private VBox panelColecciones;
    @FXML
    private Button botonCrearColeccion;
    @FXML
    private Button botonCompras;
    @FXML
    private Button botonConfiguracion;
    @FXML
    private Button botonInformacion;
    @FXML
    private Label tituloSeccion;
    @FXML
    private TextField campoBusqueda;
    @FXML
    private Button botonCarrito;
    @FXML
    private Button botonImportar;
    @FXML
    private Button botonTema;
    @FXML
    private StackPane areaContenido;

    /**
     * Binds the context, loads the library view and sets the first section.
     * {@code alCerrarSesion} returns the shell to the login screen.
     */
    public void preparar(AppContext contexto, Usuario usuario, Runnable alCerrarSesion) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        this.alCerrarSesion = Objects.requireNonNull(alCerrarSesion,
                "El cierre de sesion es obligatorio");

        carrito.setAlCambiar(this::actualizarContadorCarrito);
        actualizarContadorCarrito();

        // Stored preferences apply at startup (S8): theme, font size and the
        // first library section.
        Preferencias preferencias = contexto.getServicioPreferencias().obtener();
        aplicarTema(preferencias.getTema());
        aplicarTamanoFuente(preferencias.getTamanoFuente());

        cargarVistaBiblioteca();
        refrescarColecciones();
        seleccionarVista(preferencias.getVistaInicial(),
                botonDe(preferencias.getVistaInicial()));

        // Import is an administrator-only action (DESIGN §9): hide it from
        // customers both in the top bar and in the empty state.
        boolean puedeImportar = usuario.getRol() == RolUsuario.ADMINISTRADOR;
        botonImportar.setVisible(puedeImportar);
        botonImportar.setManaged(puedeImportar);
        biblioteca.alImportar(this::importar);

        biblioteca.alCambiarColeccion(coleccion -> {
            refrescarColecciones();
            if (coleccion == null) {
                seleccionarVista(VistaBiblioteca.TODOS, botonTodos);
            } else {
                seccionActual = coleccion.getNombre();
                tituloSeccion.setText(seccionActual);
            }
        });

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
            loader.setClassLoader(getClass().getClassLoader());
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

    @FXML
    private void seleccionarLeidos() {
        seleccionarVista(VistaBiblioteca.LEIDOS, botonLeidos);
    }

    @FXML
    private void seleccionarNoLeidos() {
        seleccionarVista(VistaBiblioteca.NO_LEIDOS, botonNoLeidos);
    }

    private void seleccionarVista(VistaBiblioteca vista, Button item) {
        marcarSeleccionado(item);
        itemBiblioteca = itemSeleccionado;
        seccionActual = etiquetaDeVista(vista);
        tituloSeccion.setText(seccionActual);
        biblioteca.seleccionarVista(vista);
        areaContenido.getChildren().setAll(vistaBiblioteca);
    }

    private String etiquetaDeVista(VistaBiblioteca vista) {
        return switch (vista) {
            case TODOS -> "Biblioteca";
            case RECIENTES -> "Recientes";
            case FAVORITOS -> "Favoritos";
            case DESCARGADOS -> "Descargados";
            case LEIDOS -> "Leídos";
            case NO_LEIDOS -> "No leídos";
        };
    }

    private Button botonDe(VistaBiblioteca vista) {
        return switch (vista) {
            case TODOS -> botonTodos;
            case RECIENTES -> botonRecientes;
            case FAVORITOS -> botonFavoritos;
            case DESCARGADOS -> botonDescargados;
            case LEIDOS -> botonLeidos;
            case NO_LEIDOS -> botonNoLeidos;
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
        itemBiblioteca = itemSeleccionado;
        seccionActual = coleccion.getNombre();
        tituloSeccion.setText(seccionActual);
        biblioteca.mostrarColeccion(coleccion);
        areaContenido.getChildren().setAll(vistaBiblioteca);
    }

    /** Replaces the content area with the book's details screen (DESIGN §5). */
    private void abrirDetalles(Libro libro) {
        try {
            URL recurso = getClass().getResource(DETALLES_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + DETALLES_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            loader.setClassLoader(getClass().getClassLoader());
            VBox vista = loader.load();
            DetalleController controlador = loader.getController();
            controlador.preparar(contexto, usuario, carrito, libro,
                    this::volverABiblioteca, () -> abrirLector(libro));
            tituloSeccion.setText(libro.getTitulo());
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudieron cargar los detalles", fallo.getMessage());
        }
    }

    /**
     * Replaces the content area with the reader screen (DESIGN §6, S9).
     * The screen is transient: it never marks a sidebar section, so going
     * back always returns to the library.
     */
    private void abrirLector(Libro libro) {
        try {
            // EPUB needs its sections extracted; PDF pages come from the
            // file itself (fase-10 S1/S6).
            List<SeccionEpub> secciones = libro.getFormato() == FormatoLibro.PDF
                    ? List.of()
                    : contexto.getServicioLectura().cargarSecciones(libro);
            URL recurso = getClass().getResource(LECTOR_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + LECTOR_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            loader.setClassLoader(getClass().getClassLoader());
            Parent vista = loader.load();
            LectorController controlador = loader.getController();
            controlador.preparar(contexto, usuario, libro, secciones,
                    this::volverABiblioteca);
            tituloSeccion.setText("Lector");
            areaContenido.getChildren().setAll(vista);
        } catch (DatoInvalidoException | IOException fallo) {
            mostrarError("No se pudo abrir el lector", fallo.getMessage());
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
            loader.setClassLoader(getClass().getClassLoader());
            Parent vista = loader.load();
            CarritoController controlador = loader.getController();
            controlador.preparar(contexto, usuario, carrito, this::volverABiblioteca);
            tituloSeccion.setText("Carrito");
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudo cargar el carrito", fallo.getMessage());
        }
    }

    /** Replaces the content area with the purchase history (S5). */
    @FXML
    private void abrirCompras() {
        try {
            URL recurso = getClass().getResource(COMPRAS_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + COMPRAS_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            loader.setClassLoader(getClass().getClassLoader());
            Parent vista = loader.load();
            ComprasController controlador = loader.getController();
            controlador.preparar(contexto, usuario, this::volverABiblioteca);
            campoBusqueda.clear();
            marcarSeleccionado(botonCompras);
            tituloSeccion.setText("Compras");
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudo cargar el historial de compras", fallo.getMessage());
        }
    }

    /**
     * Imports a book (DESIGN §9, fase 11 S5): the administrator picks a
     * source — a local EPUB/PDF file (existing flow) or a Europeana search
     * whose result is imported as metadata-only.
     */
    @FXML
    private void importar() {
        ButtonType desdeDispositivo = new ButtonType("Desde el dispositivo",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType desdeEuropeana = new ButtonType("Europeana",
                ButtonBar.ButtonData.NO);
        Alert eleccion = new Alert(Alert.AlertType.CONFIRMATION);
        eleccion.initOwner(raiz.getScene().getWindow());
        eleccion.setTitle("Importar libro");
        eleccion.setHeaderText("¿Desde dónde quieres importar?");
        eleccion.setContentText(
                "Elige un archivo del dispositivo o busca metadatos en Europeana.");
        eleccion.getButtonTypes().setAll(desdeDispositivo, desdeEuropeana,
                ButtonType.CANCEL);
        Optional<ButtonType> respuesta = eleccion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() == ButtonType.CANCEL) {
            return;
        }
        if (respuesta.get() == desdeEuropeana) {
            abrirEuropeana();
            return;
        }
        importarDesdeDispositivo();
    }

    /** Existing device flow: pick an EPUB/PDF and fill in its metadata. */
    private void importarDesdeDispositivo() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Importar libro");
        selector.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Libros digitales (EPUB, PDF)",
                        "*.epub", "*.EPUB", "*.pdf", "*.PDF"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*"));
        File archivo = selector.showOpenDialog(raiz.getScene().getWindow());
        if (archivo == null) {
            return;
        }
        FormularioImportacion.mostrar(raiz.getScene().getWindow(), archivo.getName())
                .ifPresent(datos -> registrarImportacion(archivo.toPath(), datos));
    }

    /**
     * Replaces the content area with the Europeana search screen (fase 11,
     * S5). Like the reader, the screen is transient: it never marks a
     * sidebar section, so going back always returns to the library
     * refreshed.
     */
    private void abrirEuropeana() {
        try {
            URL recurso = getClass().getResource(EUROPEANA_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + EUROPEANA_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            loader.setClassLoader(getClass().getClassLoader());
            Parent vista = loader.load();
            EuropeanaController controlador = loader.getController();
            controlador.preparar(contexto, usuario, this::volverABiblioteca);
            tituloSeccion.setText("Europeana");
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudo abrir la búsqueda en Europeana",
                    fallo.getMessage());
        }
    }

    private void registrarImportacion(Path archivoOrigen,
            FormularioImportacion.DatosImportacion datos) {
        try {
            contexto.getServicioLibros().registrarImportado(usuario, archivoOrigen,
                    datos.titulo(), datos.autor(), datos.editorial(),
                    datos.fechaPublicacion(), datos.precio(), datos.descripcion());
            biblioteca.actualizar();
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudo importar el libro", fallo.getMessage());
        }
    }

    /** Returns to the library, refreshing it so changes show up. */
    private void volverABiblioteca() {
        if (itemBiblioteca != null) {
            marcarSeleccionado(itemBiblioteca);
        }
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

    /**
     * Applies the theme to the shell root and keeps the toggle label in
     * sync. Operates on the root node itself so it also works during
     * startup, before the scene exists.
     */
    private void aplicarTema(TemaVisual nuevo) {
        tema = Objects.requireNonNull(nuevo, "El tema es obligatorio");
        botonTema.setText(tema == TemaVisual.CLARO ? "Modo oscuro" : "Modo claro");
        raiz.getStyleClass().remove(TemaVisual.CLARO.getClaseEstilo());
        raiz.getStyleClass().remove(TemaVisual.OSCURO.getClaseEstilo());
        raiz.getStyleClass().add(tema.getClaseEstilo());
    }

    /** Applies the global default font size to the whole application (S8). */
    private void aplicarTamanoFuente(TamanoFuente tamano) {
        raiz.setStyle("-fx-font-size: "
                + Objects.requireNonNull(tamano, "El tamano es obligatorio")
                        .getPixeles()
                + "px;");
    }

    @FXML
    private void alternarTema() {
        TemaVisual nuevo = TemaVisual.siguiente(tema);
        aplicarTema(nuevo);
        try {
            contexto.getServicioPreferencias().guardar(
                    contexto.getServicioPreferencias().obtener().conTema(nuevo));
        } catch (PersistenciaException fallo) {
            mostrarError("No se pudo guardar el tema", fallo.getMessage());
        }
    }

    /** Replaces the content area with the preferences screen (S8). */
    @FXML
    private void abrirConfiguracion() {
        try {
            URL recurso = getClass().getResource(CONFIGURACION_VIEW);
            if (recurso == null) {
                throw new IOException("No se encontro el recurso: " + CONFIGURACION_VIEW);
            }
            FXMLLoader loader = new FXMLLoader(recurso);
            loader.setClassLoader(getClass().getClassLoader());
            Parent vista = loader.load();
            ConfiguracionController controlador = loader.getController();
            controlador.preparar(contexto, usuario, this::volverABiblioteca,
                    this::aplicarTema, this::aplicarTamanoFuente);
            campoBusqueda.clear();
            marcarSeleccionado(botonConfiguracion);
            tituloSeccion.setText("Configuración");
            areaContenido.getChildren().setAll(vista);
        } catch (IOException fallo) {
            mostrarError("No se pudo cargar la configuración", fallo.getMessage());
        }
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

    /**
     * Ends the current session and hands control back to the shell, which
     * swaps the scene for a fresh login screen (no session state survives
     * the swap: every holder of the user lives in this scene only).
     */
    @FXML
    private void cerrarSesion() {
        alCerrarSesion.run();
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }
}
