package pe.edu.utp.libreriadigital.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * A book in the catalogue. Prices use {@link BigDecimal} with exactly two
 * decimal places (HALF_UP rounding).
 */
public class Libro implements Identificable {

    private final String id;
    private String titulo;
    private String autor;
    private String editorial;
    private LocalDate fechaPublicacion;
    private FormatoLibro formato;
    private BigDecimal precio;
    private boolean favorito;
    private boolean descargado;
    private EstadoLectura estadoLectura = EstadoLectura.SIN_LEER;
    private String rutaPortada;
    private String descripcion = "";
    private String rutaArchivo;
    /** External provenance marker (e.g. {@code europeana:<id>}); {@code null} for local imports. */
    private String origenExterno;
    private LocalDate fechaIncorporacion = LocalDate.now();
    private LocalDate fechaUltimaLectura;

    public Libro(String titulo, String autor, String editorial, LocalDate fechaPublicacion,
                 FormatoLibro formato, BigDecimal precio) {
        this(UUID.randomUUID().toString(), titulo, autor, editorial, fechaPublicacion, formato, precio);
    }

    public Libro(String id, String titulo, String autor, String editorial, LocalDate fechaPublicacion,
                 FormatoLibro formato, BigDecimal precio) {
        Validaciones.exigirTextoNoVacio(id, "Id");
        this.id = id;
        setTitulo(titulo);
        setAutor(autor);
        setEditorial(editorial);
        setFechaPublicacion(fechaPublicacion);
        setFormato(formato);
        setPrecio(precio);
    }

    @Override
    public String getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        Validaciones.exigirTextoNoVacio(titulo, "Título");
        this.titulo = titulo;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        Validaciones.exigirTextoNoVacio(autor, "Autor");
        this.autor = autor;
    }

    public String getEditorial() {
        return editorial;
    }

    public void setEditorial(String editorial) {
        Validaciones.exigirTextoNoVacio(editorial, "Editorial");
        this.editorial = editorial;
    }

    public LocalDate getFechaPublicacion() {
        return fechaPublicacion;
    }

    public void setFechaPublicacion(LocalDate fechaPublicacion) {
        this.fechaPublicacion = fechaPublicacion;
    }

    public FormatoLibro getFormato() {
        return formato;
    }

    public void setFormato(FormatoLibro formato) {
        if (formato == null) {
            throw new DatoInvalidoException("El formato no puede ser nulo.");
        }
        this.formato = formato;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        if (precio == null) {
            throw new DatoInvalidoException("El precio no puede ser nulo.");
        }
        if (precio.signum() < 0) {
            throw new DatoInvalidoException("El precio no puede ser negativo.");
        }
        this.precio = precio.setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isFavorito() {
        return favorito;
    }

    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }

    public boolean isDescargado() {
        return descargado;
    }

    public void setDescargado(boolean descargado) {
        this.descargado = descargado;
    }

    public EstadoLectura getEstadoLectura() {
        return estadoLectura;
    }

    public void setEstadoLectura(EstadoLectura estadoLectura) {
        if (estadoLectura == null) {
            throw new DatoInvalidoException("El estado de lectura no puede ser nulo.");
        }
        this.estadoLectura = estadoLectura;
    }

    /** Cover file path; {@code null} means the app shows a generic cover. */
    public String getRutaPortada() {
        return rutaPortada;
    }

    public void setRutaPortada(String rutaPortada) {
        this.rutaPortada = rutaPortada;
    }

    /** Short blurb shown on the details screen; empty when unknown. */
    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        if (descripcion == null) {
            throw new DatoInvalidoException("La descripción no puede ser nula.");
        }
        this.descripcion = descripcion;
    }

    /** Path of the imported file (EPUB/PDF); {@code null} for catalogue-only entries. */
    public String getRutaArchivo() {
        return rutaArchivo;
    }

    public void setRutaArchivo(String rutaArchivo) {
        this.rutaArchivo = rutaArchivo;
    }

    public String getOrigenExterno() {
        return origenExterno;
    }

    public void setOrigenExterno(String origenExterno) {
        this.origenExterno = origenExterno;
    }

    public LocalDate getFechaIncorporacion() {
        return fechaIncorporacion;
    }

    public void setFechaIncorporacion(LocalDate fechaIncorporacion) {
        if (fechaIncorporacion == null) {
            throw new DatoInvalidoException("La fecha de incorporación no puede ser nula.");
        }
        this.fechaIncorporacion = fechaIncorporacion;
    }

    /** Date of the most recent reading session; {@code null} when never read. */
    public LocalDate getFechaUltimaLectura() {
        return fechaUltimaLectura;
    }

    /** Clears with {@code null} when the book is marked unread again. */
    public void setFechaUltimaLectura(LocalDate fechaUltimaLectura) {
        this.fechaUltimaLectura = fechaUltimaLectura;
    }
}
