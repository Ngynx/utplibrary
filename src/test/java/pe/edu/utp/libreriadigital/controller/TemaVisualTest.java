package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Phase 6 theme rules: a stylesheet class per mode and a working toggle.
 */
class TemaVisualTest {

    @Test
    @DisplayName("Each theme exposes its own stylesheet class")
    void claseDeEstiloPorTema() {
        assertEquals("tema-claro", TemaVisual.CLARO.getClaseEstilo());
        assertEquals("tema-oscuro", TemaVisual.OSCURO.getClaseEstilo());
    }

    @Test
    @DisplayName("The toggle alternates between light and dark")
    void siguienteConmuta() {
        assertEquals(TemaVisual.OSCURO, TemaVisual.siguiente(TemaVisual.CLARO));
        assertEquals(TemaVisual.CLARO, TemaVisual.siguiente(TemaVisual.OSCURO));
        assertNotEquals(TemaVisual.CLARO.getClaseEstilo(), TemaVisual.OSCURO.getClaseEstilo());
    }

    @Test
    @DisplayName("The application starts in light mode")
    void temaInicialClaro() {
        assertEquals(TemaVisual.CLARO, TemaVisual.porDefecto());
    }
}
