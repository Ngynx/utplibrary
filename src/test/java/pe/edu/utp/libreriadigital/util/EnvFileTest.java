package pe.edu.utp.libreriadigital.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * T7 (fase 11, S1): local {@code .env} fallback for the Europeana API key —
 * parsing rules and the never-fail contract (missing or unreadable file is
 * just {@code null}).
 */
class EnvFileTest {

    private static final String CLAVE = "EUROPEANA_API_KEY";

    @TempDir
    Path directorio;

    private Path escribir(String contenido) throws IOException {
        Path archivo = directorio.resolve(".env");
        Files.writeString(archivo, contenido, StandardCharsets.UTF_8);
        return archivo;
    }

    @Test
    @DisplayName("export EUROPEANA_API_KEY=valor is read")
    void leeElValorConExport() throws Exception {
        Path archivo = escribir("export EUROPEANA_API_KEY=abc123\n");

        assertEquals("abc123", EnvFile.leer(archivo, CLAVE));
    }

    @Test
    @DisplayName("EUROPEANA_API_KEY=valor without export is read")
    void leeElValorSinExport() throws Exception {
        Path archivo = escribir("EUROPEANA_API_KEY=abc123\n");

        assertEquals("abc123", EnvFile.leer(archivo, CLAVE));
    }

    @Test
    @DisplayName("surrounding double or single quotes are stripped")
    void quitaLasComillasDeLosExtremos() throws Exception {
        assertEquals("clave-con-comillas",
                EnvFile.leer(escribir(CLAVE + "=\"clave-con-comillas\"\n"), CLAVE));
        assertEquals("clave-con-comillas",
                EnvFile.leer(escribir(CLAVE + "='clave-con-comillas'\n"), CLAVE));
    }

    @Test
    @DisplayName("comments and blank lines are skipped")
    void ignoraComentariosYNumerosDeLineaEnBlanco() throws Exception {
        Path archivo = escribir("""
                # clave de Europeana

                    # otro comentario

                EUROPEANA_API_KEY=valor-real
                """);

        assertEquals("valor-real", EnvFile.leer(archivo, CLAVE));
    }

    @Test
    @DisplayName("other variables are never returned for this key")
    void ignoraLasOtrasVariables() throws Exception {
        Path archivo = escribir("OTRA_CLAVE=1\nEUROPEANA_API_KEY=valor\n");

        assertNull(EnvFile.leer(archivo, "OTRA_CLAVE_DISTINTA"));
    }

    @Test
    @DisplayName("a missing file yields null")
    void archivoInexistenteDevuelveNull() {
        assertNull(EnvFile.leer(directorio.resolve("no-existe.env"), CLAVE));
    }

    @Test
    @DisplayName("an empty value yields null")
    void valorVacioDevuelveNull() throws Exception {
        assertNull(EnvFile.leer(escribir(CLAVE + "=\n"), CLAVE));
    }

    @Test
    @DisplayName("only the first '=' splits name and value")
    void conservaLosIgualdadesDelValor() throws Exception {
        assertEquals("abc=def", EnvFile.leer(escribir(CLAVE + "=abc=def\n"), CLAVE));
    }

    @Test
    @DisplayName("spaces around name and value are trimmed")
    void recortaLosEspaciosDeAlrededor() throws Exception {
        assertEquals("con espacios",
                EnvFile.leer(escribir("  EUROPEANA_API_KEY  =  con espacios  \n"), CLAVE));
    }
}
