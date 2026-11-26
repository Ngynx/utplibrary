package pe.edu.utp.libreriadigital.controller;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.RolUsuario;

/**
 * Registration rules for the login screen (presentation logic, no JavaFX).
 *
 * <p>Decision L2: the role selector is only visible while the user store is
 * empty, so the first account becomes the administrator and later
 * registrations can never escalate privileges.</p>
 */
public final class ModeloRegistro {

    private ModeloRegistro() {
    }

    /** @return {@code true} only while no account exists yet */
    public static boolean rolVisible(long usuariosExistentes) {
        return usuariosExistentes <= 0;
    }

    /**
     * Resolves the role to register.
     *
     * @param rolVisible whether the selector was shown to the user
     * @param seleccion  the selected value, or {@code null} when hidden
     * @return the chosen role, or {@link RolUsuario#CLIENTE} on a blank
     *         selection or when the selector is hidden
     * @throws DatoInvalidoException when the selection is not a known role
     */
    public static RolUsuario rolAlRegistrar(boolean rolVisible, String seleccion) {
        if (!rolVisible || seleccion == null || seleccion.isBlank()) {
            return RolUsuario.CLIENTE;
        }
        try {
            return RolUsuario.valueOf(seleccion.trim().toUpperCase());
        } catch (IllegalArgumentException desconocido) {
            throw new DatoInvalidoException("Rol desconocido: " + seleccion);
        }
    }
}
