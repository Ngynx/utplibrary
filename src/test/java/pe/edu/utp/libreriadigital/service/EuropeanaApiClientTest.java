package pe.edu.utp.libreriadigital.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.libreriadigital.exception.EuropeanaException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1 (fase 11, S1/S7): request contract of {@link EuropeanaApiClient} against
 * a local JDK HTTP server with simulated JSON — the real API is never called.
 */
class EuropeanaApiClientTest {

    private static final String CLAVE_SECRETA = "clave-secreta-de-prueba-123";
    private static final String JSON_DEFECTO = "{\"items\":[],\"totalResults\":0}";

    private HttpServer servidor;
    private String baseUrl;
    private AtomicInteger peticiones;
    private Map<String, String> ultimaConsulta;
    private String ultimaCabeceraClave;
    private int estadoRespuesta;
    private String cuerpoRespuesta;

    @BeforeEach
    void configurar() throws IOException {
        peticiones = new AtomicInteger();
        ultimaConsulta = new HashMap<>();
        estadoRespuesta = 200;
        cuerpoRespuesta = JSON_DEFECTO;
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/record/v2/search.json", this::responder);
        servidor.start();
        baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    private void responder(HttpExchange exchange) throws IOException {
        peticiones.incrementAndGet();
        ultimaCabeceraClave = exchange.getRequestHeaders().getFirst("X-Api-Key");
        ultimaConsulta = parsearConsulta(exchange.getRequestURI());
        byte[] bytes = cuerpoRespuesta.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(estadoRespuesta, bytes.length);
        try (OutputStream salida = exchange.getResponseBody()) {
            salida.write(bytes);
        }
    }

    private static Map<String, String> parsearConsulta(URI uri) {
        Map<String, String> parametros = new HashMap<>();
        String consulta = uri.getRawQuery();
        if (consulta == null) {
            return parametros;
        }
        for (String par : consulta.split("&")) {
            int igual = par.indexOf('=');
            String clave = igual < 0 ? par : par.substring(0, igual);
            String valor = igual < 0 ? "" : par.substring(igual + 1);
            parametros.put(java.net.URLDecoder.decode(clave, StandardCharsets.UTF_8),
                    java.net.URLDecoder.decode(valor, StandardCharsets.UTF_8));
        }
        return parametros;
    }

    private EuropeanaApiClient cliente() {
        return new EuropeanaApiClient(baseUrl, () -> CLAVE_SECRETA);
    }

    @Test
    void construyeLaBusquedaConLosParametrosDeEuropeana() throws Exception {
        JsonNode respuesta = cliente().buscar("quijote", 41, 20);

        assertNotNull(respuesta);
        assertEquals(1, peticiones.get());
        assertEquals("quijote", ultimaConsulta.get("query"));
        assertEquals("41", ultimaConsulta.get("start"));
        assertEquals("20", ultimaConsulta.get("rows"));
        assertEquals("true", ultimaConsulta.get("thumbnail"));
        assertEquals("TYPE:TEXT", ultimaConsulta.get("qf"));
        assertEquals("rich", ultimaConsulta.get("profile"));
    }

    @Test
    void enviaLaApiKeyEnElHeaderXApiKeyYSoloAhi() throws Exception {
        cliente().buscar("miguel", 0, 20);

        assertEquals(CLAVE_SECRETA, ultimaCabeceraClave);
        assertFalse(ultimaConsulta.containsValue(CLAVE_SECRETA),
                "la clave nunca debe viajar en la URL");
    }

    @Test
    void sinApiKeyFallaAntesDeHacerLaPeticion() {
        EuropeanaApiClient sinClave = new EuropeanaApiClient(baseUrl, () -> null);

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> sinClave.buscar("quijote", 0, 20));

        assertTrue(fallo.getMessage().contains(EuropeanaApiClient.VARIABLE_API_KEY),
                "el mensaje debe nombrar la variable de entorno: " + fallo.getMessage());
        assertEquals(0, peticiones.get(), "no debe enviarse ninguna petición sin clave");
    }

    @Test
    void apiKeyEnBlancoTambienSeRechaza() {
        EuropeanaApiClient claveVacia = new EuropeanaApiClient(baseUrl, () -> "   ");

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> claveVacia.buscar("quijote", 0, 20));

        assertTrue(fallo.getMessage().contains(EuropeanaApiClient.VARIABLE_API_KEY));
        assertEquals(0, peticiones.get());
    }

    @Test
    void errorHttp500SeReportaConMensajeComprensible() {
        estadoRespuesta = 500;
        cuerpoRespuesta = "error interno";

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> cliente().buscar("quijote", 0, 20));

        assertTrue(fallo.getMessage().contains("500"),
                "el mensaje debe incluir el estado HTTP: " + fallo.getMessage());
    }

    @Test
    void errorHttp401SeAsociaALaApiKey() {
        estadoRespuesta = 401;
        cuerpoRespuesta = "{\"error\":\"unauthorized\"}";

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> cliente().buscar("quijote", 0, 20));

        assertTrue(fallo.getMessage().contains("401"));
        assertFalse(fallo.getMessage().contains(CLAVE_SECRETA),
                "los mensajes de error jamás deben filtrar la clave");
    }

    @Test
    void devuelveElJsonDeLaRespuesta() throws Exception {
        cuerpoRespuesta = "{\"items\":[{\"id\":\"abc\"}],\"totalResults\":1}";

        JsonNode respuesta = cliente().buscar("poesia", 0, 20);

        assertEquals(1, respuesta.path("totalResults").asInt());
        assertEquals("abc", respuesta.path("items").get(0).path("id").asText());
    }

    @Test
    void jsonInvalidoGeneraEuropeanaException() {
        cuerpoRespuesta = "esto no es json";

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> cliente().buscar("quijote", 0, 20));

        assertFalse(fallo.getMessage().isBlank());
    }

    @Test
    void successFalsoEnHttp200SeReportaComoError() {
        cuerpoRespuesta = "{\"success\":false,\"error\":\"Invalid API key\"}";

        EuropeanaException fallo = assertThrows(EuropeanaException.class,
                () -> cliente().buscar("quijote", 0, 20));

        assertTrue(fallo.getMessage().contains("Invalid API key"),
                "el mensaje debe reflejar el error de Europeana: " + fallo.getMessage());
        assertFalse(fallo.getMessage().contains(CLAVE_SECRETA));
    }

    @Test
    void laVariableDeEntornoTienePrioridadSobreElArchivoEnv(
            @TempDir java.nio.file.Path directorio) throws Exception {
        java.nio.file.Path archivo = directorio.resolve(".env");
        java.nio.file.Files.writeString(archivo,
                "EUROPEANA_API_KEY=clave-del-archivo\n");
        Map<String, String> entorno =
                Map.of(EuropeanaApiClient.VARIABLE_API_KEY, CLAVE_SECRETA);

        EuropeanaApiClient cliente = EuropeanaApiClient
                .construirDesde(baseUrl, entorno::get, archivo);
        cliente.buscar("quijote", 1, 20);

        assertEquals(CLAVE_SECRETA, ultimaCabeceraClave,
                "el entorno real debe ganar sobre el archivo .env");
    }

    @Test
    void sinVariableDeEntornoLeeLaClaveDelArchivoEnv(
            @TempDir java.nio.file.Path directorio) throws Exception {
        java.nio.file.Path archivo = directorio.resolve(".env");
        java.nio.file.Files.writeString(archivo,
                "export EUROPEANA_API_KEY=\"clave-del-archivo\"\n");

        EuropeanaApiClient cliente = EuropeanaApiClient
                .construirDesde(baseUrl, nombre -> null, archivo);
        cliente.buscar("quijote", 1, 20);

        assertEquals("clave-del-archivo", ultimaCabeceraClave,
                "sin variable de entorno, la clave viene del archivo .env");
    }
}
