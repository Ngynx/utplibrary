package pe.edu.utp.libreriadigital.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import pe.edu.utp.libreriadigital.exception.EuropeanaException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import pe.edu.utp.libreriadigital.util.EnvFile;

/**
 * Thin HTTP client for the Europeana search API (fase 11, S1). Builds the
 * documented query-string contract and never blocks the caller beyond the
 * configured timeouts. Credentials come from a supplier so the environment
 * variable is read at request time and can be replaced in tests; the key is
 * only ever sent as the {@code X-Api-Key} header and never appears in URLs
 * or error messages.
 */
public class EuropeanaApiClient {

    /** Environment variable holding the Europeana API key. */
    public static final String VARIABLE_API_KEY = "EUROPEANA_API_KEY";

    private static final String URL_BASE_DEFECTO = "https://api.europeana.eu";
    private static final String RUTA_BUSQUEDA = "/record/v2/search.json";
    private static final Duration TIMEOUT_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_PETICION = Duration.ofSeconds(15);

    private final String baseUrl;
    private final Supplier<String> apiKey;
    private final HttpClient http;
    private final ObjectMapper mapeador = new ObjectMapper();

    public EuropeanaApiClient(String baseUrl, Supplier<String> apiKey) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl");
        this.apiKey = Objects.requireNonNull(apiKey, "apiKey");
        this.http = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT_CONEXION)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Client bound to the production endpoint: the key comes from the
     * process environment first, falling back to a local {@code .env} file
     * in the working directory (fase 11, S1 — explicit environment wins).
     */
    public static EuropeanaApiClient desdeEntorno() {
        return construirDesde(URL_BASE_DEFECTO, System::getenv, Path.of(".env"));
    }

    /**
     * Key-resolution seam: {@code entorno} first (a real environment
     * variable always wins over the file), {@code archivoEnv} as fallback.
     */
    static EuropeanaApiClient construirDesde(String baseUrl,
            Function<String, String> entorno, Path archivoEnv) {
        return new EuropeanaApiClient(baseUrl, () -> {
            String clave = entorno.apply(VARIABLE_API_KEY);
            if (clave == null || clave.isBlank()) {
                clave = EnvFile.leer(archivoEnv, VARIABLE_API_KEY);
            }
            return clave;
        });
    }

    /**
     * Runs one search page against {@code search.json}.
     *
     * @param consulta free-text query
     * @param start    0-based offset of the first result
     * @param rows     page size
     * @return the parsed JSON body
     * @throws EuropeanaException if the key is missing, the request fails,
     *                            Europeana answers with an error status or
     *                            the payload is not valid JSON
     */
    public JsonNode buscar(String consulta, int start, int rows) throws EuropeanaException {
        Objects.requireNonNull(consulta, "consulta");
        String clave = apiKey.get();
        if (clave == null || clave.isBlank()) {
            throw new EuropeanaException(
                    "Falta la variable de entorno " + VARIABLE_API_KEY
                            + ". Configúrala con la clave de Europeana antes de buscar.");
        }
        HttpRequest peticion = HttpRequest.newBuilder(construirUri(consulta.trim(), start, rows))
                .timeout(TIMEOUT_PETICION)
                .header("X-Api-Key", clave)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> respuesta;
        try {
            respuesta = http.send(peticion,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException fallo) {
            throw new EuropeanaException(
                    "Europeana no respondió a tiempo. Intenta nuevamente.", fallo);
        } catch (IOException fallo) {
            throw new EuropeanaException(
                    "No se pudo conectar con Europeana. Revisa tu conexión a internet.",
                    fallo);
        } catch (InterruptedException fallo) {
            Thread.currentThread().interrupt();
            throw new EuropeanaException("La búsqueda fue interrumpida.", fallo);
        }
        int estado = respuesta.statusCode();
        if (estado == 401 || estado == 403) {
            throw new EuropeanaException("Europeana rechazó la API key (HTTP " + estado
                    + "). Verifica " + VARIABLE_API_KEY + ".");
        }
        if (estado < 200 || estado >= 300) {
            throw new EuropeanaException(
                    "Europeana devolvió un error (HTTP " + estado + "). Intenta más tarde.");
        }
        try {
            JsonNode nodo = mapeador.readTree(respuesta.body());
            if (nodo.path("success").isMissingNode() || nodo.path("success").asBoolean(true)) {
                return nodo;
            }
            throw new EuropeanaException("Europeana rechazó la búsqueda: "
                    + nodo.path("error").asText("error desconocido"));
        } catch (com.fasterxml.jackson.core.JsonProcessingException fallo) {
            throw new EuropeanaException("Europeana devolvió una respuesta ilegible.", fallo);
        }
    }

    /** Builds the documented query contract: query/rows/start/thumbnail/qf/profile. */
    private URI construirUri(String consulta, int start, int rows) {
        String url = baseUrl + RUTA_BUSQUEDA
                + "?query=" + codificar(consulta)
                + "&rows=" + rows
                + "&start=" + start
                + "&thumbnail=true"
                + "&qf=" + codificar("TYPE:TEXT")
                + "&profile=rich";
        return URI.create(url);
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
