package pe.edu.utp.libreriadigital.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.TamanoFuente;
import pe.edu.utp.libreriadigital.model.TemaVisual;
import pe.edu.utp.libreriadigital.model.TipografiaLectura;
import pe.edu.utp.libreriadigital.model.VistaBiblioteca;
import pe.edu.utp.libreriadigital.persistence.PreferenciasConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

/**
 * Phase 7 (DESIGN §11): preferences are a singleton record persisted in
 * {@code preferencias.xml}, with defaults when absent and tolerant reads.
 */
class PreferenciasTest {

    @TempDir
    Path directorio;

    private ServicioPreferencias servicio() throws Exception {
        return new ServicioPreferencias(new RepositorioXml<>(
                directorio.resolve("preferencias.xml"), new PreferenciasConversor()));
    }

    @Test
    @DisplayName("Without a file the stored preferences are the defaults")
    void sinArchivoDevuelveLosDefaults() throws Exception {
        Preferencias preferencias = servicio().obtener();

        assertEquals(TemaVisual.porDefecto(), preferencias.getTema(),
                "el tema por defecto es el claro");
        assertEquals(TamanoFuente.NORMAL, preferencias.getTamanoFuente(),
                "el tamano de fuente por defecto es normal");
        assertEquals(TipografiaLectura.SERIF, preferencias.getTipografiaLectura(),
                "la tipografia de lectura por defecto es serif");
        assertTrue(preferencias.isMostrarProgreso(),
                "la barra de progreso se muestra por defecto");
        assertEquals(VistaBiblioteca.TODOS, preferencias.getVistaInicial(),
                "la vista inicial por defecto es Todos");
    }

    @Test
    @DisplayName("What is saved comes back from a fresh read of preferencias.xml")
    void loGuardadoVuelveALeerse() throws Exception {
        servicio().guardar(Preferencias.porDefecto()
                .conTema(TemaVisual.OSCURO)
                .conTamanoFuente(TamanoFuente.GRANDE)
                .conTipografiaLectura(TipografiaLectura.MONO)
                .conMostrarProgreso(false)
                .conVistaInicial(VistaBiblioteca.FAVORITOS));

        // A brand-new repository over the same file proves the XML round trip.
        Preferencias releido = servicio().obtener();

        assertEquals(TemaVisual.OSCURO, releido.getTema(), "el tema debe volver a leerse");
        assertEquals(TamanoFuente.GRANDE, releido.getTamanoFuente(),
                "el tamano de fuente debe volver a leerse");
        assertEquals(TipografiaLectura.MONO, releido.getTipografiaLectura(),
                "la tipografia de lectura debe volver a leerse");
        assertFalse(releido.isMostrarProgreso(),
                "la preferencia de visualizacion debe volver a leerse");
        assertEquals(VistaBiblioteca.FAVORITOS, releido.getVistaInicial(),
                "la vista inicial debe volver a leerse");
    }

    @Test
    @DisplayName("Unknown enum values in the XML fall back to the defaults")
    void valoresDesconocidosCaenEnLosDefaults() throws Exception {
        Files.writeString(directorio.resolve("preferencias.xml"),
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                        + "<preferencias id=\"preferencias\">\n"
                        + "  <tema>NEON</tema>\n"
                        + "  <tamanoFuente>HUGE</tamanoFuente>\n"
                        + "</preferencias>\n");

        Preferencias preferencias = servicio().obtener();

        assertEquals(TemaVisual.porDefecto(), preferencias.getTema(),
                "un tema desconocido debe caer en el default");
        assertEquals(TamanoFuente.NORMAL, preferencias.getTamanoFuente(),
                "un tamano desconocido debe caer en el default");
        assertEquals(VistaBiblioteca.TODOS, preferencias.getVistaInicial(),
                "una vista faltante debe caer en el default");
    }
}
