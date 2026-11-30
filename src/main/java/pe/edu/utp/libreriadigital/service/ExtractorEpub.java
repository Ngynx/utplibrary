package pe.edu.utp.libreriadigital.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import pe.edu.utp.libreriadigital.model.SeccionEpub;

/**
 * Reads an EPUB with JDK-only tools: {@code java.util.zip} for the archive,
 * DOM for {@code container.xml} and the OPF manifest, and regex tag
 * stripping for the chapter XHTML. No external dependency is introduced
 * (project rule), and chapter order follows the OPF spine (DESIGN §6).
 */
public final class ExtractorEpub {

    private static final Pattern ENCABEZADO = Pattern
            .compile("(?is)<h[1-3][^>]*>(.*?)</h[1-3]>");
    private static final Pattern ETIQUETA = Pattern.compile("<[^>]+>");
    private static final Pattern ENTIDAD_NUMERICA = Pattern
            .compile("&#(\\d+);");
    private static final Pattern ENTIDAD_HEXADECIMAL = Pattern
            .compile("&#x([0-9a-fA-F]+);");

    private ExtractorEpub() {
    }

    /**
     * Extracts every readable section of the EPUB in spine order.
     *
     * @param archivo path to the {@code .epub} file
     * @return the sections with text, in reading order; never empty when
     *         the file is a valid EPUB with at least one readable chapter
     * @throws IOException when the file is not a readable EPUB or its
     *                     {@code container.xml}/OPF cannot be parsed
     */
    public static List<SeccionEpub> extraer(Path archivo) throws IOException {
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            String opfRuta = rutaDelManifiesto(zip);
            Document opf = parsear(zip, opfRuta);
            String baseOpf = baseDe(opfRuta);

            List<SeccionEpub> secciones = new ArrayList<>();
            int numero = 0;
            for (String href : rutasDelSpine(opf)) {
                numero++;
                ZipEntry entrada = zip.getEntry(resolver(baseOpf, href));
                if (entrada == null) {
                    continue;
                }
                String html = leer(zip, entrada);
                String texto = limpiarHtml(html);
                if (texto.isBlank()) {
                    continue;
                }
                String titulo = encabezadoDe(html);
                secciones.add(new SeccionEpub(
                        titulo != null ? titulo : "Sección " + numero, texto));
            }
            return List.copyOf(secciones);
        }
    }

    /** @return the OPF package path declared in {@code META-INF/container.xml} */
    private static String rutaDelManifiesto(ZipFile zip) throws IOException {
        ZipEntry contenedor = zip.getEntry("META-INF/container.xml");
        if (contenedor == null) {
            throw new IOException("El archivo no contiene META-INF/container.xml.");
        }
        Document documento = parsearDocumento(leer(zip, contenedor));
        NodeList raices = documento.getElementsByTagName("rootfile");
        if (raices.getLength() == 0) {
            throw new IOException("container.xml no declara ningún rootfile.");
        }
        String ruta = ((Element) raices.item(0)).getAttribute("full-path");
        if (ruta.isBlank()) {
            throw new IOException("container.xml declara un rootfile vacío.");
        }
        return ruta;
    }

    private static Document parsear(ZipFile zip, String ruta) throws IOException {
        ZipEntry entrada = zip.getEntry(ruta);
        if (entrada == null) {
            throw new IOException("No se encuentra el manifiesto: " + ruta);
        }
        return parsearDocumento(leer(zip, entrada));
    }

    private static Document parsearDocumento(String xml) throws IOException {
        try {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new java.io.ByteArrayInputStream(
                            xml.getBytes(StandardCharsets.UTF_8)));
        } catch (SAXException | javax.xml.parsers.ParserConfigurationException fallo) {
            throw new IOException(
                    "No se pudo interpretar el XML del EPUB: " + fallo.getMessage(),
                    fallo);
        }
    }

    /** @return chapter hrefs in spine order (each relative to the OPF) */
    private static List<String> rutasDelSpine(Document opf) {
        List<String> rutas = new ArrayList<>();
        NodeList itemrefs = opf.getElementsByTagName("itemref");
        for (int i = 0; i < itemrefs.getLength(); i++) {
            String idref = ((Element) itemrefs.item(i)).getAttribute("idref");
            NodeList items = opf.getElementsByTagName("item");
            for (int j = 0; j < items.getLength(); j++) {
                Element item = (Element) items.item(j);
                if (idref.equals(item.getAttribute("id"))) {
                    String href = item.getAttribute("href");
                    if (!href.isBlank()) {
                        rutas.add(href);
                    }
                }
            }
        }
        return rutas;
    }

    /** @return the directory that contains the OPF, "" when it sits at the root */
    private static String baseDe(String opfRuta) {
        int corte = opfRuta.lastIndexOf('/');
        return corte < 0 ? "" : opfRuta.substring(0, corte);
    }

    /** Resolves an href relative to the OPF directory, normalising {@code ../}. */
    private static String resolver(String baseOpf, String href) {
        String sinFragmento = href.split("#", 2)[0];
        if (sinFragmento.startsWith("/")) {
            return sinFragmento.substring(1);
        }
        Path base = baseOpf.isEmpty() ? Path.of("") : Path.of(baseOpf);
        return base.resolve(sinFragmento).normalize().toString()
                .replace('\\', '/');
    }

    private static String leer(ZipFile zip, ZipEntry entrada) throws IOException {
        try (var flujo = zip.getInputStream(entrada)) {
            return new String(flujo.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** @return the first h1–h3 text of the chapter, or {@code null} */
    private static String encabezadoDe(String html) {
        Matcher buscador = ENCABEZADO.matcher(html);
        if (buscador.find()) {
            String titulo = limpiarHtml(buscador.group(1)).trim();
            if (!titulo.isEmpty()) {
                return titulo;
            }
        }
        return null;
    }

    /**
     * Converts chapter XHTML into plain reading text: scripts and styles are
     * dropped, block tags become line breaks, remaining tags are stripped
     * and entities are decoded (numeric first, {@code &amp;} last so a
     * literal {@code &amp;amp;} decodes in exactly one pass).
     */
    static String limpiarHtml(String html) {
        String texto = html.replaceAll("(?is)<head[^>]*>.*?</head>", " ");
        texto = texto.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
        texto = texto.replaceAll(
                "(?i)<(?:br\\s*/?|/p|/div|/h[1-6]|/li|/tr|/td|/th)[^>]*>", "\n");
        texto = ETIQUETA.matcher(texto).replaceAll(" ");
        texto = ENTIDAD_NUMERICA.matcher(texto)
                .replaceAll(m -> String.valueOf(
                        (char) Integer.parseInt(m.group(1))));
        texto = ENTIDAD_HEXADECIMAL.matcher(texto)
                .replaceAll(m -> String.valueOf(
                        (char) Integer.parseInt(m.group(1), 16)));
        texto = texto.replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&apos;", "'")
                .replace("&nbsp;", " ").replace("&mdash;", "—")
                .replace("&ndash;", "–");
        texto = texto.replace("&amp;", "&");
        texto = texto.replaceAll("[ \\t\\f]+", " ");
        texto = texto.replaceAll(" *\\n *", "\n").trim();
        return texto;
    }
}
