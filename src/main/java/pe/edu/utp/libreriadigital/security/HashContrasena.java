package pe.edu.utp.libreriadigital.security;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.util.Validaciones;

/**
 * Password hashing with PBKDF2WithHmacSHA256 and a random salt per password.
 *
 * <p>Stored format: {@code pbkdf2-sha256$iteraciones$sal$digesto} where sal
 * and digesto are Base64. Iterations are part of the stored value, so the
 * cost can be raised later without breaking existing hashes.</p>
 */
public final class HashContrasena {

    /** PBKDF2 iterations baked into every generated hash. */
    public static final int ITERACIONES = 100_000;

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final String PREFIJO = "pbkdf2-sha256";
    private static final int TAMANO_SAL_BYTES = 16;
    private static final int LARGO_DIGESTO_BITS = 256;

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private HashContrasena() {
    }

    /**
     * @throws DatoInvalidoException when the password has fewer than 8
     *         characters (never hashes weak input)
     */
    public static String generarHash(String contrasena) {
        Validaciones.exigirContrasena(contrasena);

        byte[] sal = new byte[TAMANO_SAL_BYTES];
        ALEATORIO.nextBytes(sal);
        byte[] digesto = calcular(contrasena, sal, ITERACIONES);

        return PREFIJO + "$" + ITERACIONES
                + "$" + Base64.getEncoder().encodeToString(sal)
                + "$" + Base64.getEncoder().encodeToString(digesto);
    }

    /**
     * Constant-time verification of a password against a stored hash.
     *
     * @return {@code false} for null or blank inputs; never for a malformed
     *         stored value, which is reported as {@link DatoInvalidoException}
     */
    public static boolean verificar(String contrasena, String hashAlmacenado) {
        if (contrasena == null || hashAlmacenado == null || hashAlmacenado.isBlank()) {
            return false;
        }

        String[] partes = hashAlmacenado.split("\\$");
        if (partes.length != 4 || !PREFIJO.equals(partes[0])) {
            throw new DatoInvalidoException("Formato de hash de contraseña inválido.");
        }

        int iteraciones;
        try {
            iteraciones = Integer.parseInt(partes[1]);
        } catch (NumberFormatException e) {
            throw new DatoInvalidoException("Formato de hash de contraseña inválido.", e);
        }
        if (iteraciones < 1) {
            throw new DatoInvalidoException(
                    "Formato de hash de contraseña inválido: iteraciones no positivas.");
        }

        byte[] sal;
        byte[] digestoAlmacenado;
        try {
            sal = Base64.getDecoder().decode(partes[2]);
            digestoAlmacenado = Base64.getDecoder().decode(partes[3]);
        } catch (IllegalArgumentException e) {
            throw new DatoInvalidoException("Formato de hash de contraseña inválido.", e);
        }
        if (sal.length == 0 || digestoAlmacenado.length == 0) {
            throw new DatoInvalidoException("Formato de hash de contraseña inválido: sal o digesto vacíos.");
        }

        byte[] digestoCalculado = calcular(contrasena, sal, iteraciones);
        return MessageDigest.isEqual(digestoCalculado, digestoAlmacenado);
    }

    private static byte[] calcular(String contrasena, byte[] sal, int iteraciones) {
        try {
            PBEKeySpec especificacion =
                    new PBEKeySpec(contrasena.toCharArray(), sal, iteraciones, LARGO_DIGESTO_BITS);
            SecretKeyFactory fabrica = SecretKeyFactory.getInstance(ALGORITMO);
            return fabrica.generateSecret(especificacion).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña.", e);
        }
    }
}
