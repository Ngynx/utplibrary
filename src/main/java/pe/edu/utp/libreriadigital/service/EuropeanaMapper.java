package pe.edu.utp.libreriadigital.service;

import com.fasterxml.jackson.databind.JsonNode;
import pe.edu.utp.libreriadigital.model.ExternalBook;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts a Europeana search payload into {@link ExternalBook}s (fase 11, S2/S3).
 * Tolerates string-or-array fields, missing values and multiple authors; items
 * without a displayable title, without an identifier or that are not TEXT
 * resources are skipped — they cannot be tracked books for this catalogue.
 * The final classification decision still belongs to the administrator in the
 * detail view (S3): nothing here claims every TEXT record is a book.
 */
public final class EuropeanaMapper {

    private EuropeanaMapper() {
    }

    /**
     * Maps every usable item of a search response.
     *
     * @param respuesta parsed {@code search.json} body
     * @return mapped external books, never {@code null}
     */
    public static List<ExternalBook> mapear(JsonNode respuesta) {
        if (respuesta == null) {
            return List.of();
        }
        JsonNode items = respuesta.path("items");
        if (!items.isArray()) {
            return List.of();
        }
        List<ExternalBook> libros = new ArrayList<>();
        for (JsonNode item : items) {
            String identificador = primerTexto(item, "id");
            if (identificador == null) {
                continue;
            }
            String titulo = primerTexto(item, "title");
            if (titulo == null) {
                continue;
            }
            String tipo = primerTexto(item, "type");
            if (tipo != null && !"TEXT".equalsIgnoreCase(tipo)) {
                continue;
            }
            String fecha = primerTexto(item, "year");
            if (fecha == null) {
                fecha = primerTexto(item, "dcDate");
            }
            String proveedor = primerTexto(item, "provider");
            if (proveedor == null) {
                proveedor = primerTexto(item, "dataProvider");
            }
            libros.add(new ExternalBook(identificador, titulo,
                    textos(item, "dcCreator"),
                    primerTexto(item, "dcDescription"),
                    fecha,
                    primerTexto(item, "language"),
                    primerTexto(item, "edmPreview"),
                    primerTexto(item, "edmIsShownAt"),
                    derechos(item.path("edmRights")),
                    proveedor));
        }
        return List.copyOf(libros);
    }

    /** Reads a field that may be a single value or an array of values. */
    private static List<String> textos(JsonNode padre, String campo) {
        JsonNode nodo = padre.path(campo);
        List<String> valores = new ArrayList<>();
        if (nodo.isMissingNode() || nodo.isNull()) {
            return valores;
        }
        if (nodo.isArray()) {
            for (JsonNode elemento : nodo) {
                agregarValor(elemento, valores);
            }
        } else {
            agregarValor(nodo, valores);
        }
        return valores;
    }

    private static void agregarValor(JsonNode nodo, List<String> valores) {
        if (nodo.isValueNode() && !nodo.isNull()) {
            String valor = nodo.asText();
            if (!valor.isBlank()) {
                valores.add(valor.trim());
            }
        }
    }

    private static String primerTexto(JsonNode padre, String campo) {
        List<String> valores = textos(padre, campo);
        return valores.isEmpty() ? null : valores.get(0);
    }

    /** {@code edmRights} may be a string, an array or an object with {@code rdflib}. */
    private static String derechos(JsonNode nodo) {
        if (nodo == null || nodo.isMissingNode() || nodo.isNull()) {
            return null;
        }
        if (nodo.isArray()) {
            for (JsonNode elemento : nodo) {
                String valor = derechos(elemento);
                if (valor != null) {
                    return valor;
                }
            }
            return null;
        }
        if (nodo.isObject()) {
            String rdflib = nodo.path("rdflib").asText("");
            return rdflib.isBlank() ? null : rdflib;
        }
        if (nodo.isValueNode()) {
            String valor = nodo.asText();
            return valor.isBlank() ? null : valor;
        }
        return null;
    }
}
