package pe.edu.utp.libreriadigital.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Administrador;
import pe.edu.utp.libreriadigital.model.Cliente;
import pe.edu.utp.libreriadigital.model.ExternalBook;
import pe.edu.utp.libreriadigital.model.FormatoLibro;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3 (fase 11, S4/S7): catalogue import of a Europeana record — provenance,
 * duplicate prevention, authorization, validation and XML persistence.
 */
class BookImportServiceTest {

    @TempDir
    Path directorio;

    private RepositorioXml<Libro> libros;
    private BookImportService servicio;
    private Usuario carlos;
    private Usuario ana;
    private ExternalBook registro;

    @BeforeEach
    void configurar() throws Exception {
        libros = new RepositorioXml<>(directorio.resolve("libros.xml"), new LibroConversor());
        servicio = new BookImportService(libros);
        carlos = new Administrador("87654321", "Carlos Ruiz", "912345678");
        ana = new Cliente("12345678", "Ana Torres", "987654321");
        registro = new ExternalBook("/90462/text/1", "Don Quijote",
                List.of("Miguel de Cervantes"), "Primera edición", "1605", "es",
                "https://api.europeana.eu/t.jpg", "https://biblioteca.example/q",
                "http://creativecommons.org/publicdomain/zero/1.0/", "Biblioteca Nacional");
    }

    private Libro importar(Usuario solicitante, ExternalBook externo) throws Exception {
        return servicio.importarDesdeEuropeana(solicitante, externo,
                "Don Quijote de la Mancha", "Miguel de Cervantes", "Editorial UTP",
                LocalDate.of(2020, 1, 1), new BigDecimal("45.50"),
                "Edición comentada.", FormatoLibro.EPUB);
    }

    @Test
    void importaUnRegistroSinArchivoYConProcedencia() throws Exception {
        Libro libro = importar(carlos, registro);

        assertEquals("europeana:/90462/text/1", libro.getOrigenExterno());
        assertNull(libro.getRutaArchivo(), "registro de solo metadatos: sin archivo");
        assertEquals("Don Quijote de la Mancha", libro.getTitulo());
        assertEquals("Editorial UTP", libro.getEditorial());
        assertEquals(new BigDecimal("45.50"), libro.getPrecio());
        assertEquals(FormatoLibro.EPUB, libro.getFormato());
        assertEquals(1, libros.obtenerTodos().size());
    }

    @Test
    void laProcedenciaSobreviveALaRelecturaDelXml() throws Exception {
        importar(carlos, registro);

        RepositorioXml<Libro> reabierto = new RepositorioXml<>(
                directorio.resolve("libros.xml"), new LibroConversor());

        assertEquals(1, reabierto.obtenerTodos().size());
        assertEquals("europeana:/90462/text/1",
                reabierto.obtenerTodos().get(0).getOrigenExterno());
    }

    @Test
    void rechazaElDuplicadoPorMismaProcedencia() throws Exception {
        importar(carlos, registro);

        DatoInvalidoException fallo = assertThrows(DatoInvalidoException.class,
                () -> importar(carlos, registro));

        assertTrue(fallo.getMessage().contains("ya está"),
                "mensaje claro de duplicado: " + fallo.getMessage());
        assertEquals(1, libros.obtenerTodos().size(), "el duplicado no debe persistirse");
    }

    @Test
    void unRegistroConOtroIdentificadorNoEsDuplicado() throws Exception {
        importar(carlos, registro);
        ExternalBook otro = new ExternalBook("/otro/id", "Otro libro", List.of("Autor"),
                null, null, null, null, null, null, null);

        servicio.importarDesdeEuropeana(carlos, otro, "Otro libro", "Autor",
                "Editorial", LocalDate.of(2021, 2, 2), new BigDecimal("10.00"),
                "", FormatoLibro.PDF);

        assertEquals(2, libros.obtenerTodos().size());
    }

    @Test
    void exigeRolAdministrador() {
        assertThrows(AutorizacionException.class, () -> importar(ana, registro));
        assertTrue(libros.obtenerTodos().isEmpty());
    }

    @Test
    void validaLosCamposDelFormulario() {
        assertThrows(DatoInvalidoException.class, () -> servicio.importarDesdeEuropeana(
                carlos, registro, "T", "A", "  ", LocalDate.of(2020, 1, 1),
                new BigDecimal("1.00"), "", FormatoLibro.EPUB),
                "editorial en blanco");

        assertThrows(DatoInvalidoException.class, () -> servicio.importarDesdeEuropeana(
                carlos, registro, "T", "A", "E", LocalDate.of(2020, 1, 1),
                new BigDecimal("1.00"), "", null),
                "formato nulo");

        assertThrows(DatoInvalidoException.class, () -> servicio.importarDesdeEuropeana(
                carlos, registro, "T", "A", "E", LocalDate.of(2020, 1, 1),
                new BigDecimal("-1.00"), "", FormatoLibro.EPUB),
                "precio negativo");

        assertTrue(libros.obtenerTodos().isEmpty(), "nada debe persistirse si la validación falla");
    }

    @Test
    void unFalloDePersistenciaSePropagaSinDejarLibrosAmedias() throws Exception {
        Path soloLectura = directorio.resolve("solo-lectura");
        Files.createDirectory(soloLectura);
        Files.setPosixFilePermissions(soloLectura,
                PosixFilePermissions.fromString("r-xr-xr-x"));
        RepositorioXml<Libro> repo = new RepositorioXml<>(
                soloLectura.resolve("libros.xml"), new LibroConversor());
        BookImportService servicioRoto = new BookImportService(repo);

        assertThrows(PersistenciaException.class,
                () -> servicioRoto.importarDesdeEuropeana(carlos, registro,
                        "T", "A", "E", LocalDate.of(2020, 1, 1),
                        new BigDecimal("1.00"), "", FormatoLibro.EPUB));

        assertTrue(repo.obtenerTodos().isEmpty(),
                "si la escritura falla no debe quedar un registro a medias");
    }
}
