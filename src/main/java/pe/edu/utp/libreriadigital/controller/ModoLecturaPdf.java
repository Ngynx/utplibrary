package pe.edu.utp.libreriadigital.controller;

import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.text.TextFlow;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.service.ServicioPdf;

/**
 * PDF reading mode (fase-10 S1/S2): renders one page per index through
 * {@link ServicioPdf} (Apache PDFBox) into an image surface, at the
 * current zoom scale. Real pagination, no hand-rolled engine.
 *
 * <p>Rendering runs on a background daemon thread, never on the JavaFX
 * Application Thread: initialising the AWT toolkit on that thread on macOS
 * clashes with Glass, kills the FX thread and breaks every later FXML load
 * (tasks fall back to the AppKit thread with a null context classloader).
 * The heavy raster happens off-thread; only the final pixel copy and the
 * swap run on the FX thread, guarded by a generation counter so a stale
 * page never overwrites a newer one.</p>
 */
public final class ModoLecturaPdf implements ModoLectura {

    /**
     * Serialises page renders: PDFBox documents are not shared across
     * threads, and one reader is on screen at a time. Daemon threads keep
     * the JVM exit unblocked.
     */
    private static final ExecutorService HILO_PINTADO =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread hilo = new Thread(runnable, "pintado-pdf");
                hilo.setDaemon(true);
                return hilo;
            });

    private final ServicioPdf servicioPdf;
    private final Libro libro;
    private final ScrollPane panel;
    private final ImageView imagen;
    private final Consumer<Throwable> alFallar;
    private double escala = 1.0;
    /** Bumped on the FX thread on every request; stale jobs see a mismatch. */
    private long generacion;

    /**
     * @param servicioPdf page engine
     * @param libro       book whose file is rendered
     * @param panel       reading scroll pane (switches to horizontal panning)
     * @param flujo       text flow hidden in this mode
     * @param imagen      image surface shown in this mode
     * @param alFallar    called on the FX thread when a render fails
     */
    public ModoLecturaPdf(ServicioPdf servicioPdf, Libro libro, ScrollPane panel,
            TextFlow flujo, ImageView imagen, Consumer<Throwable> alFallar) {
        this.servicioPdf = Objects.requireNonNull(servicioPdf,
                "El servicio PDF es obligatorio");
        this.libro = Objects.requireNonNull(libro, "El libro es obligatorio");
        this.panel = Objects.requireNonNull(panel, "El panel es obligatorio");
        Objects.requireNonNull(flujo, "El flujo de texto es obligatorio");
        this.imagen = Objects.requireNonNull(imagen, "La imagen es obligatoria");
        this.alFallar = Objects.requireNonNull(alFallar,
                "El manejador de fallos es obligatorio");

        // Pages have a fixed size: fit-to-width would squash them, and wide
        // zoomed pages need horizontal panning (the EPUB surface uses
        // vertical-only scrolling with a capped column).
        panel.setFitToWidth(false);
        panel.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        flujo.setVisible(false);
        flujo.setManaged(false);
        imagen.setVisible(true);
        imagen.setManaged(true);
    }

    @Override
    public void pintar(int indice) {
        final long peticion = ++generacion;
        final double escalaPintado = escala;
        HILO_PINTADO.execute(() -> {
            try {
                BufferedImage raster = servicioPdf.renderizar(libro, indice,
                        escalaPintado);
                int ancho = raster.getWidth();
                int alto = raster.getHeight();
                int[] pixeles = raster.getRGB(0, 0, ancho, alto, null, 0, ancho);
                Platform.runLater(() -> {
                    if (peticion != generacion) {
                        return;
                    }
                    WritableImage destino = new WritableImage(ancho, alto);
                    destino.getPixelWriter().setPixels(0, 0, ancho, alto,
                            PixelFormat.getIntArgbInstance(), pixeles, 0, ancho);
                    imagen.setImage(destino);
                });
            } catch (RuntimeException | Error fallo) {
                Platform.runLater(() -> {
                    if (peticion == generacion) {
                        alFallar.accept(fallo);
                    }
                });
            }
        });
    }

    @Override
    public String etiqueta(int indice, int total) {
        return "Página " + (indice + 1) + " de " + total;
    }

    @Override
    public boolean admiteTipografia() {
        return false;
    }

    @Override
    public boolean admiteZoom() {
        return true;
    }

    @Override
    public void aplicarZoom(double escala) {
        if (Double.isNaN(escala) || escala <= 0 || escala > 4.0) {
            throw new DatoInvalidoException(
                    "La escala de zoom debe ser mayor que 0 y como máximo 4.");
        }
        this.escala = escala;
    }
}
