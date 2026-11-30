package pe.edu.utp.libreriadigital.model;

import java.util.Objects;

/**
 * Singleton user-preferences record persisted in {@code preferencias.xml}
 * (DESIGN §11). Immutable: each change returns a copy keeping the fixed id,
 * so the repository always holds exactly one entity.
 */
public final class Preferencias implements Identificable {

    /** Fixed id: the application keeps exactly one preferences record. */
    public static final String ID_UNICA = "preferencias";

    private final String id;
    private final TemaVisual tema;
    private final TamanoFuente tamanoFuente;
    private final TipografiaLectura tipografiaLectura;
    private final boolean mostrarProgreso;
    private final VistaBiblioteca vistaInicial;

    /**
     * @param tema              global visual theme
     * @param tamanoFuente      global default font size
     * @param tipografiaLectura reading typography consumed by the reader
     * @param mostrarProgreso   show the reading-progress bar on library cards
     * @param vistaInicial      library section selected at startup
     */
    public Preferencias(TemaVisual tema, TamanoFuente tamanoFuente,
            TipografiaLectura tipografiaLectura, boolean mostrarProgreso,
            VistaBiblioteca vistaInicial) {
        this(ID_UNICA, tema, tamanoFuente, tipografiaLectura, mostrarProgreso,
                vistaInicial);
    }

    private Preferencias(String id, TemaVisual tema, TamanoFuente tamanoFuente,
            TipografiaLectura tipografiaLectura, boolean mostrarProgreso,
            VistaBiblioteca vistaInicial) {
        this.id = Objects.requireNonNull(id, "El id es obligatorio");
        this.tema = Objects.requireNonNull(tema, "El tema es obligatorio");
        this.tamanoFuente = Objects.requireNonNull(tamanoFuente,
                "El tamano de fuente es obligatorio");
        this.tipografiaLectura = Objects.requireNonNull(tipografiaLectura,
                "La tipografia de lectura es obligatorio");
        this.vistaInicial = Objects.requireNonNull(vistaInicial,
                "La vista inicial es obligatoria");
        this.mostrarProgreso = mostrarProgreso;
    }

    /** @return the preferences used the first time the application runs */
    public static Preferencias porDefecto() {
        return new Preferencias(TemaVisual.porDefecto(), TamanoFuente.porDefecto(),
                TipografiaLectura.porDefecto(), true, VistaBiblioteca.TODOS);
    }

    /**
     * Rebuilds the record for the conversor, tolerating unknown or missing
     * enum values by falling back to the defaults field by field.
     *
     * @param id                 stored record id (defaults to {@link #ID_UNICA})
     * @param tema               raw theme name, may be unknown
     * @param tamanoFuente       raw font-size name, may be unknown
     * @param tipografiaLectura  raw typography name, may be unknown
     * @param mostrarProgreso    raw flag value
     * @param vistaInicial       raw view name, may be unknown
     * @return a valid preferences record
     */
    public static Preferencias desdeValores(String id, String tema,
            String tamanoFuente, String tipografiaLectura, boolean mostrarProgreso,
            String vistaInicial) {
        return new Preferencias(
                id == null || id.isBlank() ? ID_UNICA : id,
                enumO(TemaVisual.class, tema, TemaVisual.porDefecto()),
                enumO(TamanoFuente.class, tamanoFuente, TamanoFuente.porDefecto()),
                enumO(TipografiaLectura.class, tipografiaLectura,
                        TipografiaLectura.porDefecto()),
                mostrarProgreso,
                enumO(VistaBiblioteca.class, vistaInicial, VistaBiblioteca.TODOS));
    }

    private static <E extends Enum<E>> E enumO(Class<E> tipo, String valor,
            E porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return Enum.valueOf(tipo, valor.trim());
        } catch (IllegalArgumentException desconocido) {
            return porDefecto;
        }
    }

    @Override
    public String getId() {
        return id;
    }

    public TemaVisual getTema() {
        return tema;
    }

    public TamanoFuente getTamanoFuente() {
        return tamanoFuente;
    }

    public TipografiaLectura getTipografiaLectura() {
        return tipografiaLectura;
    }

    public boolean isMostrarProgreso() {
        return mostrarProgreso;
    }

    public VistaBiblioteca getVistaInicial() {
        return vistaInicial;
    }

    /** @return a copy with the given theme, keeping the fixed id */
    public Preferencias conTema(TemaVisual nuevo) {
        return new Preferencias(id, nuevo, tamanoFuente, tipografiaLectura,
                mostrarProgreso, vistaInicial);
    }

    /** @return a copy with the given font size, keeping the fixed id */
    public Preferencias conTamanoFuente(TamanoFuente nuevo) {
        return new Preferencias(id, tema, nuevo, tipografiaLectura,
                mostrarProgreso, vistaInicial);
    }

    /** @return a copy with the given reading typography, keeping the fixed id */
    public Preferencias conTipografiaLectura(TipografiaLectura nueva) {
        return new Preferencias(id, tema, tamanoFuente, nueva,
                mostrarProgreso, vistaInicial);
    }

    /** @return a copy with the given display flag, keeping the fixed id */
    public Preferencias conMostrarProgreso(boolean nuevo) {
        return new Preferencias(id, tema, tamanoFuente, tipografiaLectura,
                nuevo, vistaInicial);
    }

    /** @return a copy with the given startup view, keeping the fixed id */
    public Preferencias conVistaInicial(VistaBiblioteca nueva) {
        return new Preferencias(id, tema, tamanoFuente, tipografiaLectura,
                mostrarProgreso, nueva);
    }
}
