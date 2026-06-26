package ui.fx;

import app.AppContext;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * Controller for grade.fxml.
 *
 * <p>Calls {@link service.GradeService#submitGrade} which validates the grade
 * value, executes the UPDATE, commits, and returns a "SUCCESS:…" / "ERROR:…"
 * string.  The {@code update_student_credits} trigger fires automatically on
 * the database side within the same transaction.
 */
public class GradeController {

    // ── Valid grade values (mirrors GradeService.VALID_GRADES) ───────────────
    private static final String[] GRADES = {
            "A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F", "W"
    };

    // ── FXML injections ──────────────────────────────────────────────────────

    @FXML private TextField        tfStudentId;
    @FXML private TextField        tfCourseId;
    @FXML private TextField        tfSecId;
    @FXML private ComboBox<String> cbSemester;
    @FXML private TextField        tfYear;
    @FXML private ComboBox<String> cbGrade;
    @FXML private Label            lblResult;

    // ── Initialisation ────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        cbSemester.getItems().setAll("Fall", "Spring", "Summer", "Winter");
        cbSemester.getSelectionModel().selectFirst();

        cbGrade.getItems().setAll(GRADES);
        cbGrade.getSelectionModel().selectFirst();

        hideResult();
    }

    // ── Submit handler ────────────────────────────────────────────────────────

    @FXML
    private void onSubmit() {
        // ── Validate inputs ──────────────────────────────────────────────────
        String studentId = tfStudentId.getText().trim().toUpperCase();
        String courseId  = tfCourseId .getText().trim().toUpperCase();
        String secId     = tfSecId    .getText().trim();
        String semester  = cbSemester .getValue();
        String grade     = cbGrade    .getValue();

        if (studentId.isEmpty() || courseId.isEmpty() || secId.isEmpty()) {
            showResult("Please fill in Student ID, Course ID, and Section ID.", false);
            return;
        }
        if (grade == null || grade.isEmpty()) {
            showResult("Please select a grade.", false);
            return;
        }

        int year;
        try {
            year = Integer.parseInt(tfYear.getText().trim());
        } catch (NumberFormatException e) {
            showResult("Year must be a four-digit number (e.g. 2025).", false);
            return;
        }

        // Capture for lambda.
        final int finalYear = year;

        // ── Background Task ──────────────────────────────────────────────────
        Task<String> task = new Task<>() {
            @Override
            protected String call() {
                // GradeService.submitGrade() does NOT throw — it catches internally
                // and returns "ERROR:…" on failure.
                return AppContext.getInstance()
                                 .getGradeService()
                                 .submitGrade(studentId, courseId, secId,
                                              semester, finalYear, grade);
            }
        };

        task.setOnSucceeded(e -> {
            String msg     = task.getValue();
            boolean success = msg.startsWith("SUCCESS");
            // Strip the "SUCCESS: " / "ERROR: " prefix for a cleaner display.
            String display = msg.replaceFirst("^(SUCCESS|ERROR):\\s*", "");
            showResult(display, success);
        });

        task.setOnFailed(e -> {
            showResult("Unexpected error: " + task.getException().getMessage(), false);
        });

        new Thread(task, "db-grade").start();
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
}
