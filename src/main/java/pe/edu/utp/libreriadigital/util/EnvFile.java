package pe.edu.utp.libreriadigital.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Minimal reader for a local {@code .env} file: one {@code NAME=value} (or
 * {@code export NAME=value}) pair per line, full-line {@code #} comments,
 * optional surrounding quotes and blank lines. Fallback source for
 * {@code EUROPEANA_API_KEY} when the variable is absent from the process
 * environment (fase 11, S1): the application never parses this file for
 * anything else, and the file itself stays untracked.
 *
 * <p>No dependencies and no failure modes: a missing or unreadable file
 * simply yields {@code null}, and file content never reaches exception
 * messages or logs.</p>
 */
public final class EnvFile {

    private EnvFile() {
    }

    /**
     * Reads {@code variable} from {@code file}; {@code null} if the file
     * does not exist, cannot be read, or the variable is absent or blank.
     */
    public static String leer(Path file, String variable) {
        if (file == null || variable == null || variable.isBlank()
                || !Files.isRegularFile(file)) {
            return null;
        }
        try (BufferedReader lector = Files.newBufferedReader(file,
                StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                String limpia = linea.strip();
                if (limpia.isEmpty() || limpia.startsWith("#")) {
                    continue;
                }
                if (limpia.startsWith("export ")) {
                    limpia = limpia.substring("export ".length()).strip();
                }
                int igual = limpia.indexOf('=');
                if (igual < 0) {
                    continue;
                }
                String nombre = limpia.substring(0, igual).strip();
                if (!nombre.equals(variable)) {
                    continue;
                }
                String valor = quitarComillas(
                        limpia.substring(igual + 1).strip());
                return valor.isEmpty() ? null : valor;
            }
            return null;
        } catch (IOException fallo) {
            // Unreadable file behaves exactly like a missing key: the
            // caller shows the standard "missing key" message, and file
            // content never leaks into any message.
            return null;
        }
    }

    private static String quitarComillas(String valor) {
        if (valor.length() >= 2) {
            char primero = valor.charAt(0);
            char ultimo = valor.charAt(valor.length() - 1);
            if ((primero == '"' && ultimo == '"')
                    || (primero == '\'' && ultimo == '\'')) {
                return valor.substring(1, valor.length() - 1).strip();
            }
        }
        return valor;
    }
}
