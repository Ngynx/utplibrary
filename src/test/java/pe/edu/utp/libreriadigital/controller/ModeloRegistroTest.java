package pe.edu.utp.libreriadigital.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.libreriadigital.exception.DatoInvalidoException;
import pe.edu.utp.libreriadigital.model.RolUsuario;

/**
 * Phase 6 rule: the registration form only offers the role selector while the
 * user store is empty, so the first account becomes the administrator and no
 * later registration can escalate privileges (decision L2).
 */
class ModeloRegistroTest {

    @Test
    @DisplayName("The role selector is visible only while there are no users")
    void selectorVisibleSoloSinUsuarios() {
        assertTrue(ModeloRegistro.rolVisible(0));
        assertFalse(ModeloRegistro.rolVisible(1));
        assertFalse(ModeloRegistro.rolVisible(42));
    }

    @Test
    @DisplayName("A hidden selector always registers CLIENTE, even with an administrator selection")
    void selectorOcultoSiempreCliente() {
        assertEquals(RolUsuario.CLIENTE,
                ModeloRegistro.rolAlRegistrar(false, "ADMINISTRADOR"));
    }

    @Test
    @DisplayName("A visible selector accepts the chosen role")
    void selectorVisibleEligeRol() {
        assertEquals(RolUsuario.ADMINISTRADOR,
                ModeloRegistro.rolAlRegistrar(true, "ADMINISTRADOR"));
        assertEquals(RolUsuario.CLIENTE,
                ModeloRegistro.rolAlRegistrar(true, "CLIENTE"));
    }

    @Test
    @DisplayName("Blank selection falls back to CLIENTE")
    void seleccionVaciaEsCliente() {
        assertEquals(RolUsuario.CLIENTE, ModeloRegistro.rolAlRegistrar(true, null));
        assertEquals(RolUsuario.CLIENTE, ModeloRegistro.rolAlRegistrar(true, "   "));
    }

    @Test
    @DisplayName("An unknown role is rejected")
    void rolDesconocidoEsRechazado() {
        assertThrows(DatoInvalidoException.class,
                () -> ModeloRegistro.rolAlRegistrar(true, "SUPERVISOR"));
    }
}
