package ui.fx;

import app.AppContext;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import model.Student;

import java.util.Optional;

/**
 * Controller for student_lookup.fxml.
 *
 * <p>Calls {@link app.AppContext#getStudentQueryService()} to look up a student
 * by ID and populates the result card, or shows a friendly error message.
 * DB work is done on a background thread to keep the UI responsive.
 */
public class StudentLookupController {

    // ── FXML injections ──────────────────────────────────────────────────────

    @FXML private TextField tfStudentId;

    @FXML private VBox  resultCard;
    @FXML private Label lblStudentId;
    @FXML private Label lblName;
    @FXML private Label lblDept;
    @FXML private Label lblCredits;

    @FXML private Label lblError;

    // ── Search handler ────────────────────────────────────────────────────────

    @FXML
    private void onSearch() {
        String id = tfStudentId.getText().trim().toUpperCase();
        if (id.isEmpty()) {
            showError("Please enter a Student ID.");
            return;
        }

        hideAll();

        // Background Task so the UI thread never blocks.
        Task<Optional<Student>> task = new Task<>() {
            @Override
            protected Optional<Student> call() throws Exception {
                return AppContext.getInstance()
                                 .getStudentQueryService()
                                 .findById(id);
            }
        };

        task.setOnSucceeded(e -> {
            Optional<Student> result = task.getValue();
            if (result.isPresent()) {
                populateCard(result.get());
            } else {
                showError("No student found with ID: " + id);
            }
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            showError("Database error: " + friendlyMessage(ex));
        });

        new Thread(task, "db-student-lookup").start();
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private void populateCard(Student s) {
        lblStudentId.setText(s.getStudentId());
        lblName     .setText(s.getName());
        lblDept     .setText(s.getDeptId());
        lblCredits  .setText(s.getTotCred() != null
                             ? s.getTotCred() + " credits" : "—");

        resultCard.setVisible(true);
        resultCard.setManaged(true);
    }

    private void showError(String msg) {
        Platform.runLater(() -> {
            lblError.setText(msg);
            lblError.setVisible(true);
            lblError.setManaged(true);
        });
    }

    private void hideAll() {
        resultCard.setVisible(false);
        resultCard.setManaged(false);
        lblError.setVisible(false);
        lblError.setManaged(false);
    }

    /** Extracts a clean single-line message from any throwable. */
    private String friendlyMessage(Throwable t) {
        if (t == null) return "Unknown error.";
        String msg = t.getMessage();
        if (msg == null) return t.getClass().getSimpleName();
        String first = msg.trim().lines().findFirst().orElse(msg);
        return first.replaceFirst("ORA-\\d+:\\s*", "");
    }
}
