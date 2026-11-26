package pe.edu.utp.libreriadigital.controller;

/**
 * The two visual themes required by DESIGN.md §2.2. Each mode owns one
 * stylesheet class applied to the scene root.
 */
public enum TemaVisual {

    CLARO("tema-claro"),
    OSCURO("tema-oscuro");

    private final String claseEstilo;

    TemaVisual(String claseEstilo) {
        this.claseEstilo = claseEstilo;
    }

    /** @return the style class to set on the scene root for this mode */
    public String getClaseEstilo() {
        return claseEstilo;
    }

    /** @return the mode the application starts in */
    public static TemaVisual porDefecto() {
        return CLARO;
    }

    /** @return the other mode, for the display-options toggle */
    public static TemaVisual siguiente(TemaVisual actual) {
        return actual == CLARO ? OSCURO : CLARO;
    }
}
