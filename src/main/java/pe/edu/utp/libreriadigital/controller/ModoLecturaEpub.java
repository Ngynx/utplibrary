package pe.edu.utp.libreriadigital.controller;

import java.util.List;
import java.util.Objects;

import javafx.scene.image.ImageView;
import javafx.scene.text.Text;
import pe.edu.utp.libreriadigital.model.SeccionEpub;

/**
 * EPUB reading mode (fase-10 S6): paints section text into the existing
 * reading surface. The extraction engine ({@code ServicioLectura}) stays
 * outside the UI; this class only chooses what text the screen shows.
 */
public final class ModoLecturaEpub implements ModoLectura {

    private final Text texto;
    private final List<SeccionEpub> secciones;

    /**
     * @param texto      reading-surface text node
     * @param imagen     page image hidden in this mode
     * @param secciones  extracted sections in reading order, not empty
     */
    public ModoLecturaEpub(Text texto, ImageView imagen,
            List<SeccionEpub> secciones) {
        this.texto = Objects.requireNonNull(texto, "El texto es obligatorio");
        Objects.requireNonNull(imagen, "La imagen es obligatoria");
        this.secciones = List.copyOf(Objects.requireNonNull(secciones,
                "Las secciones son obligatorias"));
        if (this.secciones.isEmpty()) {
            throw new pe.edu.utp.libreriadigital.exception.DatoInvalidoException(
                    "El libro no contiene secciones legibles.");
        }
        // The PDF surface stays out of the way (hidden by default in FXML
        // as well; this covers controllers built in tests).
        imagen.setVisible(false);
        imagen.setManaged(false);
    }

    @Override
    public void pintar(int indice) {
        texto.setText(secciones.get(indice).texto());
    }

    @Override
    public String etiqueta(int indice, int total) {
        return "Sección " + (indice + 1) + " de " + total;
    }

    @Override
    public boolean admiteTipografia() {
        return true;
    }

    @Override
    public boolean admiteZoom() {
        return false;
    }

    @Override
    public void aplicarZoom(double escala) {
        // Sections are reflowed text: width comes from the margins combo.
    }
}
