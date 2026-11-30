package pe.edu.utp.libreriadigital.service;

import java.util.Objects;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Preferencias;
import pe.edu.utp.libreriadigital.repository.Repositorio;

/**
 * Reads and writes the singleton preferences record (DESIGN §11). Returns
 * the defaults while no record has been saved yet, and upserts on save so
 * the first write creates the record and later writes update it.
 */
public class ServicioPreferencias {

    private final Repositorio<Preferencias> preferencias;

    public ServicioPreferencias(Repositorio<Preferencias> preferencias) {
        this.preferencias = Objects.requireNonNull(preferencias,
                "El repositorio de preferencias es obligatorio");
    }

    /**
     * @return the stored preferences, or the defaults when none exists yet
     */
    public Preferencias obtener() {
        return preferencias.buscarPorId(Preferencias.ID_UNICA)
                .orElseGet(Preferencias::porDefecto);
    }

    /**
     * Persists the given record, creating it on the first save.
     *
     * @param nuevas preferences to store; must carry the fixed id
     * @throws PersistenciaException when the XML file cannot be written
     */
    public void guardar(Preferencias nuevas) throws PersistenciaException {
        Objects.requireNonNull(nuevas, "Las preferencias no pueden ser nulas");
        if (preferencias.buscarPorId(Preferencias.ID_UNICA).isPresent()) {
            preferencias.actualizar(nuevas);
        } else {
            preferencias.agregar(nuevas);
        }
    }
}
