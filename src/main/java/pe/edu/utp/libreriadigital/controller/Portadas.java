package pe.edu.utp.libreriadigital.controller;

import java.io.File;

import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import pe.edu.utp.libreriadigital.model.Libro;

/**
 * Shared cover rendering: a cover image when the book has a valid cover
 * path, otherwise a generic placeholder with the title's initial. Used by
 * both the library grid and the details screen so the two never drift apart.
 */
final class Portadas {

    private Portadas() {
    }

    /** Fills the container with the book cover or its placeholder initial. */
    static void rellenar(StackPane contenedor, Libro libro, int ancho, int alto) {
        contenedor.getChildren().clear();
        ImageView imagen = imagenDe(libro, ancho, alto);
        if (imagen != null) {
            contenedor.getChildren().add(imagen);
        } else {
            Label inicial = new Label(inicialDe(libro.getTitulo()));
            inicial.getStyleClass().add("cover-inicial");
            contenedor.getChildren().add(inicial);
        }
    }

    /** Cover image at the requested size, or {@code null} when unavailable. */
    static ImageView imagenDe(Libro libro, int ancho, int alto) {
        String ruta = libro.getRutaPortada();
        if (ruta == null || ruta.isBlank() || !new File(ruta).isFile()) {
            return null;
        }
        try {
            ImageView imagen = new ImageView(new File(ruta).toURI().toString());
            imagen.setFitWidth(ancho);
            imagen.setFitHeight(alto);
            imagen.setPreserveRatio(true);
            imagen.getStyleClass().add("book-cover-image");
            return imagen;
        } catch (RuntimeException sinImagen) {
            return null;
        }
    }

    static String inicialDe(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            return "·";
        }
        return titulo.substring(0, 1).toUpperCase();
    }
}
