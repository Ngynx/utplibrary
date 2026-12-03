package pe.edu.utp.libreriadigital.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import pe.edu.utp.libreriadigital.app.AppContext;
import pe.edu.utp.libreriadigital.controller.MainController;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.PosicionLectura;
import pe.edu.utp.libreriadigital.service.EpubsDePrueba;
import pe.edu.utp.libreriadigital.service.PdfsDePrueba;

/**
 * S4: the reader saves the reading position automatically (navigation,
 * paused scroll, going back to the library) and resumes it on the next
 * opening, for both EPUB sections and PDF pages.
 */
class LectorPosicionTest {

    @BeforeAll
    static void iniciarToolkitJavaFx() throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        try {
            Platform.startup(listo::countDown);
        } catch (IllegalStateException toolkitYaIniciado) {
            listo.countDown();
        }
        listo.await(10, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    private void enHiloFx(Runnable accion) throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        AtomicReference<Throwable> fallo = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                accion.run();
            } catch (Throwable error) {
                fallo.set(error);
            } finally {
                listo.countDown();
            }
        });
        if (!listo.await(20, TimeUnit.SECONDS)) {
            throw new AssertionError("accion FX no termino en 20 s (hilo FX bloqueado)");
        }
        if (fallo.get() != null) {
            throw new IllegalStateException(fallo.get());
        }
    }

    private URL recurso(String ruta) {
        URL url = LectorPosicionTest.class.getResource(ruta);
        assertNotNull(url, "recurso no encontrado: " + ruta);
        return url;
    }

    /** Opens the library, clicks the only card and fires "Leer ahora.". */
    private void abrirLector(Parent vista) throws Exception {
        Node tarjeta = vista.lookup(".book-card");
        assertNotNull(tarjeta, "la tarjeta del libro debe existir");
        enHiloFx(() -> tarjeta.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED,
                5, 5, 5, 5, MouseButton.PRIMARY, 1, false, false, false, false, false,
                false, false, false, false, false, new PickResult(tarjeta, 5, 5))));
        Node leer = vista.lookup("#botonLeer");
        assertNotNull(leer, "Leer ahora debe existir en los detalles");
        enHiloFx(() -> ((Button) leer).fire());
        enHiloFx(vista::applyCss);
        assertNotNull(vista.lookup(".lector-root"), "el lector debe abrirse");
    }

    private void esperarDesplazamiento(AppContext contexto, String libroId,
            double minimo) throws Exception {
        long limite = System.currentTimeMillis() + 5000;
        while (true) {
            PosicionLectura posicion = contexto.getServicioPosiciones()
                    .obtener(libroId).orElse(null);
            if (posicion != null && posicion.getDesplazamiento() >= minimo) {
                return;
            }
            if (System.currentTimeMillis() > limite) {
                fail("el desplazamiento no se guardo a tiempo: " + posicion);
            }
            Thread.sleep(50);
        }
    }

    private void esperarVvalue(ScrollPane panel, double minimo) throws Exception {
        long limite = System.currentTimeMillis() + 5000;
        while (true) {
            AtomicReference<Double> valor = new AtomicReference<>(0.0);
            enHiloFx(() -> valor.set(panel.getVvalue()));
            if (valor.get() >= minimo) {
                return;
            }
            if (System.currentTimeMillis() > limite) {
                fail("el desplazamiento no se restauro: " + valor.get());
            }
            Thread.sleep(50);
        }
    }

    @Test
    @DisplayName("S4: el lector guarda la seccion visitada y la retoma al reabrir")
    void lectorGuardaYRetomaLaSeccion(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = EpubsDePrueba.crear(directorio.resolve("origen.epub"),
                EpubsDePrueba.capitulo("Capitulo uno", "Primer texto del libro."),
                EpubsDePrueba.capitulo("Capitulo dos", "Segundo texto del libro."));
        Libro libro = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Clean Code", "Robert C. Martin", "Prentice Hall", null,
                new BigDecimal("19.90"), "Un libro de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });
        new Scene(vista, 1100, 800);
        enHiloFx(vista::applyCss);
        abrirLector(vista);

        // Solo abrir el lector no escribe posiciones (S4: al navegar/scroll/volver).
        assertFalse(contexto.getServicioPosiciones().obtener(libro.getId()).isPresent(),
                "S4: abrir el lector por si solo no guarda posicion");

        Label seccion = (Label) vista.lookup("#seccionLabel");
        assertEquals("Sección 1 de 2", seccion.getText());
        enHiloFx(() -> ((Button) vista.lookup("#botonSiguiente")).fire());
        assertEquals("Sección 2 de 2", seccion.getText(),
                "siguiente avanza a la segunda seccion");
        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        assertNotNull(vista.lookup(".book-card"), "volver regresa a la biblioteca");

        PosicionLectura guardada = contexto.getServicioPosiciones()
                .obtener(libro.getId())
                .orElseThrow(() -> new AssertionError(
                        "S4: la seccion visitada debe guardarse"));
        assertEquals(1, guardada.getIndice(),
                "S4: se guarda la ultima seccion visitada");

        // Reabrir: el lector retoma la seccion guardada.
        abrirLector(vista);
        assertEquals("Sección 2 de 2",
                ((Label) vista.lookup("#seccionLabel")).getText(),
                "S4: el lector retoma la ultima seccion");
    }

    @Test
    @DisplayName("S4: el scroll pausado se guarda y el scroll guardado se retoma")
    void lectorGuardaYRetomaElDesplazamiento(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        StringBuilder textoLargo = new StringBuilder();
        for (int linea = 0; linea < 120; linea++) {
            textoLargo.append("Linea de lectura numero ").append(linea).append(".\n");
        }
        Path origen = EpubsDePrueba.crear(directorio.resolve("origen.epub"),
                EpubsDePrueba.capitulo("Capitulo largo", textoLargo.toString()),
                EpubsDePrueba.capitulo("Capitulo dos", "Segundo texto."));
        Libro libro = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Clean Code", "Robert C. Martin", "Prentice Hall", null,
                new BigDecimal("19.90"), "Un libro de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });
        new Scene(vista, 1100, 800);
        enHiloFx(vista::applyCss);
        abrirLector(vista);

        ScrollPane panel = (ScrollPane) vista.lookup("#panelLectura");
        assertNotNull(panel, "el panel de lectura debe existir");

        // Pausa del scroll (debounce): el valor guardado aparece solo.
        enHiloFx(() -> panel.setVvalue(0.9));
        esperarDesplazamiento(contexto, libro.getId(), 0.5);

        // Volver guarda al instante, sin esperar el aplazamiento.
        enHiloFx(() -> panel.setVvalue(0.2));
        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        PosicionLectura guardada = contexto.getServicioPosiciones()
                .obtener(libro.getId())
                .orElseThrow(() -> new AssertionError(
                        "S4: volver debe guardar la posicion"));
        assertEquals(0.2, guardada.getDesplazamiento(), 0.01,
                "S4: volver guarda el desplazamiento al instante");

        // Reabrir: el lector retoma el scroll guardado.
        abrirLector(vista);
        ScrollPane panelReabierto = (ScrollPane) vista.lookup("#panelLectura");
        esperarVvalue(panelReabierto, 0.15);
        assertEquals("Sección 1 de 2",
                ((Label) vista.lookup("#seccionLabel")).getText(),
                "S4: la seccion con scroll guardado se retoma igual");
    }

    @Test
    @DisplayName("S4: el lector PDF guarda la pagina visitada y la retoma")
    void lectorPdfGuardaYRetomaLaPagina(@TempDir Path directorio) throws Exception {
        AppContext contexto = new AppContext(directorio);
        Administrador admin = new Administrador("87654321", "Carlos Ruiz", "912345678");
        Path origen = PdfsDePrueba.escribir(directorio.resolve("origen.pdf"), 3);
        Libro pdf = contexto.getServicioLibros().registrarImportado(admin, origen,
                "Attention is all you need", "Autor", "Editorial", null,
                new BigDecimal("10.00"), "Un PDF de ejemplo.");
        Cliente cliente = new Cliente("12345678", "Ana Torres", "987654321");

        FXMLLoader loader = new FXMLLoader(
                recurso("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        Parent vista = loader.load();
        loader.<MainController>getController().preparar(contexto, cliente, () -> { });
        new Scene(vista, 1100, 800);
        enHiloFx(vista::applyCss);
        abrirLector(vista);

        Label seccion = (Label) vista.lookup("#seccionLabel");
        assertEquals("Página 1 de 3", seccion.getText());
        enHiloFx(() -> ((Button) vista.lookup("#botonSiguiente")).fire());
        assertEquals("Página 2 de 3", seccion.getText());
        enHiloFx(() -> ((Button) vista.lookup("#botonSiguiente")).fire());
        assertEquals("Página 3 de 3", seccion.getText());
        enHiloFx(() -> ((Button) vista.lookup("#botonVolver")).fire());
        assertNotNull(vista.lookup(".book-card"), "volver regresa a la biblioteca");

        PosicionLectura guardada = contexto.getServicioPosiciones()
                .obtener(pdf.getId())
                .orElseThrow(() -> new AssertionError(
                        "S4: la pagina visitada debe guardarse"));
        assertEquals(2, guardada.getIndice(),
                "S4: se guarda la ultima pagina visitada");

        // Reabrir: el lector retoma la pagina guardada.
        abrirLector(vista);
        assertEquals("Página 3 de 3",
                ((Label) vista.lookup("#seccionLabel")).getText(),
                "S4: el lector PDF retoma la ultima pagina");
    }
}
