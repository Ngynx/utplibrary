package pe.edu.utp.libreriadigital.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class ColeccionTest {

    @Test
    @DisplayName("Crea una colección vacía con id propio")
    void creaColeccionVacia() {
        Coleccion coleccion = new Coleccion("Favoritos de ingeniería", "cliente-1");

        assertTrue(coleccion.getIdsLibros().isEmpty());
        assertEquals("cliente-1", coleccion.getIdPropietario());
        assertTrue(coleccion.getId().length() > 0);
    }

    @Test
    @DisplayName("Rechaza nombre en blanco y propietario en blanco")
    void rechazaDatosInvalidos() {
        assertThrows(DatoInvalidoException.class,
                () -> new Coleccion("   ", "cliente-1"));
        assertThrows(DatoInvalidoException.class,
                () -> new Coleccion("Ciencia ficción", " "));
    }

    @Test
    @DisplayName("Agrega libros sin duplicar identificadores")
    void agregaSinDuplicar() {
        Coleccion coleccion = new Coleccion("Lecturas", "cliente-1");

        assertTrue(coleccion.agregarLibro("libro-1"));
        assertFalse(coleccion.agregarLibro("libro-1"));
        assertEquals(List.of("libro-1"), coleccion.getIdsLibros());
    }

    @Test
    @DisplayName("Quita libros que existen y falla con los que no")
    void quitaLibros() {
        Coleccion coleccion = new Coleccion("Lecturas", "cliente-1");
        coleccion.agregarLibro("libro-1");

        assertTrue(coleccion.quitarLibro("libro-1"));
        assertFalse(coleccion.quitarLibro("libro-1"));
        assertTrue(coleccion.getIdsLibros().isEmpty());
    }

    @Test
    @DisplayName("La lista de identificadores es inmutable hacia el exterior")
    void listaInmutable() {
        Coleccion coleccion = new Coleccion("Lecturas", "cliente-1");

        assertThrows(UnsupportedOperationException.class,
                () -> coleccion.getIdsLibros().add("libro-9"));
    }
}
