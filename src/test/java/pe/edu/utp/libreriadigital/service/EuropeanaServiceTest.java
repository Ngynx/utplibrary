package pe.edu.utp.libreriadigital.service;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.exception.EuropeanaException;
import pe.edu.utp.libreriadigital.model.ExternalBook;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T2 (fase 11, S3/S7): pagination contract (API {@code start} is 1-based),
 * page totals, prioritisation and error propagation — served by a local JDK
 * HTTP server with simulated JSON, never the real API.
 */
class EuropeanaServiceTest {

    private static final String CLAVE = "clave-de-prueba";

    private HttpServer servidor;
    private EuropeanaService servicio;
    private Map<String, String> ultimaConsulta;
    private int estadoRespuesta;
    private String cuerpoRespuesta;

    @BeforeEach
    void configurar() throws IOException {
        ultimaConsulta = new HashMap<>();
        estadoRespuesta = 200;
        cuerpoRespuesta = "{\"totalResults\":0,\"items\":[]}";
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/record/v2/search.json", this::responder);
        servidor.start();
        String baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
        servicio = new EuropeanaService(new EuropeanaApiClient(baseUrl, () -> CLAVE));
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    private void responder(HttpExchange exchange) throws IOException {
        ultimaConsulta = parsearConsulta(exchange.getRequestURI());
        byte[] bytes = cuerpoRespuesta.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(estadoRespuesta, bytes.length);
        try (OutputStream salida = exchange.getResponseBody()) {
            salida.write(bytes);
        }
    }

    private static Map<String, String> parsearConsulta(URI uri) {
        Map<String, String> parametros = new HashMap<>();
        if (uri.getRawQuery() == null) {
            return parametros;
        }
        for (String par : uri.getRawQuery().split("&")) {
            int igual = par.indexOf('=');
            String clave = igual < 0 ? par : par.substring(0, igual);
            String valor = igual < 0 ? "" : par.substring(igual + 1);
            parametros.put(java.net.URLDecoder.decode(clave, StandardCharsets.UTF_8),
                    java.net.URLDecoder.decode(valor, StandardCharsets.UTF_8));
        }
        return parametros;
    }

    private static String item(String id, String titulo, String miniatura, String autor) {
        StringBuilder texto = new StringBuilder("{\"id\":\"").append(id)
                .append("\",\"type\":\"TEXT\"");
        if (titulo != null) {
            texto.append(",\"title\":[\"").append(titulo).append("\"]");
        }
        if (miniatura != null) {
            texto.append(",\"edmPreview\":[\"").append(miniatura).append("\"]");
        }
        if (autor != null) {
            texto.append(",\"dcCreator\":[\"").append(autor).append("\"]");
        }
        return texto.append("}").toString();
    }

    @Test
    void paginaUnoSolicitaElPrimerItemDeLaApi() throws Exception {
        servicio.buscar("quijote", 1);

        assertEquals("1", ultimaConsulta.get("start"),
                "la API de Europeana indexa desde 1 (doc: start base-1)");
        assertEquals("20", ultimaConsulta.get("rows"));
    }

    @Test
    void paginaTresSolicitaElItemCuarentaYUno() throws Exception {
        servicio.buscar("quijote", 3);

        assertEquals("41", ultimaConsulta.get("start"));
        assertEquals("20", ultimaConsulta.get("rows"));
    }

    @Test
    void calculaElTotalDePaginas() throws Exception {
        cuerpoRespuesta = "{\"totalResults\":45,\"items\":[]}";

        ResultadoBusqueda resultado = servicio.buscar("quijote", 1);

        assertEquals(45, resultado.totalResultados());
        assertEquals(3, resultado.totalPaginas());
        assertEquals(1, resultado.pagina());
        assertTrue(resultado.haySiguiente());
        assertFalse(resultado.hayAnterior());
    }

    @Test
    void unaBusquedaSinResultadosNoTienePaginas() throws Exception {
        ResultadoBusqueda resultado = servicio.buscar("quijote", 1);

        assertEquals(0, resultado.totalResultados());
        assertEquals(0, resultado.totalPaginas());
        assertTrue(resultado.resultados().isEmpty());
        assertFalse(resultado.haySiguiente());
        assertFalse(resultado.hayAnterior());
    }

    @Test
    void priorizaLosResultadosConMiniaturaYAutor() throws Exception {
        cuerpoRespuesta = "{\"totalResults\":3,\"items\":["
                + item("n1", "Sin nada", null, null) + ","
                + item("n2", "Con autor", null, "Autora") + ","
                + item("n3", "Con todo", "https://api.europeana.eu/t.jpg", "Autor")
                + "]}";

        ResultadoBusqueda resultado = servicio.buscar("quijote", 1);

        List<ExternalBook> orden = resultado.resultados();
        assertEquals(3, orden.size());
        assertEquals("Con todo", orden.get(0).title(), "miniatura + autor primero");
        assertEquals("Con autor", orden.get(1).title(), "luego los que tienen autor");
        assertEquals("Sin nada", orden.get(2).title(), "al final los más pobres");
    }

    @Test
    void rechazaLaPaginaCero() {
        assertThrows(DatoInvalidoException.class, () -> servicio.buscar("quijote", 0));
    }

    @Test
    void rechazaLaConsultaEnBlanco() {
        assertThrows(DatoInvalidoException.class, () -> servicio.buscar("   ", 1));
    }

    @Test
    void propagaLosErroresDelCliente() {
        estadoRespuesta = 500;
        cuerpoRespuesta = "caído";

        assertThrows(EuropeanaException.class, () -> servicio.buscar("quijote", 1));
    }
}
