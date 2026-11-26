package pe.edu.utp.libreriadigital.repository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.PersistenciaException;
import pe.edu.utp.libreriadigital.model.Identificable;
import pe.edu.utp.libreriadigital.persistence.Conversor;
import pe.edu.utp.libreriadigital.persistence.EscritorXml;
import pe.edu.utp.libreriadigital.persistence.LectorXml;
import pe.edu.utp.libreriadigital.persistence.XmlSoporte;

/**
 * Repository that keeps entities in memory and mirrors every mutation to an
 * XML file.
 *
 * <p>The file is loaded once in the constructor and rewritten atomically on
 * each change. The in-memory state is only updated after the write succeeds,
 * so a failed write never leaves memory and disk out of sync.</p>
 *
 * @param <T> entity type stored by this repository
 */
public class RepositorioXml<T extends Identificable> implements Repositorio<T> {

    private final Path archivo;
    private final Conversor<T> conversor;
    private final Map<String, T> porId = new LinkedHashMap<>();

    /**
     * @param archivo  target XML file; it is created on first write
     * @param conversor mapping between entities and the DOM tree
     * @throws PersistenciaException when the file exists but cannot be read
     */
    public RepositorioXml(Path archivo, Conversor<T> conversor) throws PersistenciaException {
        if (archivo == null || conversor == null) {
            throw new PersistenciaException("El archivo y el conversor son obligatorios.");
        }
        this.archivo = archivo;
        this.conversor = conversor;
        cargar();
    }

    private void cargar() throws PersistenciaException {
        if (!Files.exists(archivo)) {
            return;
        }
        Document documento = LectorXml.leer(archivo);
        Element raiz = documento.getDocumentElement();
        if (!conversor.nombreRaiz().equals(raiz.getTagName())) {
            throw new PersistenciaException("Se esperaba <" + conversor.nombreRaiz()
                    + "> en " + archivo + ", pero se encontró <" + raiz.getTagName() + ">.");
        }
        for (T entidad : conversor.leerTodos(raiz)) {
            if (porId.put(entidad.getId(), entidad) != null) {
                throw new PersistenciaException(
                        "Identificador duplicado en " + archivo + ": " + entidad.getId());
            }
        }
    }

    @Override
    public List<T> obtenerTodos() {
        return List.copyOf(porId.values());
    }

    @Override
    public Optional<T> buscarPorId(String id) {
        return Optional.ofNullable(porId.get(id));
    }

    @Override
    public void agregar(T entidad) throws PersistenciaException {
        if (entidad == null) {
            throw new DatoInvalidoException("La entidad no puede ser nula.");
        }
        if (porId.containsKey(entidad.getId())) {
            throw new DatoInvalidoException(
                    "Ya existe una entidad con el identificador: " + entidad.getId());
        }
        Map<String, T> candidato = new LinkedHashMap<>(porId);
        candidato.put(entidad.getId(), entidad);
        guardar(candidato);
        commit(candidato);
    }

    @Override
    public void actualizar(T entidad) throws PersistenciaException {
        if (entidad == null) {
            throw new DatoInvalidoException("La entidad no puede ser nula.");
        }
        if (!porId.containsKey(entidad.getId())) {
            throw new DatoInvalidoException(
                    "No existe una entidad con el identificador: " + entidad.getId());
        }
        Map<String, T> candidato = new LinkedHashMap<>(porId);
        candidato.put(entidad.getId(), entidad);
        guardar(candidato);
        commit(candidato);
    }

    @Override
    public boolean eliminar(String id) throws PersistenciaException {
        if (!porId.containsKey(id)) {
            return false;
        }
        Map<String, T> candidato = new LinkedHashMap<>(porId);
        candidato.remove(id);
        guardar(candidato);
        commit(candidato);
        return true;
    }

    private void guardar(Map<String, T> candidato) throws PersistenciaException {
        Document documento = XmlSoporte.nuevoDocumento();
        Element raiz = documento.createElement(conversor.nombreRaiz());
        documento.appendChild(raiz);
        for (T entidad : candidato.values()) {
            raiz.appendChild(conversor.crearElemento(documento, entidad));
        }
        EscritorXml.guardar(archivo, conversor.serializar(documento));
    }

    private void commit(Map<String, T> candidato) {
        porId.clear();
        porId.putAll(candidato);
    }
}
