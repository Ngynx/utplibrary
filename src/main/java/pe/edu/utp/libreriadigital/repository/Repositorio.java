package pe.edu.utp.libreriadigital.repository;

import java.util.List;
import java.util.Optional;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Identificable;

/**
 * Generic access contract for a collection of identified entities.
 *
 * @param <T> entity type stored by the repository
 */
public interface Repositorio<T extends Identificable> {

    /** Immutable copy of every stored entity, in insertion order. */
    List<T> obtenerTodos();

    /** The entity with the given id, or empty when it does not exist. */
    Optional<T> buscarPorId(String id);

    /** Stores the entity and persists the change. */
    void agregar(T entidad) throws PersistenciaException;

    /**
     * Replaces an existing entity and persists the change.
     *
     * @throws pe.edu.utp.libreriadigital.exception.DatoInvalidoException when
     *         no entity with that id is stored
     */
    void actualizar(T entidad) throws PersistenciaException;

    /** @return {@code true} when an entity with that id was removed. */
    boolean eliminar(String id) throws PersistenciaException;
}
