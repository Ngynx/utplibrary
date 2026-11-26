package pe.edu.utp.libreriadigital.model;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * User-defined collection of books, stored as book identifiers to keep the
 * model independent from persistence concerns.
 */
public final class Coleccion implements Identificable {

    private final String id;
    private String nombre;
    private final String idPropietario;
    private final LinkedHashSet<String> idsLibros = new LinkedHashSet<>();

    public Coleccion(String nombre, String idPropietario) {
        this(UUID.randomUUID().toString(), nombre, idPropietario);
    }

    public Coleccion(String id, String nombre, String idPropietario) {
        Validaciones.exigirTextoNoVacio(id, "Id");
        Validaciones.exigirTextoNoVacio(nombre, "Nombre de la colección");
        Validaciones.exigirTextoNoVacio(idPropietario, "Id del propietario");
        this.id = id;
        this.nombre = nombre;
        this.idPropietario = idPropietario;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        Validaciones.exigirTextoNoVacio(nombre, "Nombre de la colección");
        this.nombre = nombre;
    }

    public String getIdPropietario() {
        return idPropietario;
    }

    /** @return {@code true} when the book was not already in the collection. */
    public boolean agregarLibro(String idLibro) {
        Validaciones.exigirTextoNoVacio(idLibro, "Id del libro");
        return idsLibros.add(idLibro);
    }

    /** @return {@code true} when the book was present and got removed. */
    public boolean quitarLibro(String idLibro) {
        return idsLibros.remove(idLibro);
    }

    /** Immutable copy of the book identifiers in insertion order. */
    public List<String> getIdsLibros() {
        return List.copyOf(idsLibros);
    }
}
