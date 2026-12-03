package pe.edu.utp.libreriadigital.service;

import pe.edu.utp.libreriadigital.model.ExternalBook;

import java.util.List;
import java.util.Objects;

/**
 * One page of Europeana results (fase 11, S3): the mapped items plus the
 * pagination counters needed by the UI.
 *
 * @param resultados    items of the requested page, prioritised (cover first)
 * @param totalResultados total matches reported by Europeana
 * @param pagina        1-based page number that was requested
 * @param totalPaginas  total pages available (0 when there are no results)
 */
public record ResultadoBusqueda(
        List<ExternalBook> resultados,
        int totalResultados,
        int pagina,
        int totalPaginas) {

    public ResultadoBusqueda {
        resultados = resultados == null ? List.of() : List.copyOf(resultados);
    }

    public boolean hayAnterior() {
        return pagina > 1;
    }

    public boolean haySiguiente() {
        return pagina < totalPaginas;
    }
}
