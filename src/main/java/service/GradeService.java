package service;

import dao.GradeDAO;
import db.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Set;

/**
 * Service layer for grade submission.
 *
 * <p>Provides application-level validation of the grade value before any
 * database call is made, then delegates the actual UPDATE to {@link GradeDAO}
 * and owns the transaction commit.  The Oracle trigger
 * {@code update_student_credits} adjusts {@code student.tot_cred}
 * automatically on the database side within the same transaction.
 *
 * <h2>Transaction contract</h2>
 * <ul>
 *   <li>{@link GradeDAO#updateGrade} never commits or rolls back.</li>
 *   <li>This service calls {@link Connection#commit()} when exactly one row
 *       was updated ({@code rowCount == 1}).</li>
 *   <li>If the row count is zero (no matching enrollment record found) the
 *       method returns an error message without committing — there is nothing
 *       to roll back since no data was changed.</li>
 *   <li>If a {@link SQLException} is thrown by the DAO the connection is
 *       rolled back and the exception message is returned as an error string.</li>
 * </ul>
 */
public class GradeService {

    // ------------------------------------------------------------------
    // Valid grade values (mirrors chk_grade DB constraint on TAKES)
    // ------------------------------------------------------------------

    /**
     * Set of accepted letter-grade strings, matching the
     * {@code chk_grade} CHECK constraint defined in the schema:
     * {@code A+, A, A-, B+, B, B-, C+, C, C-, D, F, W}.
     *
     * <p>Validated at the Java layer before any SQL is executed so that
     * invalid input is rejected immediately with a clear error message
     * rather than propagating as an {@code ORA-02290} constraint violation.
     */
    private static final Set<String> VALID_GRADES = Set.of(
            "A+", "A", "A-",
            "B+", "B", "B-",
            "C+", "C", "C-",
            "D", "F", "W"
    );

    // ------------------------------------------------------------------
    // Dependencies
    // ------------------------------------------------------------------

    /** DAO that executes the UPDATE on the TAKES table. */
    private final GradeDAO gradeDAO;

    // ------------------------------------------------------------------
    // Constructor (dependency injection)
    // ------------------------------------------------------------------

    /**
     * Constructs a {@code GradeService} with its required DAO.
     *
     * @param gradeDAO the DAO used to execute grade updates
     */
    public GradeService(GradeDAO gradeDAO) {
        this.gradeDAO = gradeDAO;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Validates and persists a grade for a specific enrollment record.
     *
     * <p>Processing steps:
     * <ol>
     *   <li><b>Validate</b> – rejects {@code null} or unrecognised grade
     *       values before touching the database.</li>
     *   <li><b>Execute</b> – calls {@link GradeDAO#updateGrade} to run the
     *       {@code UPDATE takes SET grade = ? WHERE …} prepared statement.</li>
     *   <li><b>Commit or report</b> – commits if one row was updated;
     *       returns an error message if zero rows were matched (enrollment
     *       record not found); rolls back and returns the error message on
     *       any {@link SQLException}.</li>
     * </ol>
     *
     * <p>The Oracle trigger {@code update_student_credits} fires within the
     * same transaction and automatically increments or decrements
     * {@code student.tot_cred} based on the old/new grade transition.
     *
     * @param studentId the student primary key      (e.g. {@code "S001"})
     * @param courseId  the course identifier        (e.g. {@code "CS101"})
     * @param secId     the section identifier       (e.g. {@code "1"})
     * @param semester  the academic term            (Fall | Spring | Summer | Winter)
     * @param year      the four-digit academic year (e.g. {@code 2025})
     * @param grade     the letter grade to assign; must be one of
     *                  A+, A, A-, B+, B, B-, C+, C, C-, D, F, W
     * @return a human-readable result string starting with
     *         {@code "SUCCESS:"} or {@code "ERROR:"}
     */
    public String submitGrade(String studentId, String courseId, String secId,
                              String semester, int year, String grade) {

        // ------------------------------------------------------------------
        // Step 1: Application-level grade validation
        //   Catches null and unknown grades before any DB round-trip.
        // ------------------------------------------------------------------
        if (grade == null || grade.isBlank()) {
            return "ERROR: Grade must not be null or blank. " +
                   "Valid values: A+, A, A-, B+, B, B-, C+, C, C-, D, F, W.";
        }

        String trimmedGrade = grade.trim().toUpperCase();

        if (!VALID_GRADES.contains(trimmedGrade)) {
            return "ERROR: '" + grade + "' is not a recognised grade. " +
                   "Valid values: A+, A, A-, B+, B, B-, C+, C, C-, D, F, W.";
        }

        // ------------------------------------------------------------------
        // Step 2: Execute the UPDATE via DAO
        // ------------------------------------------------------------------
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            int rowCount = gradeDAO.updateGrade(
                    studentId, courseId, secId, semester, year, trimmedGrade);

            if (rowCount == 0) {
                // No matching enrollment row — nothing was written, no rollback needed.
                return "ERROR: No enrollment record found for student=" + studentId +
                       " course=" + courseId + " sec=" + secId +
                       " semester=" + semester + " year=" + year + ". Grade not updated.";
            }

            // ------------------------------------------------------------------
            // Step 3: Commit — the update_student_credits trigger already ran
            //   on the DB side within this transaction and has adjusted tot_cred.
            // ------------------------------------------------------------------
            conn.commit();

            return "SUCCESS: Grade '" + trimmedGrade + "' submitted for student=" + studentId +
                   " course=" + courseId + " sec=" + secId +
                   " (" + semester + " " + year + ")." +
                   " tot_cred updated automatically by DB trigger.";

        } catch (SQLException e) {
            // Roll back any partial change (e.g. chk_grade constraint violation
            // that slipped past the Java validation, or a trigger error).
            // conn is scoped inside the try, so we retrieve it from the singleton.
            try {
                DBConnection.getInstance().getConnection().rollback();
            } catch (SQLException ignored) {}

            return "ERROR: Database error while submitting grade – " + e.getMessage()
                   .trim().lines().findFirst().orElse(e.getMessage());
        }
    }
}
