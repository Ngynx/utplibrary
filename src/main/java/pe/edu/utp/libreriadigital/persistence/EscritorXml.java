package pe.edu.utp.libreriadigital.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import pe.edu.utp.libreriadigital.exception.PersistenciaException;

/**
 * Writes XML text using a temporary file in the same directory and an atomic
 * move, so a failed write never corrupts the previous file.
 */
public final class EscritorXml {

    private EscritorXml() {
    }

    public static void guardar(Path destino, String contenido) throws PersistenciaException {
        if (destino == null) {
            throw new PersistenciaException("La ruta de destino no puede ser nula.");
        }
        if (contenido == null) {
            throw new PersistenciaException("El contenido XML no puede ser nulo.");
        }
        try {
            Path rutaAbsoluta = destino.toAbsolutePath();
            Path directorio = rutaAbsoluta.getParent();
            if (directorio != null) {
                Files.createDirectories(directorio);
            }

            Path temporal = Files.createTempFile(directorio, "escribiendo-", ".tmp");
            try {
                Files.writeString(temporal, contenido, StandardCharsets.UTF_8);
                Files.move(temporal, rutaAbsoluta,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                // Si el move ya tuvo éxito el temporal ya no existe.
                Files.deleteIfExists(temporal);
            }
        } catch (IOException e) {
            throw new PersistenciaException(
                    "No se pudo escribir el XML " + destino + ": " + e.getMessage(), e);
        }
    }
}
