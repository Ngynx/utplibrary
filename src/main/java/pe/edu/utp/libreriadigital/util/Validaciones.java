package pe.edu.utp.libreriadigital.util;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;

/**
 * Centralized validation rules required by the project specification.
 *
 * <ul>
 *   <li>DNI: exactly 8 digits.</li>
 *   <li>Phone: exactly 9 digits.</li>
 *   <li>Password: at least 8 characters.</li>
 * </ul>
 *
 * <p>Boolean methods are for querying; {@code exigir*} methods fail fast by
 * throwing {@link DatoInvalidoException} with a user-facing Spanish message.</p>
 */
public final class Validaciones {

    private static final String PATRON_DNI = "\\d{8}";
    private static final String PATRON_TELEFONO = "\\d{9}";
    public static final int LONGITUD_MINIMA_CONTRASENA = 8;

    private Validaciones() {
    }

    public static boolean esDniValido(String dni) {
        return dni != null && dni.matches(PATRON_DNI);
    }

    public static boolean esTelefonoValido(String telefono) {
        return telefono != null && telefono.matches(PATRON_TELEFONO);
    }

    public static boolean esContrasenaValida(String contrasena) {
        return contrasena != null && contrasena.length() >= LONGITUD_MINIMA_CONTRASENA;
    }

    public static void exigirDni(String dni) {
        if (!esDniValido(dni)) {
            throw new DatoInvalidoException("El DNI debe tener exactamente 8 dígitos.");
        }
    }

    public static void exigirTelefono(String telefono) {
        if (!esTelefonoValido(telefono)) {
            throw new DatoInvalidoException("El teléfono debe tener exactamente 9 dígitos.");
        }
    }

    public static void exigirContrasena(String contrasena) {
        if (!esContrasenaValida(contrasena)) {
            throw new DatoInvalidoException(
                    "La contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres.");
        }
    }

    public static void exigirTextoNoVacio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatoInvalidoException("El campo " + campo + " no puede estar vacío.");
        }
    }
}
