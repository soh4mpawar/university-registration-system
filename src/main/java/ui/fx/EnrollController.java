package ui.fx;

import app.AppContext;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import service.RegistrationService.EnrollmentRequest;

import java.util.List;

/**
 * Controller for enroll.fxml.
 *
 * <p>Builds a single-item {@link EnrollmentRequest} and delegates to
 * {@link service.RegistrationService#enrollStudentInCourses}, which wraps
 * the call in an atomic transaction.  The prerequisite DB trigger fires
 * automatically; any ORA-20001 error is surfaced as a friendly message.
 */
public class EnrollController {

    // ── FXML injections ──────────────────────────────────────────────────────

    @FXML private TextField         tfStudentId;
    @FXML private TextField         tfCourseId;
    @FXML private TextField         tfSecId;
    @FXML private ComboBox<String>  cbSemester;
    @FXML private TextField         tfYear;
    @FXML private Label             lblResult;

    // ── Initialisation ────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        cbSemester.getItems().setAll("Fall", "Spring", "Summer", "Winter");
        cbSemester.getSelectionModel().selectFirst();
        hideResult();
    }

    // ── Enroll handler ────────────────────────────────────────────────────────

    @FXML
    private void onEnroll() {
        // ── Validate inputs ──────────────────────────────────────────────────
        String studentId = tfStudentId.getText().trim().toUpperCase();
        String courseId  = tfCourseId .getText().trim().toUpperCase();
        String secId     = tfSecId    .getText().trim();
        String semester  = cbSemester .getValue();

        if (studentId.isEmpty() || courseId.isEmpty() || secId.isEmpty()) {
            showResult("Please fill in Student ID, Course ID, and Section ID.", false);
            return;
        }

        int year;
        try {
            year = Integer.parseInt(tfYear.getText().trim());
        } catch (NumberFormatException e) {
            showResult("Year must be a four-digit number (e.g. 2025).", false);
            return;
        }

        // ── Background Task ──────────────────────────────────────────────────
        EnrollmentRequest request = new EnrollmentRequest(courseId, secId, semester, year);

        Task<List<String>> task = new Task<>() {
            @Override
            protected List<String> call() throws Exception {
                return AppContext.getInstance()
                                 .getRegistrationService()
                                 .enrollStudentInCourses(studentId, List.of(request));
            }
        };

        task.setOnSucceeded(e -> {
            List<String> msgs = task.getValue();
            String combined = String.join("\n", msgs);
            boolean success = msgs.stream().allMatch(m -> m.startsWith("SUCCESS"));
            showResult(combined, success);
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            showResult("Database error: " + friendlyMessage(ex), false);
        });

        new Thread(task, "db-enroll").start();
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private void showResult(String message, boolean success) {
        Platform.runLater(() -> {
            lblResult.setText(message);
            lblResult.getStyleClass().removeAll("result-success", "result-error");
            lblResult.getStyleClass().add(success ? "result-success" : "result-error");
            lblResult.setVisible(true);
            lblResult.setManaged(true);
        });
    }

    private void hideResult() {
        lblResult.setVisible(false);
        lblResult.setManaged(false);
    }

    private String friendlyMessage(Throwable t) {
        if (t == null) return "Unknown error.";
        String msg = t.getMessage();
        if (msg == null) return t.getClass().getSimpleName();
        return msg.trim().lines().findFirst().orElse(msg)
                   .replaceFirst("ORA-\\d+:\\s*", "");
    }
}
