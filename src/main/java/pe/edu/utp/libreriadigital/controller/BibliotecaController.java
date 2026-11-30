package pe.edu.utp.libreriadigital.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.scene.control.SelectionMode;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;

/**
 * Library screen: header (title, count, sort options), book-card grid and
 * empty states. Filters and copy come from {@link ModeloBiblioteca}; data
 * access only through services.
 */
public class BibliotecaController {

    private final ModeloBiblioteca modelo = new ModeloBiblioteca();

    private AppContext contexto;
    private Usuario usuario;
    private Coleccion coleccionActual;
    private String textoBusqueda = "";
    private VBox tarjetaSeleccionada;
    private Consumer<Libro> alAbrirLibro;
    private Consumer<Coleccion> alCambiarColeccion;
    private Runnable alImportar;

    @FXML
    private VBox raiz;
    @FXML
    private Label tituloSeccion;
    @FXML
    private Label contadorLabel;
    @FXML
    private Label etiquetaOrden;
    @FXML
    private ComboBox<String> ordenCombo;
    @FXML
    private ScrollPane scroll;
    @FXML
    private FlowPane cuadricula;
    @FXML
    private VBox estadoVacio;
    @FXML
    private Label estadoVacioTitulo;
    @FXML
    private Label estadoVacioTexto;
    @FXML
    private FlowPane accionesColeccion;
    @FXML
    private Button botonQuitarLibros;
    @FXML
    private Button botonImportarVacio;

    @FXML
    private void initialize() {
        ordenCombo.getItems().setAll("Más recientes", "Título", "Autor", "Última lectura");
        ordenCombo.getSelectionModel().selectFirst();
        ordenCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            OrdenBiblioteca orden = switch (nuevo == null ? "" : nuevo) {
                case "Título" -> OrdenBiblioteca.TITULO;
                case "Autor" -> OrdenBiblioteca.AUTOR;
                case "Última lectura" -> OrdenBiblioteca.ULTIMA_LECTURA;
                default -> OrdenBiblioteca.INCORPORACION;
            };
            modelo.setOrden(orden);
            recargar();
        });
    }

    /** Binds the context and the authenticated user before any action. */
    public void preparar(AppContext contexto, Usuario usuario) {
        this.contexto = Objects.requireNonNull(contexto);
        this.usuario = Objects.requireNonNull(usuario);
        recargar();
    }

    public void seleccionarVista(VistaBiblioteca vista) {
        coleccionActual = null;
        modelo.setVista(vista);
        mostrarEncabezadoBiblioteca();
        recargar();
    }

    public void buscar(String textoBusqueda) {
        this.textoBusqueda = textoBusqueda == null ? "" : textoBusqueda;
        coleccionActual = null;
        recargar();
    }

    public void mostrarColeccion(Coleccion coleccion) {
        this.coleccionActual = Objects.requireNonNull(coleccion);
        recargar();
    }

    public boolean estaEnColeccion() {
        return coleccionActual != null;
    }

    /** Callback invoked when the user opens a book's details screen. */
    public void alAbrirLibro(Consumer<Libro> accion) {
        this.alAbrirLibro = accion;
    }

    /**
     * Callback invoked after any change to the current collection: receives
     * the updated collection, or {@code null} when it was deleted, so the
     * shell can refresh the sidebar and leave the section.
     */
    public void alCambiarColeccion(Consumer<Coleccion> accion) {
        this.alCambiarColeccion = accion;
    }

    /**
     * Callback invoked by the empty state's import button, so the shell owns
     * the file-chooser and metadata flow (DESIGN §9).
     */
    public void alImportar(Runnable accion) {
        this.alImportar = accion;
    }

    @FXML
    private void importarDesdeEstadoVacio() {
        if (alImportar != null) {
            alImportar.run();
        }
    }

    /** Renames the current collection and repaints header and sidebar. */
    public void renombrarColeccion(String nuevoNombre) {
        if (coleccionActual == null) {
            return;
        }
        try {
            contexto.getServicioColecciones()
                    .renombrar(usuario, coleccionActual.getId(), nuevoNombre);
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudo renombrar la colección", fallo.getMessage());
        }
        recargar();
        notificarCambio();
    }

    /** Adds the given books to the current collection; empty list is a no-op. */
    public void agregarLibrosA(List<Libro> libros) {
        if (coleccionActual == null || libros.isEmpty()) {
            return;
        }
        try {
            for (Libro libro : libros) {
                contexto.getServicioColecciones().agregarLibro(
                        usuario, coleccionActual.getId(), libro.getId());
            }
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudieron agregar los libros", fallo.getMessage());
        }
        recargar();
        notificarCambio();
    }

    /** Removes the given books from the current collection. */
    public void quitarLibrosDe(List<Libro> libros) {
        if (coleccionActual == null || libros.isEmpty()) {
            return;
        }
        try {
            for (Libro libro : libros) {
                contexto.getServicioColecciones().quitarLibro(
                        usuario, coleccionActual.getId(), libro.getId());
            }
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudieron quitar los libros", fallo.getMessage());
        }
        recargar();
        notificarCambio();
    }

    /** Deletes the current collection and reports it with a null callback. */
    public void eliminarColeccion() {
        if (coleccionActual == null) {
            return;
        }
        try {
            contexto.getServicioColecciones()
                    .eliminar(usuario, coleccionActual.getId());
        } catch (AutenticacionException | AutorizacionException
                | DatoInvalidoException | PersistenciaException fallo) {
            mostrarError("No se pudo eliminar la colección", fallo.getMessage());
            return;
        }
        coleccionActual = null;
        recargar();
        notificarCambio();
    }

    @FXML
    private void renombrar() {
        if (coleccionActual == null) {
            return;
        }
        TextInputDialog dialogo = new TextInputDialog(coleccionActual.getNombre());
        dialogo.setTitle("Renombrar colección");
        dialogo.setHeaderText("Renombrar la colección");
        dialogo.setContentText("Nuevo nombre:");
        dialogo.showAndWait().ifPresent(this::renombrarColeccion);
    }

    @FXML
    private void eliminar() {
        if (coleccionActual == null) {
            return;
        }
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Eliminar colección");
        confirmacion.setHeaderText(
                "¿Eliminar la colección \"" + coleccionActual.getNombre() + "\"?");
        confirmacion.setContentText("Los libros seguirán en la biblioteca.");
        confirmacion.showAndWait()
                .filter(boton -> boton == ButtonType.OK)
                .ifPresent(boton -> eliminarColeccion());
    }

    @FXML
    private void agregarLibros() {
        if (coleccionActual == null) {
            return;
        }
        List<Libro> candidatos = new ArrayList<>();
        for (Libro libro : cargarCatalogo()) {
            if (!coleccionActual.getIdsLibros().contains(libro.getId())) {
                candidatos.add(libro);
            }
        }
        if (candidatos.isEmpty()) {
            mostrarAviso("Agregar libros",
                    "Todos los libros de la biblioteca ya están en esta colección.");
            return;
        }
        dialogoSeleccion(candidatos, "Agregar libros",
                        "Elige los libros que quieres agregar.", "Agregar")
                .showAndWait().ifPresent(this::agregarLibrosA);
    }

    @FXML
    private void quitarLibros() {
        if (coleccionActual == null || coleccionActual.getIdsLibros().isEmpty()) {
            return;
        }
        dialogoSeleccion(librosDeColeccion(cargarCatalogo()), "Quitar libros",
                        "Elige los libros que quieres quitar.", "Quitar")
                .showAndWait().ifPresent(this::quitarLibrosDe);
    }

    /** Multi-select dialog over the given books; cancel returns an empty list. */
    private Dialog<List<Libro>> dialogoSeleccion(List<Libro> opciones, String titulo,
            String encabezado, String textoAccion) {
        ListView<Libro> lista = new ListView<>(FXCollections.observableArrayList(opciones));
        lista.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        lista.setCellFactory(celdas -> new ListCell<Libro>() {
            @Override
            protected void updateItem(Libro item, boolean vacio) {
                super.updateItem(item, vacio);
                setText(vacio || item == null ? null
                        : item.getTitulo() + " — " + item.getAutor());
            }
        });
        lista.setPrefWidth(420);
        lista.setPrefHeight(320);

        Dialog<List<Libro>> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(encabezado);
        ButtonType aplicar = new ButtonType(textoAccion, ButtonType.OK.getButtonData());
        dialogo.getDialogPane().getButtonTypes().addAll(aplicar, ButtonType.CANCEL);
        dialogo.getDialogPane().setContent(lista);
        dialogo.setResultConverter(boton -> boton == aplicar
                ? List.copyOf(lista.getSelectionModel().getSelectedItems())
                : List.of());
        return dialogo;
    }

    private void notificarCambio() {
        if (alCambiarColeccion != null) {
            alCambiarColeccion.accept(coleccionActual);
        }
    }

    private void mostrarAviso(String encabezado, String detalle) {
        Alert aviso = new Alert(Alert.AlertType.INFORMATION);
        aviso.setTitle(encabezado);
        aviso.setHeaderText(encabezado);
        aviso.setContentText(detalle);
        aviso.showAndWait();
    }

    private void mostrarError(String encabezado, String detalle) {
        Alert error = new Alert(Alert.AlertType.ERROR);
        error.setTitle("Error");
        error.setHeaderText(encabezado);
        error.setContentText(detalle == null ? "Error inesperado." : detalle);
        error.showAndWait();
    }

    /** Re-reads the catalogue and repaints the grid (after external changes). */
    public void actualizar() {
        recargar();
    }

    private void mostrarEncabezadoBiblioteca() {
        tituloSeccion.setText("Biblioteca");
        ordenCombo.setVisible(true);
        ordenCombo.setManaged(true);
        etiquetaOrden.setVisible(true);
        etiquetaOrden.setManaged(true);
    }

    private void recargar() {
        List<Libro> catalogo = cargarCatalogo();
        List<Libro> visibles = coleccionActual != null
                ? librosDeColeccion(catalogo)
                : modelo.aplicar(buscarEnCatalogo(catalogo));

        tituloSeccion.setText(coleccionActual != null
                ? coleccionActual.getNombre() : "Biblioteca");
        boolean enBiblioteca = coleccionActual == null;
        ordenCombo.setVisible(enBiblioteca);
        ordenCombo.setManaged(enBiblioteca);
        etiquetaOrden.setVisible(enBiblioteca);
        etiquetaOrden.setManaged(enBiblioteca);

        accionesColeccion.setVisible(!enBiblioteca);
        accionesColeccion.setManaged(!enBiblioteca);
        if (!enBiblioteca) {
            boolean hayLibros = !coleccionActual.getIdsLibros().isEmpty();
            botonQuitarLibros.setVisible(hayLibros);
            botonQuitarLibros.setManaged(hayLibros);
        }

        contadorLabel.setText(visibles.size() == 1
                ? "1 libro" : visibles.size() + " libros");
        renderizar(visibles, catalogo.size());
    }

    private List<Libro> cargarCatalogo() {
        try {
            return contexto.getServicioLibros().listar(usuario);
        } catch (AutenticacionException fallo) {
            return List.of();
        }
    }

    private List<Libro> buscarEnCatalogo(List<Libro> catalogo) {
        if (textoBusqueda.isBlank()) {
            return catalogo;
        }
        try {
            return contexto.getServicioLibros().buscarPorTexto(usuario, textoBusqueda);
        } catch (AutenticacionException fallo) {
            return List.of();
        }
    }

    private List<Libro> librosDeColeccion(List<Libro> catalogo) {
        Map<String, Libro> porId = new HashMap<>();
        catalogo.forEach(libro -> porId.put(libro.getId(), libro));
        List<Libro> libros = new ArrayList<>();
        for (String idLibro : coleccionActual.getIdsLibros()) {
            Libro libro = porId.get(idLibro);
            if (libro != null) {
                libros.add(libro);
            }
        }
        return libros;
    }

    private void renderizar(List<Libro> visibles, int totalCatalogo) {
        cuadricula.getChildren().clear();
        tarjetaSeleccionada = null;

        boolean vacio = visibles.isEmpty();
        scroll.setVisible(!vacio);
        scroll.setManaged(!vacio);
        estadoVacio.setVisible(vacio);
        estadoVacio.setManaged(vacio);

        if (vacio) {
            estadoVacioTitulo.setText(textoVacio(totalCatalogo));
            estadoVacioTexto.setText(textoVacioSecundario(totalCatalogo));
            // The import button belongs to the true empty catalogue only
            // (DESIGN §9), never to "no results" or to a collection view, and
            // only administrators may import.
            boolean importarVisible = coleccionActual == null && totalCatalogo == 0
                    && usuario != null
                    && usuario.getRol() == RolUsuario.ADMINISTRADOR;
            botonImportarVacio.setVisible(importarVisible);
            botonImportarVacio.setManaged(importarVisible);
            return;
        }
        visibles.forEach(libro -> cuadricula.getChildren().add(crearTarjeta(libro)));
    }

    private String textoVacio(int totalCatalogo) {
        if (coleccionActual != null) {
            return ModeloBiblioteca.MENSAJE_COLECCION_VACIA;
        }
        return modelo.mensajeVacio(totalCatalogo);
    }

    private String textoVacioSecundario(int totalCatalogo) {
        if (coleccionActual != null) {
            return "";
        }
        return totalCatalogo <= 0
                ? ModeloBiblioteca.MENSAJE_BIBLIOTECA_VACIA_SECUNDARIO
                : ModeloBiblioteca.MENSAJE_SIN_RESULTADOS_SECUNDARIO;
    }

    private VBox crearTarjeta(Libro libro) {
        StackPane portada = new StackPane();
        portada.getStyleClass().add("book-cover");
        Portadas.rellenar(portada, libro, 150, 210);

        Label titulo = new Label(libro.getTitulo());
        titulo.getStyleClass().add("book-title");
        Label autor = new Label(libro.getAutor());
        autor.getStyleClass().add("book-author");

        VBox tarjeta = new VBox(8, portada, titulo, autor);
        tarjeta.setAlignment(Pos.TOP_CENTER);
        tarjeta.getStyleClass().add("book-card");

        Double progreso = ModeloBiblioteca.progresoLectura(libro.getEstadoLectura());
        // The display preference (S8) hides the bar on every card when off.
        if (progreso != null
                && contexto.getServicioPreferencias().obtener().isMostrarProgreso()) {
            ProgressBar barra = new ProgressBar(progreso);
            barra.getStyleClass().add("book-progress");
            barra.setMaxWidth(Double.MAX_VALUE);
            tarjeta.getChildren().add(barra);
        }

        tarjeta.setOnMouseClicked(evento -> {
            seleccionarTarjeta(tarjeta);
            if (alAbrirLibro != null) {
                alAbrirLibro.accept(libro);
            }
        });
        return tarjeta;
    }

    private void seleccionarTarjeta(VBox tarjeta) {
        if (tarjetaSeleccionada != null) {
            tarjetaSeleccionada.getStyleClass().remove("seleccionado");
        }
        if (tarjetaSeleccionada == tarjeta) {
            tarjetaSeleccionada = null;
            return;
        }
        tarjeta.getStyleClass().add("seleccionado");
        tarjetaSeleccionada = tarjeta;
    }
}
