package pe.edu.utp.libreriadigital.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javafx.application.Application;

/**
 * Phase 1 smoke tests: entry point, required resources and package layout.
 */
class MainAppTest {

    private static final String[] STRUCTURAL_PACKAGES = {
        "model", "repository", "service", "security",
        "persistence", "util", "exception"
    };

    @Test
    @DisplayName("MainApp is a JavaFX Application with a launchable main method")
    void mainAppIsJavaFxApplication() throws Exception {
        assertTrue(Application.class.isAssignableFrom(MainApp.class));
        assertNotNull(MainApp.class.getMethod("main", String[].class));
    }

    @Test
    @DisplayName("Application title is not blank")
    void appTitleIsNotBlank() {
        assertFalse(MainApp.APP_TITLE.isBlank());
    }

    @Test
    @DisplayName("Default viewport is 600 x 1000 (decision del usuario)")
    void viewportPorDefecto600Por1000() {
        assertEquals(600, MainApp.ANCHO_VENTANA);
        assertEquals(1000, MainApp.ALTO_VENTANA);
    }

    @Test
    @DisplayName("Login, main shell and library FXML plus global stylesheet are packaged")
    void viewResourcesExist() {
        assertNotNull(MainApp.class.getResource("/pe/edu/utp/libreriadigital/view/login-view.fxml"));
        assertNotNull(MainApp.class.getResource("/pe/edu/utp/libreriadigital/view/main-view.fxml"));
        assertNotNull(MainApp.class.getResource("/pe/edu/utp/libreriadigital/view/biblioteca-view.fxml"));
        assertNotNull(MainApp.class.getResource("/styles/app.css"));
    }

    @Test
    @DisplayName("Required architecture packages from AGENTS.md exist")
    void architecturePackagesExist() throws ClassNotFoundException {
        String base = "pe.edu.utp.libreriadigital.";
        for (String pkg : STRUCTURAL_PACKAGES) {
            Class.forName(base + pkg + ".package-info");
        }
        Class.forName(base + "controller.LoginController");
    }
}
