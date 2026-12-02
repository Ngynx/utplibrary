package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.PosicionLectura;
import pe.edu.utp.libreriadigital.persistence.PosicionLecturaConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

/**
 * Phase 10 (fase-10 S4/S8): reading positions per book, persisted in the
 * additive {@code posiciones.xml} file. Legacy data directories simply have
 * no file and therefore no saved position.
 */
class ServicioPosicionesTest {

    @TempDir
    Path directorio;

    private ServicioPosiciones servicio() throws Exception {
        return new ServicioPosiciones(new RepositorioXml<>(
                directorio.resolve("posiciones.xml"), new PosicionLecturaConversor()));
    }

    @Test
    @DisplayName("Sin posiciones.xml no hay posición guardada")
    void sinArchivoNoHayPosicion() throws Exception {
        Optional<PosicionLectura> posicion = servicio().obtener("libro-001");

        assertFalse(posicion.isPresent(),
                "un directorio legado sin posiciones.xml no tiene posición");
    }

    @Test
    @DisplayName("Lo guardado vuelve a leerse desde un repositorio nuevo")
    void loGuardadoVuelveALeerse() throws Exception {
        servicio().guardar("libro-001", 2, 0.42);

        // A brand-new repository over the same file proves the XML round trip.
        PosicionLectura releida = servicio().obtener("libro-001").orElseThrow();

        assertEquals(2, releida.getIndice(), "el índice debe volver a leerse");
        assertEquals(0.42, releida.getDesplazamiento(), 1e-9,
                "el desplazamiento debe volver a leerse");
        assertEquals(LocalDate.now(), releida.getFechaActualizacion(),
                "la fecha de guardado es la de hoy");
    }

    @Test
    @DisplayName("Guardar otra vez actualiza la posición del mismo libro")
    void guardarActualizaLaPosicionExistente() throws Exception {
        servicio().guardar("libro-001", 1, 0.10);

        servicio().guardar("libro-001", 3, 0.90);

        PosicionLectura posicion = servicio().obtener("libro-001").orElseThrow();
        assertEquals(3, posicion.getIndice(), "debe quedar la última posición");
        assertEquals(0.90, posicion.getDesplazamiento(), 1e-9,
                "debe quedar el último desplazamiento");
        assertEquals(1, servicio().contar(),
                "un libro no puede acumular posiciones duplicadas");
    }

    @Test
    @DisplayName("Un libro en blanco no se guarda ni se consulta")
    void rechazaLibroEnBlanco() throws Exception {
        assertThrows(DatoInvalidoException.class,
                () -> servicio().guardar("  ", 0, 0.0),
                "sin libro no hay posición que guardar");
        assertThrows(DatoInvalidoException.class,
                () -> servicio().obtener(""),
                "consultar sin libro es un error de programación");
    }

    @Test
    @DisplayName("Un desplazamiento fuera de rango no se persiste")
    void rechazaDesplazamientoInvalido() throws Exception {
        assertThrows(DatoInvalidoException.class,
                () -> servicio().guardar("libro-001", 0, 1.5),
                "la validación ocurre antes de tocar el archivo");
        assertFalse(java.nio.file.Files.exists(directorio.resolve("posiciones.xml")),
                "una validación fallida no debe crear el archivo");
    }
}
