package pe.edu.utp.libreriadigital.model;

/**
 * Reading typography presets (DESIGN §11, "Tipografía de lectura"). Stored as
 * a preference now; the EPUB reader (S9) consumes the font family.
 */
public enum TipografiaLectura {

    /** Classic serif face for long-form reading. */
    SERIF("Georgia"),
    /** Neutral sans-serif face. */
    SANS("Helvetica"),
    /** Monospaced face for code-heavy books. */
    MONO("Menlo");

    private final String familia;

    TipografiaLectura(String familia) {
        this.familia = familia;
    }

    /** @return the CSS font-family name handed to the reader */
    public String getFamilia() {
        return familia;
    }

    /** @return the preset the application starts with */
    public static TipografiaLectura porDefecto() {
        return SERIF;
    }
}
