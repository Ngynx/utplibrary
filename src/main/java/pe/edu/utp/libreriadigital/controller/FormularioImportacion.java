package pe.edu.utp.libreriadigital.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.FormatoLibro;

/**
 * Metadata form for an imported book (DESIGN §9, decision in log L18): title,
 * author, editorial, publication date, price and description. The dialog
 * stays open while a field is invalid — the Importar button's action filter
 * consumes the event and shows the validation message instead of closing.
 */
final class FormularioImportacion {

    /**
     * Values collected by the form, ready for
     * {@code ServicioLibros.registrarImportado} or
     * {@code BookImportService.importarDesdeEuropeana}. {@code formato} is
     * {@code null} for device imports (the extension decides) and set when
     * the Europeana flow shows its format combo (fase 11, S4).
     */
    record DatosImportacion(String titulo, String autor, String editorial,
            LocalDate fechaPublicacion, BigDecimal precio, String descripcion,
            FormatoLibro formato) {
    }

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FormularioImportacion() {
    }

    /** Shows the form for the given file; empty when the user cancels. */
    static Optional<DatosImportacion> mostrar(Window propietario, String nombreArchivo) {
        return mostrar(propietario, nombreArchivo, null, null);
    }

    /**
     * Shows the metadata form, optionally pre-filled (fase 11, S4). When
     * {@code formatoInicial} is given, a format combo is shown so the
     * administrator picks EPUB/PDF for a record that has no file; otherwise
     * the device flow keeps deriving the format from the extension.
     *
     * @param precarga      values to pre-fill, {@code null} for empty fields
     * @param formatoInicial format to pre-select, {@code null} hides the combo
     */
    static Optional<DatosImportacion> mostrar(Window propietario, String nombreArchivo,
            DatosImportacion precarga, FormatoLibro formatoInicial) {
        TextField titulo = new TextField();
        titulo.setPromptText("Título *");
        TextField autor = new TextField();
        autor.setPromptText("Autor *");
        TextField editorial = new TextField();
        editorial.setPromptText("Editorial *");
        TextField fecha = new TextField();
        fecha.setPromptText("Fecha de publicación (dd/MM/yyyy)");
        TextField precio = new TextField();
        precio.setPromptText("Precio * (19.90)");
        TextArea descripcion = new TextArea();
        descripcion.setPromptText("Descripción");
        descripcion.setPrefRowCount(3);

        ComboBox<FormatoLibro> formatoInicialCombo = formatoInicial == null
                ? null
                : new ComboBox<>(FXCollections.observableArrayList(
                        FormatoLibro.EPUB, FormatoLibro.PDF));
        if (formatoInicialCombo != null) {
            formatoInicialCombo.setValue(formatoInicial);
            formatoInicialCombo.setPromptText("Formato *");
        }
        final ComboBox<FormatoLibro> formatoCombo = formatoInicialCombo;

        if (precarga != null) {
            titulo.setText(precarga.titulo() == null ? "" : precarga.titulo());
            autor.setText(precarga.autor() == null ? "" : precarga.autor());
            editorial.setText(precarga.editorial() == null ? "" : precarga.editorial());
            if (precarga.fechaPublicacion() != null) {
                fecha.setText(precarga.fechaPublicacion().format(FORMATO_FECHA));
            }
            precio.setText(precarga.precio() == null ? "" : precarga.precio().toPlainString());
            descripcion.setText(precarga.descripcion() == null ? "" : precarga.descripcion());
        }

        GridPane cuadricula = new GridPane();
        cuadricula.setHgap(10);
        cuadricula.setVgap(10);
        cuadricula.setPadding(new Insets(8));
        ColumnConstraints columnaTexto = new ColumnConstraints();
        columnaTexto.setPercentWidth(35);
        ColumnConstraints columnaCampo = new ColumnConstraints();
        columnaCampo.setPercentWidth(65);
        cuadricula.getColumnConstraints().addAll(columnaTexto, columnaCampo);

        int fila = 0;
        fila = agregarFila(cuadricula, new Label("Título *"), titulo, fila);
        fila = agregarFila(cuadricula, new Label("Autor *"), autor, fila);
        fila = agregarFila(cuadricula, new Label("Editorial *"), editorial, fila);
        fila = agregarFila(cuadricula, new Label("Fecha"), fecha, fila);
        fila = agregarFila(cuadricula, new Label("Precio *"), precio, fila);
        if (formatoCombo != null) {
            fila = agregarFila(cuadricula, new Label("Formato *"), formatoCombo, fila);
        }
        cuadricula.add(new Label("Descripción"), 0, fila);
        cuadricula.add(descripcion, 1, fila);

        Dialog<DatosImportacion> dialogo = new Dialog<>();
        dialogo.initOwner(propietario);
        dialogo.setTitle("Importar libro");
        dialogo.setHeaderText("Datos del libro: " + nombreArchivo);
        ButtonType importar = new ButtonType("Importar", ButtonType.OK.getButtonData());
        dialogo.getDialogPane().getButtonTypes().addAll(importar, ButtonType.CANCEL);
        dialogo.getDialogPane().setContent(cuadricula);
        dialogo.getDialogPane().setPrefWidth(520);

        AtomicReference<DatosImportacion> leido = new AtomicReference<>();
        Node botonImportar = dialogo.getDialogPane().lookupButton(importar);
        botonImportar.addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                leido.set(leer(titulo, autor, editorial, fecha, precio, descripcion,
                        formatoCombo));
            } catch (DatoInvalidoException fallo) {
                evento.consume();
                Alert aviso = new Alert(Alert.AlertType.ERROR);
                aviso.initOwner(propietario);
                aviso.setTitle("Datos incompletos");
                aviso.setHeaderText("Revisa los campos del formulario");
                aviso.setContentText(fallo.getMessage());
                aviso.showAndWait();
            }
        });
        dialogo.setResultConverter(botonDialogo ->
                botonDialogo == importar ? leido.get() : null);
        return Optional.ofNullable(dialogo.showAndWait().orElse(null));
    }

    private static int agregarFila(GridPane cuadricula, Node etiqueta, Node campo, int fila) {
        cuadricula.add(etiqueta, 0, fila);
        cuadricula.add(campo, 1, fila);
        return fila + 1;
    }

    /** Parses the fields, keeping the dialog open when any value is invalid. */
    private static DatosImportacion leer(TextField titulo, TextField autor, TextField editorial,
            TextField fecha, TextField precio, TextArea descripcion,
            ComboBox<FormatoLibro> formatoCombo) {
        if (titulo.getText().isBlank()) {
            throw new DatoInvalidoException("El título es obligatorio.");
        }
        if (autor.getText().isBlank()) {
            throw new DatoInvalidoException("El autor es obligatorio.");
        }
        if (editorial.getText().isBlank()) {
            throw new DatoInvalidoException("La editorial es obligatoria.");
        }

        LocalDate fechaPublicacion = null;
        String textoFecha = fecha.getText().trim();
        if (!textoFecha.isEmpty()) {
            try {
                fechaPublicacion = LocalDate.parse(textoFecha, FORMATO_FECHA);
            } catch (DateTimeParseException fallo) {
                throw new DatoInvalidoException(
                        "La fecha debe tener el formato dd/MM/yyyy, por ejemplo 01/08/2008.");
            }
        }

        String textoPrecio = precio.getText().trim().replace(',', '.');
        if (textoPrecio.isEmpty()) {
            throw new DatoInvalidoException("El precio es obligatorio.");
        }
        BigDecimal importe;
        try {
            importe = new BigDecimal(textoPrecio);
        } catch (NumberFormatException fallo) {
            throw new DatoInvalidoException(
                    "El precio debe ser un número, por ejemplo 19.90.");
        }
        if (importe.signum() < 0) {
            throw new DatoInvalidoException("El precio no puede ser negativo.");
        }

        FormatoLibro formato = formatoCombo == null ? null : formatoCombo.getValue();
        if (formatoCombo != null && formato == null) {
            throw new DatoInvalidoException("El formato es obligatorio.");
        }

        return new DatosImportacion(titulo.getText().trim(), autor.getText().trim(),
                editorial.getText().trim(), fechaPublicacion, importe,
                descripcion.getText().trim(), formato);
    }
}
