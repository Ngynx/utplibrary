package pe.edu.utp.libreriadigital.service;

import pe.edu.utp.libreriadigital.exception.AutenticacionException;
import pe.edu.utp.libreriadigital.exception.AutorizacionException;
import pe.edu.utp.libreriadigital.model.RolUsuario;
import pe.edu.utp.libreriadigital.model.Usuario;

/**
 * Shared authorization rules used by every service, so authentication and
 * role checks exist in exactly one place.
 */
public final class ReglasAcceso {

    private ReglasAcceso() {
    }

    /** @throws AutenticacionException when no user is authenticated */
    public static void exigirAutenticado(Usuario solicitante) throws AutenticacionException {
        if (solicitante == null) {
            throw new AutenticacionException("Debe iniciar sesión para realizar esta operación.");
        }
    }

    /**
     * Requires the administrator role.
     *
     * @throws AutenticacionException   when no user is authenticated
     * @throws AutorizacionException    when the user is not an administrator
     */
    public static void exigirAdministrador(Usuario solicitante)
            throws AutenticacionException, AutorizacionException {
        exigirAutenticado(solicitante);
        if (solicitante.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new AutorizacionException("Esta operación requiere rol de administrador.");
        }
    }

    /**
     * Requires ownership of the entity or the administrator role.
     *
     * @throws AutenticacionException   when no user is authenticated
     * @throws AutorizacionException    when the user neither owns the entity
     *                                  nor is an administrator
     */
    public static void exigirPropietarioOAdministrador(Usuario solicitante, String idPropietario)
            throws AutenticacionException, AutorizacionException {
        exigirAutenticado(solicitante);
        boolean esPropietario = solicitante.getId().equals(idPropietario);
        boolean esAdministrador = solicitante.getRol() == RolUsuario.ADMINISTRADOR;
        if (!esPropietario && !esAdministrador) {
            throw new AutorizacionException("No tiene permiso sobre este recurso.");
        }
    }
}
