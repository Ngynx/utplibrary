package pe.edu.utp.libreriadigital.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;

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
    private void initialize() {
        ordenCombo.getItems().setAll("Más recientes", "Título", "Autor");
        ordenCombo.getSelectionModel().selectFirst();
        ordenCombo.valueProperty().addListener((obs, anterior, nuevo) -> {
            OrdenBiblioteca orden = switch (nuevo == null ? "" : nuevo) {
                case "Título" -> OrdenBiblioteca.TITULO;
                case "Autor" -> OrdenBiblioteca.AUTOR;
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
        if (progreso != null) {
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
