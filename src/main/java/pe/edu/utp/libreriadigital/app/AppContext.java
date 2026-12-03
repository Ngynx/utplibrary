package pe.edu.utp.libreriadigital.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Coleccion;
import pe.edu.utp.libreriadigital.model.Compra;
import pe.edu.utp.libreriadigital.model.Libro;
import pe.edu.utp.libreriadigital.model.PosicionLectura;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.model.Usuario;
import pe.edu.utp.libreriadigital.persistence.ColeccionConversor;
import pe.edu.utp.libreriadigital.persistence.CompraConversor;
import pe.edu.utp.libreriadigital.persistence.LibroConversor;
import pe.edu.utp.libreriadigital.persistence.PosicionLecturaConversor;
import pe.edu.utp.libreriadigital.persistence.PreferenciasConversor;
import pe.edu.utp.libreriadigital.persistence.UsuarioConversor;
import pe.edu.utp.libreriadigital.repository.Repositorio;
import pe.edu.utp.libreriadigital.repository.RepositorioXml;
import pe.edu.utp.libreriadigital.service.BookImportService;
import pe.edu.utp.libreriadigital.service.EuropeanaApiClient;
import pe.edu.utp.libreriadigital.service.EuropeanaService;
import pe.edu.utp.libreriadigital.service.ServicioAutenticacion;
import pe.edu.utp.libreriadigital.service.ServicioColecciones;
import pe.edu.utp.libreriadigital.service.ServicioCompras;
import pe.edu.utp.libreriadigital.service.ServicioLectura;
import pe.edu.utp.libreriadigital.service.ServicioLibros;
import pe.edu.utp.libreriadigital.service.ServicioPdf;
import pe.edu.utp.libreriadigital.service.ServicioPosiciones;
import pe.edu.utp.libreriadigital.service.ServicioPreferencias;

/**
 * Composition root of the application: builds every XML repository and
 * service over a single data directory. Contains no JavaFX types, so it can
 * be constructed and tested on a temporary directory.
 */
public class AppContext {

    private final Path directorioDatos;
    private final Repositorio<Usuario> usuarios;
    private final Repositorio<Libro> libros;
    private final Repositorio<Compra> compras;
    private final Repositorio<Coleccion> colecciones;
    private final Repositorio<Preferencias> preferencias;
    private final Repositorio<PosicionLectura> posiciones;

    private final ServicioAutenticacion servicioAutenticacion;
    private final ServicioLibros servicioLibros;
    private final ServicioColecciones servicioColecciones;
    private final ServicioCompras servicioCompras;
    private final ServicioPreferencias servicioPreferencias;
    private final ServicioLectura servicioLectura;
    private final ServicioPdf servicioPdf;
    private final ServicioPosiciones servicioPosiciones;
    private final EuropeanaService europeanaService;
    private final BookImportService bookImportService;

    public AppContext(Path directorioDatos) throws PersistenciaException {
        this.directorioDatos = Objects.requireNonNull(directorioDatos,
                "El directorio de datos es obligatorio");
        try {
            Files.createDirectories(directorioDatos);
        } catch (IOException fallo) {
            throw new PersistenciaException(
                    "No se pudo crear el directorio de datos: " + directorioDatos, fallo);
        }

        this.usuarios = new RepositorioXml<>(directorioDatos.resolve("usuarios.xml"),
                new UsuarioConversor());
        this.libros = new RepositorioXml<>(directorioDatos.resolve("libros.xml"),
                new LibroConversor());
        this.compras = new RepositorioXml<>(directorioDatos.resolve("compras.xml"),
                new CompraConversor());
        this.colecciones = new RepositorioXml<>(directorioDatos.resolve("colecciones.xml"),
                new ColeccionConversor());
        this.preferencias = new RepositorioXml<>(directorioDatos.resolve("preferencias.xml"),
                new PreferenciasConversor());
        this.posiciones = new RepositorioXml<>(directorioDatos.resolve("posiciones.xml"),
                new PosicionLecturaConversor());

        this.servicioAutenticacion = new ServicioAutenticacion(usuarios);
        this.servicioLibros = new ServicioLibros(libros, directorioDatos);
        this.servicioColecciones = new ServicioColecciones(colecciones, libros);
        this.servicioCompras = new ServicioCompras(compras, libros);
        this.servicioPreferencias = new ServicioPreferencias(preferencias);
        this.servicioLectura = new ServicioLectura(directorioDatos);
        this.servicioPdf = new ServicioPdf(directorioDatos);
        this.servicioPosiciones = new ServicioPosiciones(posiciones);
        this.europeanaService = new EuropeanaService(EuropeanaApiClient.desdeEntorno());
        this.bookImportService = new BookImportService(libros);
    }

    /** Builds a context over the per-user default data directory. */
    public static AppContext enDirectorioPorDefecto() throws PersistenciaException {
        return new AppContext(Path.of(System.getProperty("user.home"),
                ".libreria-digital-utp"));
    }

    public Path getDirectorioDatos() {
        return directorioDatos;
    }

    public Repositorio<Usuario> getRepositorioUsuarios() {
        return usuarios;
    }

    public Repositorio<Libro> getRepositorioLibros() {
        return libros;
    }

    public Repositorio<Compra> getRepositorioCompras() {
        return compras;
    }

    public Repositorio<Coleccion> getRepositorioColecciones() {
        return colecciones;
    }

    public Repositorio<Preferencias> getRepositorioPreferencias() {
        return preferencias;
    }

    public Repositorio<PosicionLectura> getRepositorioPosiciones() {
        return posiciones;
    }

    public ServicioAutenticacion getServicioAutenticacion() {
        return servicioAutenticacion;
    }

    public ServicioLibros getServicioLibros() {
        return servicioLibros;
    }

    public ServicioColecciones getServicioColecciones() {
        return servicioColecciones;
    }

    public ServicioCompras getServicioCompras() {
        return servicioCompras;
    }

    public ServicioPreferencias getServicioPreferencias() {
        return servicioPreferencias;
    }

    public ServicioLectura getServicioLectura() {
        return servicioLectura;
    }

    public ServicioPdf getServicioPdf() {
        return servicioPdf;
    }

    public ServicioPosiciones getServicioPosiciones() {
        return servicioPosiciones;
    }

    public EuropeanaService getEuropeanaService() {
        return europeanaService;
    }

    public BookImportService getBookImportService() {
        return bookImportService;
    }

    public long contarUsuarios() {
        return usuarios.obtenerTodos().size();
    }

    public boolean hayUsuarios() {
        return contarUsuarios() > 0;
    }
}
