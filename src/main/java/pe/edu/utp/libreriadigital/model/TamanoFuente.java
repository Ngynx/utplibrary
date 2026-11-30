package pe.edu.utp.libreriadigital.model;

/**
 * Default font-size presets for the whole application (DESIGN §11,
 * "Tamaño predeterminado de fuente").
 */
public enum TamanoFuente {

    /** Compact size for dense screens. */
    PEQUENO(13),
    /** Application default. */
    NORMAL(15),
    /** Comfortable reading size. */
    GRANDE(17),
    /** Largest preset for accessibility. */
    MUY_GRANDE(19);

    private final int pixeles;

    TamanoFuente(int pixeles) {
        this.pixeles = pixeles;
    }

    /** @return the font size in CSS pixels applied to the scene root */
    public int getPixeles() {
        return pixeles;
    }

    /** @return the preset the application starts with */
    public static TamanoFuente porDefecto() {
        return NORMAL;
    }
}
