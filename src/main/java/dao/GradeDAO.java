package dao;

import db.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Data Access Object for grade updates on the {@code TAKES} table.
 *
 * <p>This DAO issues a targeted {@code UPDATE} on the composite primary key
 * of {@code TAKES}.  The Oracle row-level trigger
 * {@code update_student_credits} fires automatically on the database side
 * after the update, keeping {@code student.tot_cred} in sync without any
 * application-level coordination.
 *
 * <p>No {@code COMMIT} is issued here — transaction control belongs to the
 * calling service layer, which may batch this update with other operations
 * before deciding to commit or roll back.
 *
 * <p>Allowed grade values (enforced by the {@code chk_grade} DB constraint):
 * {@code A+, A, A-, B+, B, B-, C+, C, C-, D, F, W}, or {@code null}
 * (reset to in-progress).
 */
public class GradeDAO {

    // ------------------------------------------------------------------
    // SQL constant
    // ------------------------------------------------------------------

    /**
     * Parameterised UPDATE targeting the full composite PK of TAKES.
     * Bind order:
     * <ol>
     *   <li>grade       (VARCHAR2, nullable)</li>
     *   <li>student_id  (VARCHAR2)</li>
     *   <li>course_id   (VARCHAR2)</li>
     *   <li>sec_id      (VARCHAR2)</li>
     *   <li>semester    (VARCHAR2)</li>
     *   <li>year        (NUMBER)  </li>
     * </ol>
     */
    private static final String SQL_UPDATE_GRADE =
            "UPDATE takes " +
            "SET    grade      = ? " +
            "WHERE  student_id = ? " +
            "AND    course_id  = ? " +
            "AND    sec_id     = ? " +
            "AND    semester   = ? " +
            "AND    year       = ?";

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Updates the grade for a specific enrollment record.
     *
     * <p>The Oracle trigger {@code update_student_credits} fires automatically
     * after this UPDATE, adjusting {@code student.tot_cred}:
     * <ul>
     *   <li>If the grade transitions from failing/null → passing, credits are added.</li>
     *   <li>If the grade transitions from passing → failing/null, credits are subtracted.</li>
     * </ul>
     *
     * <p>Transaction note: this method does <em>not</em> commit or roll back.
     * The caller is responsible for calling {@link Connection#commit()} on
     * success or {@link Connection#rollback()} on failure.
     *
     * @param studentId the student primary key      (e.g. {@code "S001"})
     * @param courseId  the course identifier        (e.g. {@code "CS101"})
     * @param secId     the section identifier       (e.g. {@code "1"})
     * @param semester  the academic term            (Fall | Spring | Summer | Winter)
     * @param year      the four-digit academic year (e.g. {@code 2025})
     * @param grade     the letter grade to assign, or {@code null} to clear
     *                  the grade back to in-progress
     * @return the number of rows updated — {@code 1} on success,
     *         {@code 0} if no matching enrollment record was found
     * @throws SQLException if a database access error occurs or the
     *                      {@code chk_grade} constraint rejects the value
     */
    public int updateGrade(String studentId, String courseId, String secId,
                           String semester, int year, String grade) throws SQLException {

        Connection conn = DBConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_GRADE)) {

            // ---- Bind parameters in SQL column order -----------------

            // param 1: grade (SET clause) — may be null to clear the grade
            if (grade != null) {
                ps.setString(1, grade);
            } else {
                ps.setNull(1, java.sql.Types.VARCHAR);
            }

            // params 2–6: WHERE clause — composite PK
            ps.setString(2, studentId);
            ps.setString(3, courseId);
            ps.setString(4, secId);
            ps.setString(5, semester);
            ps.setInt   (6, year);

            // ---- Execute and return the affected-row count -----------
            // The update_student_credits trigger fires here on the DB side.
            return ps.executeUpdate();
        }
        // PreparedStatement closed by try-with-resources.
        // Connection left open — caller controls commit / rollback.
    }
}
