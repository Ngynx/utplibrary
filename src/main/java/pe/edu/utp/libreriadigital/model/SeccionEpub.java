package pe.edu.utp.libreriadigital.model;

import java.util.Objects;

/**
 * One readable section of an imported EPUB (DESIGN §6): its heading and
 * its plain text, already stripped of HTML markup.
 *
 * @param titulo heading of the section, or "Sección N" when the chapter
 *               has none
 * @param texto  plain text of the section, ready for the reading area
 */
public record SeccionEpub(String titulo, String texto) {

    public SeccionEpub {
        Objects.requireNonNull(titulo, "El titulo de la seccion es obligatorio");
        Objects.requireNonNull(texto, "El texto de la seccion es obligatorio");
    }
}
