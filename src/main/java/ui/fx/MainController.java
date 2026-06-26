package ui.fx;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller for the main shell (main.fxml).
 *
 * <p>Manages the sidebar navigation and swaps child views in and out of
 * the central {@code StackPane}.  Each sub-view is loaded once and cached.
 */
public class MainController {

    // ── FXML injections ──────────────────────────────────────────────────────

    @FXML private StackPane contentArea;
    @FXML private Label     statusLabel;

    @FXML private Button btnLookup;
    @FXML private Button btnEnroll;
    @FXML private Button btnGrade;
    @FXML private Button btnTranscript;

    // ── View cache ───────────────────────────────────────────────────────────

    /** Lazily-loaded map of view name → root Node. */
    private final Map<String, Node> viewCache = new HashMap<>();
    private Button activeButton;

    // ── Initialisation ───────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        // Show the student-lookup view on startup.
        showStudentLookup();
    }

    // ── Navigation handlers (bound from FXML onAction) ───────────────────────

    @FXML public void showStudentLookup() { switchView("student_lookup", btnLookup); }
    @FXML public void showEnroll()        { switchView("enroll",         btnEnroll); }
    @FXML public void showGrade()         { switchView("grade",          btnGrade);  }
    @FXML public void showTranscript()    { switchView("transcript",     btnTranscript); }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Swaps the content area to the named view, loading it the first time.
     *
     * @param viewName  base name of the FXML file (without {@code .fxml})
     * @param navButton the sidebar button that triggered this switch
     */
    private void switchView(String viewName, Button navButton) {
        Node view = viewCache.computeIfAbsent(viewName, this::loadView);
        if (view == null) return;

        contentArea.getChildren().setAll(view);

        // Update active-button style class.
        if (activeButton != null) {
            activeButton.getStyleClass().remove("active");
        }
        navButton.getStyleClass().add("active");
        activeButton = navButton;
    }

    /**
     * Loads an FXML file from {@code /fxml/<name>.fxml}.
     * Returns {@code null} and updates the status bar on failure.
     */
    private Node loadView(String name) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/" + name + ".fxml"));
            return loader.load();
        } catch (IOException e) {
            setStatus("Failed to load view: " + name + " — " + e.getMessage());
            return null;
        }
    }

    // ── Public API for child controllers ────────────────────────────────────

    /** Updates the bottom status bar message. */
    public void setStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }
}
