package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

/**
 * Phase 10 (fase-10 S4/S8): one reading position per book: section/page
 * index plus scroll offset, validated before persistence.
 */
class PosicionLecturaTest {

    @Test
    @DisplayName("Conserva libro, índice, desplazamiento y fecha de hoy")
    void guardaLosValores() {
        PosicionLectura posicion = PosicionLectura.para("libro-001", 2, 0.42);

        assertEquals("libro-001", posicion.getId(), "el id es el del libro");
        assertEquals(2, posicion.getIndice(), "el índice debe conservarse");
        assertEquals(0.42, posicion.getDesplazamiento(), 1e-9,
                "el desplazamiento debe conservarse");
        assertEquals(LocalDate.now(), posicion.getFechaActualizacion(),
                "la fecha por defecto es la de hoy");
    }

    @Test
    @DisplayName("Un índice negativo se rechaza")
    void rechazaIndiceNegativo() {
        assertThrows(DatoInvalidoException.class,
                () -> PosicionLectura.para("libro-001", -1, 0.0),
                "un índice negativo no representa una sección válida");
    }

    @Test
    @DisplayName("Un desplazamiento fuera de 0..1 se rechaza")
    void rechazaDesplazamientoFueraDeRango() {
        assertThrows(DatoInvalidoException.class,
                () -> PosicionLectura.para("libro-001", 0, 1.5),
                "el desplazamiento mayor que 1 no es un porcentaje");
        assertThrows(DatoInvalidoException.class,
                () -> PosicionLectura.para("libro-001", 0, -0.1),
                "el desplazamiento negativo no existe");
    }

    @Test
    @DisplayName("Un id de libro en blanco se rechaza")
    void rechazaIdEnBlanco() {
        assertThrows(DatoInvalidoException.class,
                () -> PosicionLectura.para("  ", 0, 0.0),
                "sin libro no hay posición que guardar");
        assertThrows(DatoInvalidoException.class,
                () -> PosicionLectura.para(null, 0, 0.0),
                "el libro es obligatorio");
    }

    @Test
    @DisplayName("La reconstrucción tolerante normaliza campos inválidos")
    void desdeValoresNormalizaValoresInvalidos() {
        PosicionLectura posicion = PosicionLectura.desdeValores(
                "libro-001", "-3", "9.5", "no-es-fecha");

        assertEquals(0, posicion.getIndice(),
                "un índice inválido cae en la sección inicial");
        assertEquals(0.0, posicion.getDesplazamiento(), 1e-9,
                "un desplazamiento inválido cae en el inicio");
        assertEquals(LocalDate.now(), posicion.getFechaActualizacion(),
                "una fecha inválida cae en la de hoy");
    }
}
