package pe.edu.utp.libreriadigital.model;

/**
 * Contract for domain entities identified by a unique string id.
 *
 * <p>Enables generic repositories in later phases, e.g.
 * {@code Repositorio<T extends Identificable>}.</p>
 */
public interface Identificable {

    String getId();
}
