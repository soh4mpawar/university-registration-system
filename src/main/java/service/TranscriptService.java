package service;

import dao.TranscriptDAO;
import model.TranscriptRow;

import java.sql.SQLException;
import java.util.List;

/**
 * Service layer for student transcript display and GPA queries.
 *
 * <p>Delegates all data retrieval to {@link TranscriptDAO} and handles
 * presentation formatting in this layer, keeping the DAO free of any
 * output concerns.
 *
 * <p>The underlying {@code get_transcript} stored procedure queries
 * {@code vw_student_transcript}, which uses Oracle window functions to
 * compute a running cumulative GPA ordered by year ASC → semester ASC →
 * course_id ASC.  The <em>last</em> row in the returned list therefore
 * carries the student's overall cumulative GPA.
 */
public class TranscriptService {

    // ------------------------------------------------------------------
    // Report formatting constants
    // ------------------------------------------------------------------

    /** Total width of the divider line. */
    private static final int   DIVIDER_WIDTH = 78;
    private static final String DIVIDER       = "-".repeat(DIVIDER_WIDTH);

    /**
     * Column header format string.
     * Columns: Year | Semester | CourseID | Title | Cr | Grade | CumGPA
     */
    private static final String HEADER_FMT =
            "  %-4s  %-7s  %-8s  %-24s  %-3s  %-11s  %-6s%n";

    /**
     * Data row format string — mirrors HEADER_FMT widths exactly.
     * {@code year} and {@code credits} are integers; the rest are strings.
     */
    private static final String ROW_FMT =
            "  %-4d  %-7s  %-8s  %-24s  %-3d  %-11s  %-6s%n";

    // ------------------------------------------------------------------
    // Dependencies
    // ------------------------------------------------------------------

    /** DAO that calls the {@code get_transcript} stored procedure. */
    private final TranscriptDAO transcriptDAO;

    // ------------------------------------------------------------------
    // Constructor (dependency injection)
    // ------------------------------------------------------------------

    /**
     * Constructs a {@code TranscriptService} with its required DAO.
     *
     * @param transcriptDAO the DAO used to retrieve transcript rows
     */
    public TranscriptService(TranscriptDAO transcriptDAO) {
        this.transcriptDAO = transcriptDAO;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Retrieves and prints a formatted academic transcript to {@code stdout}.
     *
     * <p>Output structure:
     * <pre>
     * ══════════════════════════════════════════════════════════════════════════════
     *   ACADEMIC TRANSCRIPT
     *   Student  : Alice Johnson  (S001)
     *   Dept     : Computer Science
     *   Credits  : 7
     * ══════════════════════════════════════════════════════════════════════════════
     *   Year  Semester  CourseID  Title                     Cr   Grade        CumGPA
     *   ------------------------------------------------------------------------------
     *   2025  Spring    CS101     Intro to Programming      3    A            4.00
     *   2025  Spring    MATH101   Calculus I                4    B+           3.60
     *   2025  Fall      CS201     Data Structures           3    In Progress  N/A
     *   ------------------------------------------------------------------------------
     * </pre>
     *
     * <p>Prints {@code "No records found."} if the student exists but has no
     * enrollment records.
     *
     * <p>If the student ID is not found, the underlying procedure raises
     * {@code ORA-20002}, which propagates as a {@link SQLException} to the
     * caller.
     *
     * @param studentId the student primary key (e.g. {@code "S001"})
     * @throws SQLException if the student is not found or a database error
     *                      occurs
     */
    public void printTranscript(String studentId) throws SQLException {
        List<TranscriptRow> rows = transcriptDAO.getTranscript(studentId);

        // ------------------------------------------------------------------
        // Header banner
        // ------------------------------------------------------------------
        System.out.println("=".repeat(DIVIDER_WIDTH));
        System.out.println("  ACADEMIC TRANSCRIPT");

        if (rows.isEmpty()) {
            System.out.println("  Student  : " + studentId);
            System.out.println("=".repeat(DIVIDER_WIDTH));
            System.out.println("  No records found.");
            System.out.println("=".repeat(DIVIDER_WIDTH));
            return;
        }

        // Student-level metadata comes from any row (all rows share it).
        TranscriptRow first = rows.get(0);
        System.out.println("  Student  : " + first.getStudentName() +
                           "  (" + first.getStudentId() + ")");
        System.out.println("  Dept     : " + first.getDeptName());
        System.out.printf ("  Credits  : %d%n", first.getTotalCredits());
        System.out.println("=".repeat(DIVIDER_WIDTH));

        // ------------------------------------------------------------------
        // Column headers
        // ------------------------------------------------------------------
        System.out.printf(HEADER_FMT,
                "Year", "Semester", "CourseID", "Title", "Cr", "Grade", "CumGPA");
        System.out.println("  " + DIVIDER);

        // ------------------------------------------------------------------
        // One row per enrollment record
        // ------------------------------------------------------------------
        for (TranscriptRow row : rows) {
            String gradeCell  = row.getGrade();                          // NVL'd to "In Progress"
            String gpCell     = formatDouble(row.getGradePoints());      // null → "N/A"
            String cumGpaCell = formatDouble(row.getCumulativeGpa());    // null → "N/A"

            // Merge grade + grade-point into one readable cell: e.g. "A (4.0)"
            String gradeDisplay = gradeCell.equals("In Progress")
                    ? "In Progress"
                    : gradeCell + " (" + gpCell + ")";

            System.out.printf(ROW_FMT,
                    row.getYear(),
                    row.getSemester(),
                    row.getCourseId(),
                    truncate(row.getCourseTitle(), 24),
                    row.getCredits(),
                    gradeDisplay,
                    cumGpaCell);
        }

        // ------------------------------------------------------------------
        // Footer — overall cumulative GPA from the last row
        // ------------------------------------------------------------------
        System.out.println("  " + DIVIDER);
        TranscriptRow last = rows.get(rows.size() - 1);
        System.out.printf("  Overall Cumulative GPA : %s%n",
                formatDouble(last.getCumulativeGpa()));
        System.out.println("=".repeat(DIVIDER_WIDTH));
    }

    /**
     * Returns the student's overall cumulative GPA, taken from the
     * {@code cumulative_gpa} column of the <em>last</em> row returned by
     * the transcript procedure (which is ordered year ASC → semester ASC →
     * course_id ASC, so the last row reflects all completed graded courses).
     *
     * @param studentId the student primary key (e.g. {@code "S001"})
     * @return the cumulative GPA as a {@code double}, or {@code 0.0} if
     *         the student has no graded courses yet
     * @throws SQLException if the student is not found (ORA-20002) or a
     *                      database error occurs
     */
    public double getLatestCumulativeGpa(String studentId) throws SQLException {
        List<TranscriptRow> rows = transcriptDAO.getTranscript(studentId);

        if (rows.isEmpty()) {
            return 0.0;
        }

        // The last row's cumulative_gpa is the overall GPA across all
        // graded courses (running window function in the view).
        Double gpa = rows.get(rows.size() - 1).getCumulativeGpa();
        return gpa != null ? gpa : 0.0;
    }

    // ------------------------------------------------------------------
    // Private formatting helpers
    // ------------------------------------------------------------------

    /**
     * Formats a nullable {@link Double} to two decimal places,
     * or returns {@code "N/A"} for {@code null} (In Progress / W rows).
     *
     * @param value the value to format, or {@code null}
     * @return formatted string or {@code "N/A"}
     */
    private String formatDouble(Double value) {
        return value != null ? String.format("%.2f", value) : "N/A";
    }

    /**
     * Truncates a string to {@code maxLen} characters, appending {@code "…"}
     * if the string was shortened.  Prevents long course titles from
     * breaking the fixed-width table layout.
     *
     * @param text   the string to truncate (may be {@code null})
     * @param maxLen maximum number of characters to keep
     * @return the original string, or a truncated version ending with "…"
     */
    private String truncate(String text, int maxLen) {
        if (text == null)              return "";
        if (text.length() <= maxLen)   return text;
        return text.substring(0, maxLen - 1) + "…";
    }
}
