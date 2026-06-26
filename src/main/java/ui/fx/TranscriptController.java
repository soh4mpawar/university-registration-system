package ui.fx;

import app.AppContext;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import model.TranscriptRow;

import java.util.List;

/**
 * Controller for transcript.fxml.
 *
 * <p>Calls {@link service.TranscriptQueryService#getTranscriptRows} to retrieve
 * the ordered list of enrollment records and populates:
 * <ul>
 *   <li>A header card with student name, ID, department, credits, and overall GPA.</li>
 *   <li>An 8-column {@link TableView} — one row per enrollment record.</li>
 * </ul>
 *
 * <p>The grade column uses colour styling: passing grades green, F/W red,
 * "In Progress" in amber.
 */
public class TranscriptController {

    // ── FXML injections ──────────────────────────────────────────────────────

    @FXML private TextField tfStudentId;

    // Header card
    @FXML private HBox  headerCard;
    @FXML private Label lblName;
    @FXML private Label lblStudentId;
    @FXML private Label lblDept;
    @FXML private Label lblCredits;
    @FXML private Label lblGpa;

    // Table
    @FXML private TableView<TranscriptRow>     tableTranscript;
    @FXML private TableColumn<TranscriptRow, Integer> colYear;
    @FXML private TableColumn<TranscriptRow, String>  colSemester;
    @FXML private TableColumn<TranscriptRow, String>  colCourse;
    @FXML private TableColumn<TranscriptRow, String>  colTitle;
    @FXML private TableColumn<TranscriptRow, Integer> colCredits;
    @FXML private TableColumn<TranscriptRow, String>  colGrade;
    @FXML private TableColumn<TranscriptRow, String>  colPts;
    @FXML private TableColumn<TranscriptRow, String>  colCumGpa;

    // Error
    @FXML private Label lblError;

    // ── Initialisation ────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        configureColumns();
        hideAll();
    }

    /** Wires each TableColumn to its TranscriptRow getter. */
    private void configureColumns() {

        colYear    .setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getYear()));
        colSemester.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSemester()));
        colCourse  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCourseId()));
        colTitle   .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCourseTitle()));
        colCredits .setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getCredits()));

        // Grade column: colour based on pass/fail/in-progress
        colGrade.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGrade()));
        colGrade.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String grade, boolean empty) {
                super.updateItem(grade, empty);
                if (empty || grade == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(grade);
                    getStyleClass().removeAll("grade-pass", "grade-fail", "grade-progress");
                    if (grade.equals("In Progress")) {
                        getStyleClass().add("grade-progress");
                    } else if (grade.equals("F") || grade.equals("W")) {
                        getStyleClass().add("grade-fail");
                    } else {
                        getStyleClass().add("grade-pass");
                    }
                }
            }
        });

        // Grade points — null for In Progress / W
        colPts.setCellValueFactory(d -> {
            Double pts = d.getValue().getGradePoints();
            return new SimpleStringProperty(pts != null ? String.format("%.1f", pts) : "—");
        });

        // Cumulative GPA — null until first graded course
        colCumGpa.setCellValueFactory(d -> {
            Double gpa = d.getValue().getCumulativeGpa();
            return new SimpleStringProperty(gpa != null ? String.format("%.2f", gpa) : "—");
        });
    }

    // ── Load handler ─────────────────────────────────────────────────────────

    @FXML
    private void onLoad() {
        String id = tfStudentId.getText().trim().toUpperCase();
        if (id.isEmpty()) {
            showError("Please enter a Student ID.");
            return;
        }

        hideAll();

        Task<List<TranscriptRow>> task = new Task<>() {
            @Override
            protected List<TranscriptRow> call() throws Exception {
                return AppContext.getInstance()
                                 .getTranscriptQueryService()
                                 .getTranscriptRows(id);
            }
        };

        task.setOnSucceeded(e -> {
            List<TranscriptRow> rows = task.getValue();
            if (rows.isEmpty()) {
                showError("No enrollment records found for student: " + id);
            } else {
                populateView(rows);
            }
        });

        task.setOnFailed(e -> {
            showError("Database error: " + friendlyMessage(task.getException()));
        });

        new Thread(task, "db-transcript").start();
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private void populateView(List<TranscriptRow> rows) {
        Platform.runLater(() -> {
            TranscriptRow first = rows.get(0);
            TranscriptRow last  = rows.get(rows.size() - 1);

            // Header card
            lblName     .setText(first.getStudentName());
            lblStudentId.setText(first.getStudentId());
            lblDept     .setText(first.getDeptName());
            lblCredits  .setText(first.getTotalCredits() != null
                                 ? first.getTotalCredits() + " cr" : "—");
            Double gpa = last.getCumulativeGpa();
            lblGpa.setText(gpa != null ? String.format("%.2f", gpa) : "—");

            headerCard.setVisible(true);
            headerCard.setManaged(true);

            // Table
            tableTranscript.getItems().setAll(rows);
            tableTranscript.setVisible(true);
            tableTranscript.setManaged(true);
        });
    }

    private void showError(String msg) {
        Platform.runLater(() -> {
            lblError.setText(msg);
            lblError.setVisible(true);
            lblError.setManaged(true);
        });
    }

    private void hideAll() {
        headerCard.setVisible(false);
        headerCard.setManaged(false);
        tableTranscript.setVisible(false);
        tableTranscript.setManaged(false);
        lblError.setVisible(false);
        lblError.setManaged(false);
        tableTranscript.getItems().clear();
    }

    private String friendlyMessage(Throwable t) {
        if (t == null) return "Unknown error.";
        String msg = t.getMessage();
        if (msg == null) return t.getClass().getSimpleName();
        return msg.trim().lines().findFirst().orElse(msg)
                   .replaceFirst("ORA-\\d+:\\s*", "");
    }
}
