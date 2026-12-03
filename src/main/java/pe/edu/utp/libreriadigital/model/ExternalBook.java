package pe.edu.utp.libreriadigital.model;

import java.util.List;
import java.util.Objects;

/**
 * A single search result coming from the Europeana API (fase 11, S2).
 * Purely external metadata: it never carries a local file path or price.
 * Absent fields are {@code null} (or an empty author list) — the mapper
 * never invents values for missing data.
 */
public record ExternalBook(
        String externalId,
        String title,
        List<String> authors,
        String description,
        String publicationDate,
        String language,
        String coverUrl,
        String sourceUrl,
        String rights,
        String provider) {

    public ExternalBook {
        Objects.requireNonNull(externalId, "externalId");
        Objects.requireNonNull(title, "title");
        authors = authors == null ? List.of() : List.copyOf(authors);
    }
}
