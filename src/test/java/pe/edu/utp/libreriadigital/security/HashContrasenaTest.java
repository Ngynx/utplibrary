package pe.edu.utp.libreriadigital.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

class HashContrasenaTest {

    private static final String CONTRASENA = "muysecreta1";

    @Test
    @DisplayName("El hash usa el formato PBKDF2 con prefijo, iteraciones, sal y digest")
    void formatoDelHash() {
        String hash = HashContrasena.generarHash(CONTRASENA);

        assertFalse(hash.contains(CONTRASENA));

        String[] partes = hash.split("\\$");
        assertEquals(4, partes.length);
        assertEquals("pbkdf2-sha256", partes[0]);
        assertEquals(HashContrasena.ITERACIONES, Integer.parseInt(partes[1]));
        assertFalse(partes[2].isEmpty());
        assertFalse(partes[3].isEmpty());
    }

    @Test
    @DisplayName("Verifica la contraseña correcta y rechaza las demás")
    void verificaContrasenas() {
        String hash = HashContrasena.generarHash(CONTRASENA);

        assertTrue(HashContrasena.verificar(CONTRASENA, hash));
        assertFalse(HashContrasena.verificar("otraclavesegura", hash));
        assertFalse(HashContrasena.verificar("muysecreta2", hash));
        assertFalse(HashContrasena.verificar("1234567", hash));
    }

    @Test
    @DisplayName("Dos generaciones de la misma contraseña producen sal distinta")
    void salAleatoriaCadaVez() {
        assertNotEquals(HashContrasena.generarHash(CONTRASENA),
                HashContrasena.generarHash(CONTRASENA));
    }

    @Test
    @DisplayName("No genera hashes de contraseñas con menos de 8 caracteres")
    void rechazaContrasenaCorta() {
        assertThrows(DatoInvalidoException.class, () -> HashContrasena.generarHash("1234567"));
        assertThrows(DatoInvalidoException.class, () -> HashContrasena.generarHash(null));
    }

    @Test
    @DisplayName("Un hash almacenado con formato inválido es un error de datos")
    void hashMalformado() {
        assertThrows(DatoInvalidoException.class, () -> HashContrasena.verificar(CONTRASENA, "basura"));
        assertThrows(DatoInvalidoException.class, () -> HashContrasena.verificar(CONTRASENA, "a$b$c$d$e"));
        assertThrows(DatoInvalidoException.class, () -> HashContrasena.verificar(CONTRASENA, "sha1$1$xx$yy"));
    }

    @Test
    @DisplayName("Valores nulos se rechazan sin excepción al verificar")
    void nulos() {
        String hash = HashContrasena.generarHash(CONTRASENA);

        assertFalse(HashContrasena.verificar(null, hash));
        assertFalse(HashContrasena.verificar(CONTRASENA, null));
        assertFalse(HashContrasena.verificar(CONTRASENA, "   "));
    }

    @Test
    @DisplayName("Iteraciones no positivas o sal vacía en el hash son error de datos")
    void iteracionesYSalInvalidas() {
        String salValida = java.util.Base64.getEncoder().encodeToString(new byte[16]);
        String digesto = java.util.Base64.getEncoder().encodeToString(new byte[32]);

        String iteracionesCero = "pbkdf2-sha256$0$" + salValida + "$" + digesto;
        String iteracionesNegativas = "pbkdf2-sha256$-1$" + salValida + "$" + digesto;
        String salVacia = "pbkdf2-sha256$100000$$" + digesto;

        assertThrows(DatoInvalidoException.class,
                () -> HashContrasena.verificar(CONTRASENA, iteracionesCero));
        assertThrows(DatoInvalidoException.class,
                () -> HashContrasena.verificar(CONTRASENA, iteracionesNegativas));
        assertThrows(DatoInvalidoException.class,
                () -> HashContrasena.verificar(CONTRASENA, salVacia));
    }
}
