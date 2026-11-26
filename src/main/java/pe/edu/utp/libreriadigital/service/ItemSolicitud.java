package pe.edu.utp.libreriadigital.service;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * A purchase line as requested by the caller: book id plus quantity. The
 * actual title and price come from the catalogue at registration time.
 */
public record ItemSolicitud(String idLibro, int cantidad) {

    public ItemSolicitud {
        Validaciones.exigirTextoNoVacio(idLibro, "Id del libro");
        if (cantidad < 1) {
            throw new DatoInvalidoException("La cantidad debe ser al menos 1.");
        }
    }
}
