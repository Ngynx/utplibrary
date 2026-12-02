package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

/**
 * Phase 10 (fase-10 S6): linear navigation is the pure, JavaFX-free
 * abstraction behind both reading modes (EPUB sections, PDF pages) and the
 * seam where a future paginated EPUB engine plugs in.
 */
class NavegacionLinealTest {

    @Test
    @DisplayName("Arranca en la primera página con el progreso inicial")
    void arrancaEnLaPrimeraPagina() {
        NavegacionLectura navegacion = new NavegacionLineal(3);

        assertEquals(3, navegacion.total(), "el total se conserva");
        assertEquals(0, navegacion.indiceActual(), "empieza en la primera");
        assertEquals(1.0 / 3.0, navegacion.progreso(), 1e-9,
                "el progreso refleja la primera de tres");
        assertFalse(navegacion.puedeRetroceder(), "no hay anterior al inicio");
        assertTrue(navegacion.puedeAvanzar(), "siempre hay siguiente al inicio");
    }

    @Test
    @DisplayName("Siguiente y anterior se mueven dentro del rango sin desbordar")
    void siguienteYAnteriorMuevenDentroDelRango() {
        NavegacionLectura navegacion = new NavegacionLineal(2);

        navegacion.siguiente();
        assertEquals(1, navegacion.indiceActual(), "siguiente avanza");
        assertFalse(navegacion.puedeAvanzar(), "en la ultima no hay siguiente");
        navegacion.siguiente();
        assertEquals(1, navegacion.indiceActual(),
                "siguiente en la ultima pagina no desborda");

        navegacion.anterior();
        assertEquals(0, navegacion.indiceActual(), "anterior retrocede");
        assertFalse(navegacion.puedeRetroceder(), "en la primera no hay anterior");
        navegacion.anterior();
        assertEquals(0, navegacion.indiceActual(),
                "anterior en la primera pagina no desborda");
        assertEquals(0.5, navegacion.progreso(), 1e-9,
                "volver a la primera recalcula el progreso");
    }

    @Test
    @DisplayName("IrA acepta índices válidos y rechaza los inválidos")
    void irAValidaEInvalida() {
        NavegacionLectura navegacion = new NavegacionLineal(3);

        navegacion.irA(2);
        assertEquals(2, navegacion.indiceActual(), "irA mueve al índice pedido");

        assertThrows(DatoInvalidoException.class, () -> navegacion.irA(3),
                "el índice total queda fuera del rango");
        assertThrows(DatoInvalidoException.class, () -> navegacion.irA(-1),
                "un índice negativo no existe");
    }

    @Test
    @DisplayName("Un total sin páginas ni secciones se rechaza")
    void totalInvalidoSeRechaza() {
        assertThrows(DatoInvalidoException.class, () -> new NavegacionLineal(0),
                "sin páginas no hay navegación posible");
        assertThrows(DatoInvalidoException.class, () -> new NavegacionLineal(-1),
                "un total negativo es un error de programación");
    }
}
