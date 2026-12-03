package pe.edu.utp.libreriadigital.service;

import com.fasterxml.jackson.databind.JsonNode;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.EuropeanaException;
import pe.edu.utp.libreriadigital.model.ExternalBook;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Search use-case over Europeana (fase 11, S2/S3): pagination with 20 rows
 * per page (API {@code start} is 1-based), item prioritisation and error
 * propagation from {@link EuropeanaApiClient}. Never called from the FX
 * application thread — the controller runs it in the background.
 */
public final class EuropeanaService {

    /** Page size agreed in S3 ({@code rows=20}). */
    public static final int FILAS_POR_PAGINA = 20;

    private final EuropeanaApiClient cliente;

    public EuropeanaService(EuropeanaApiClient cliente) {
        this.cliente = Objects.requireNonNull(cliente, "cliente");
    }

    /**
     * Fetches one page of results for a free-text query.
     *
     * @param consulta free-text query, must not be blank
     * @param pagina   1-based page number
     * @return the mapped, prioritised page with pagination counters
     * @throws DatoInvalidoException if the query is blank or the page &lt; 1
     * @throws EuropeanaException    if the remote query fails
     */
    public ResultadoBusqueda buscar(String consulta, int pagina)
            throws EuropeanaException {
        if (consulta == null || consulta.isBlank()) {
            throw new DatoInvalidoException("La búsqueda no puede estar vacía.");
        }
        if (pagina < 1) {
            throw new DatoInvalidoException("La página debe ser mayor o igual a 1.");
        }
        int inicio = (pagina - 1) * FILAS_POR_PAGINA + 1;
        JsonNode respuesta = cliente.buscar(consulta.trim(), inicio, FILAS_POR_PAGINA);
        List<ExternalBook> encontrados = priorizar(EuropeanaMapper.mapear(respuesta));
        int total = Math.max(0, respuesta.path("totalResults").asInt(0));
        int totalPaginas = (int) Math.ceil(total / (double) FILAS_POR_PAGINA);
        return new ResultadoBusqueda(encontrados, total, pagina, totalPaginas);
    }

    /**
     * Stable in-page ordering: items with a cover first, then with an author
     * (S3 "priorizar recursos con miniatura, título y autor"). Does not drop
     * anything — prioritisation is not filtering.
     */
    private static List<ExternalBook> priorizar(List<ExternalBook> items) {
        return items.stream()
                .sorted(Comparator
                        .comparing((ExternalBook libro) -> libro.coverUrl() == null ? 1 : 0)
                        .thenComparing(libro -> libro.authors().isEmpty() ? 1 : 0))
                .toList();
    }
}
