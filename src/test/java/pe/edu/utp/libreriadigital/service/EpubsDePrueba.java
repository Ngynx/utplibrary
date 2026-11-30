package pe.edu.utp.libreriadigital.service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds minimal valid EPUB files inside tests, so no binary fixture is
 * committed. Chapters are plain XHTML strings in spine order.
 */
public final class EpubsDePrueba {

    private static final String CONTENIDO_CONTAINER = """
            <?xml version="1.0" encoding="UTF-8"?>
            <container version="1.0"
                    xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
              <rootfiles>
                <rootfile full-path="OEBPS/libro.opf"
                        media-type="application/oebps-package+xml"/>
              </rootfiles>
            </container>
            """;

    private EpubsDePrueba() {
    }

    /**
     * Writes an EPUB with one spine entry per given chapter.
     *
     * @param destino   target path, must end in {@code .epub}
     * @param capitulos raw XHTML documents, in spine order
     * @return the same path, for chaining
     */
    public static Path crear(Path destino, String... capitulos) throws IOException {
        StringBuilder manifest = new StringBuilder();
        StringBuilder spine = new StringBuilder();
        for (int i = 0; i < capitulos.length; i++) {
            String id = "cap" + (i + 1);
            manifest.append("    <item id=\"").append(id)
                    .append("\" href=\"").append(id)
                    .append(".xhtml\" media-type=\"application/xhtml+xml\"/>\n");
            spine.append("    <itemref idref=\"").append(id).append("\"/>\n");
        }
        String opf = """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0">
                  <metadata/>
                  <manifest>
                %s  </manifest>
                  <spine>
                %s  </spine>
                </package>
                """.formatted(manifest, spine);

        Files.createDirectories(destino.toAbsolutePath().getParent());
        try (ZipOutputStream zip = new ZipOutputStream(
                Files.newOutputStream(destino))) {
            entrada(zip, "mimetype", "application/epub+zip");
            entrada(zip, "META-INF/container.xml", CONTENIDO_CONTAINER);
            entrada(zip, "OEBPS/libro.opf", opf);
            for (int i = 0; i < capitulos.length; i++) {
                entrada(zip, "OEBPS/cap" + (i + 1) + ".xhtml", capitulos[i]);
            }
        }
        return destino;
    }

    /**
     * @param titulo    heading of the chapter
     * @param parrafos paragraph bodies; HTML tags are allowed
     * @return a complete XHTML chapter document
     */
    public static String capitulo(String titulo, String... parrafos) {
        StringBuilder cuerpo = new StringBuilder();
        for (String parrafo : parrafos) {
            cuerpo.append("<p>").append(parrafo).append("</p>\n");
        }
        if (cuerpo.isEmpty()) {
            cuerpo.append("<p></p>\n");
        }
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <html xmlns="http://www.w3.org/1999/xhtml">
                <head><title>x</title></head>
                <body>
                <h1>%s</h1>
                %s                </body>
                </html>
                """.formatted(titulo, cuerpo);
    }

    /**
     * @return a chapter document with no readable text at all (used to
     *         assert that empty sections are skipped)
     */
    public static String paginaVacia() {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <html xmlns="http://www.w3.org/1999/xhtml">
                <head><title>x</title></head>
                <body><div class="portada"></div></body>
                </html>
                """;
    }

    private static void entrada(ZipOutputStream zip, String ruta, String contenido)
            throws IOException {
        zip.putNextEntry(new ZipEntry(ruta));
        OutputStream bytes = zip;
        bytes.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
