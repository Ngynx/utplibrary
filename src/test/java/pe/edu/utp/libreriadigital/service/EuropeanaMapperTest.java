package pe.edu.utp.libreriadigital.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import pe.edu.utp.libreriadigital.model.ExternalBook;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T2 (fase 11, S2/S3/S7): mapping of simulated Europeana payloads — string
 * vs array shapes, absent fields and catalogue filtering. No real API calls.
 */
class EuropeanaMapperTest {

    private static final ObjectMapper MAPEADOR = new ObjectMapper();

    private static JsonNode json(String texto) throws Exception {
        return MAPEADOR.readTree(texto);
    }

    @Test
    void mapeaLosCamposPrincipalesDeUnResultadoCompleto() throws Exception {
        JsonNode respuesta = json("""
                {"items":[{
                  "id":"/90462/text/1",
                  "type":"TEXT",
                  "title":["Don Quijote de la Mancha"],
                  "dcCreator":["Miguel de Cervantes","Juan de la Cuesta"],
                  "dcDescription":["Primera edición"],
                  "year":"1605",
                  "language":["es"],
                  "edmPreview":["https://api.europeana.eu/thumb/1.jpg",
                                "https://api.europeana.eu/thumb/1b.jpg"],
                  "edmIsShownAt":["https://biblioteca.example/quiote"],
                  "edmRights":{"rdflib":"http://creativecommons.org/publicdomain/zero/1.0/"},
                  "provider":["Biblioteca Nacional"]
                }]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(1, libros.size());
        ExternalBook libro = libros.get(0);
        assertEquals("/90462/text/1", libro.externalId());
        assertEquals("Don Quijote de la Mancha", libro.title());
        assertEquals(List.of("Miguel de Cervantes", "Juan de la Cuesta"), libro.authors());
        assertEquals("Primera edición", libro.description());
        assertEquals("1605", libro.publicationDate());
        assertEquals("es", libro.language());
        assertEquals("https://api.europeana.eu/thumb/1.jpg", libro.coverUrl(),
                "debe usarse la primera miniatura de edmPreview");
        assertEquals("https://biblioteca.example/quiote", libro.sourceUrl());
        assertEquals("http://creativecommons.org/publicdomain/zero/1.0/", libro.rights());
        assertEquals("Biblioteca Nacional", libro.provider());
    }

    @Test
    void toleraElTituloYLaDescripcionComoCadenaOComoLista() throws Exception {
        JsonNode respuesta = json("""
                {"items":[
                  {"id":"a","type":"TEXT","title":"Título en cadena",
                   "dcDescription":"Descripción en cadena"},
                  {"id":"b","type":"TEXT","title":["Título en lista"],
                   "dcDescription":["Descripción en lista"]}
                ]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(2, libros.size());
        assertEquals("Título en cadena", libros.get(0).title());
        assertEquals("Descripción en cadena", libros.get(0).description());
        assertEquals("Título en lista", libros.get(1).title());
        assertEquals("Descripción en lista", libros.get(1).description());
    }

    @Test
    void dejaLosCamposAusentesComoVaciosYNuncaInventaValores() throws Exception {
        JsonNode respuesta = json("""
                {"items":[{"id":"x","type":"TEXT","title":["Solo título"]}]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(1, libros.size());
        ExternalBook libro = libros.get(0);
        assertTrue(libro.authors().isEmpty());
        assertNull(libro.description());
        assertNull(libro.publicationDate());
        assertNull(libro.language());
        assertNull(libro.coverUrl());
        assertNull(libro.sourceUrl());
        assertNull(libro.rights());
        assertNull(libro.provider());
    }

    @Test
    void tomaLaFechaDePublicacionDeYearODcDate() throws Exception {
        JsonNode respuesta = json("""
                {"items":[
                  {"id":"a","type":"TEXT","title":["Con year"],"year":"1599"},
                  {"id":"b","type":"TEXT","title":["Con dcDate"],"dcDate":["1800"]}
                ]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals("1599", libros.get(0).publicationDate());
        assertEquals("1800", libros.get(1).publicationDate());
    }

    @Test
    void interpretaLosDerechosTambienComoCadena() throws Exception {
        JsonNode respuesta = json("""
                {"items":[{"id":"a","type":"TEXT","title":["Con derechos"],
                  "edmRights":"http://example.org/rights"}]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals("http://example.org/rights", libros.get(0).rights());
    }

    @Test
    void ignoraLosRecursosSinTitulo() throws Exception {
        JsonNode respuesta = json("""
                {"items":[
                  {"id":"a","type":"TEXT"},
                  {"id":"b","type":"TEXT","title":["  "]},
                  {"id":"c","type":"TEXT","title":["Sí tiene título"]}
                ]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(1, libros.size());
        assertEquals("Sí tiene título", libros.get(0).title());
    }

    @Test
    void ignoraLosRecursosSinIdentificador() throws Exception {
        JsonNode respuesta = json("""
                {"items":[
                  {"type":"TEXT","title":["Sin identificador"]},
                  {"id":"ok","type":"TEXT","title":["Con identificador"]}
                ]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(1, libros.size(), "sin id no hay procedencia ni control de duplicados");
        assertEquals("ok", libros.get(0).externalId());
    }

    @Test
    void ignoraLosRecursosQueNoSonTexto() throws Exception {
        JsonNode respuesta = json("""
                {"items":[
                  {"id":"img","type":"IMAGE","title":["Una imagen"]},
                  {"id":"txt","type":"TEXT","title":["Un libro"]}
                ]}
                """);

        List<ExternalBook> libros = EuropeanaMapper.mapear(respuesta);

        assertEquals(1, libros.size());
        assertEquals("Un libro", libros.get(0).title());
    }

    @Test
    void toleraUnaRespuestaSinItems() throws Exception {
        assertTrue(EuropeanaMapper.mapear(json("{\"totalResults\":0}")).isEmpty());
        assertTrue(EuropeanaMapper.mapear(json("{\"items\":\"raro\"}")).isEmpty());
    }
}
