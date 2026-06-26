package dao;

import db.DBConnection;
import model.TranscriptRow;
import oracle.jdbc.OracleTypes;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for student transcript retrieval.
 *
 * <p>Calls the Oracle stored procedure {@code get_transcript}, which queries
 * the {@code vw_student_transcript} view and returns a {@code SYS_REFCURSOR}.
 * The cursor is registered as {@link OracleTypes#CURSOR} — the Oracle-specific
 * JDBC type constant required for {@code SYS_REFCURSOR} OUT parameters.
 *
 * <p>Stored procedure signature (defined in {@code 02_plsql_triggers_final.sql}):
 * <pre>
 *   PROCEDURE get_transcript (
 *       p_student_id  IN  student.student_id%TYPE,   -- param 1 (IN)
 *       p_cursor      OUT SYS_REFCURSOR              -- param 2 (OUT CURSOR)
 *   );
 * </pre>
 *
 * <p>The procedure raises {@code ORA-20002} if the student ID is not found;
 * this propagates as a {@link SQLException} to the caller.
 *
 * <p>View columns mapped (from {@code vw_student_transcript}):
 * <pre>
 *   student_id, student_name, dept_name, total_credits,
 *   course_id,  course_title, credits,   sec_id,
 *   semester,   year,         grade,     grade_points, cumulative_gpa
 * </pre>
 */
public class TranscriptDAO {

    // ------------------------------------------------------------------
    // SQL constant
    // ------------------------------------------------------------------

    /**
     * JDBC escape syntax for calling {@code get_transcript}.
     * Placeholder 1 = {@code p_student_id} (IN String),
     * Placeholder 2 = {@code p_cursor}     (OUT SYS_REFCURSOR).
     */
    private static final String SQL_GET_TRANSCRIPT =
            "{ call get_transcript(?, ?) }";

    // ------------------------------------------------------------------
    // ResultSet → model helper
    // ------------------------------------------------------------------

    /**
     * Maps the current row of the cursor {@link ResultSet} to a
     * {@link TranscriptRow}.  Column names match the aliases defined in
     * {@code vw_student_transcript} exactly.
     *
     * <p>Nullable numeric columns ({@code grade_points}, {@code cumulative_gpa})
     * are read with {@code getDouble()} followed by a {@code wasNull()} check
     * so that SQL {@code NULL} is preserved as Java {@code null} rather than
     * being silently coerced to {@code 0.0}.
     *
     * @param rs an open {@link ResultSet} positioned on a valid row
     * @return a fully populated {@link TranscriptRow}
     * @throws SQLException if any column cannot be read
     */
    private TranscriptRow mapRow(ResultSet rs) throws SQLException {
        TranscriptRow row = new TranscriptRow();

        // -- String columns (all non-nullable in the view) ------------
        row.setStudentId  (rs.getString("student_id"));
        row.setStudentName(rs.getString("student_name"));
        row.setDeptName   (rs.getString("dept_name"));
        row.setCourseId   (rs.getString("course_id"));
        row.setCourseTitle(rs.getString("course_title"));
        row.setSecId      (rs.getString("sec_id"));
        row.setSemester   (rs.getString("semester"));
        row.setGrade      (rs.getString("grade")); // NVL'd to 'In Progress' in view

        // -- Integer columns ------------------------------------------
        int totalCredits = rs.getInt("total_credits");
        row.setTotalCredits(rs.wasNull() ? null : totalCredits);

        int credits = rs.getInt("credits");
        row.setCredits(rs.wasNull() ? null : credits);

        int year = rs.getInt("year");
        row.setYear(rs.wasNull() ? null : year);

        // -- Double columns (nullable: null for 'W' / 'In Progress') --
        double gradePoints = rs.getDouble("grade_points");
        row.setGradePoints(rs.wasNull() ? null : gradePoints);

        double cumulativeGpa = rs.getDouble("cumulative_gpa");
        row.setCumulativeGpa(rs.wasNull() ? null : cumulativeGpa);

        return row;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Retrieves the full academic transcript for a student by calling
     * the {@code get_transcript} stored procedure.
     *
     * <p>The procedure opens a {@code SYS_REFCURSOR} over
     * {@code vw_student_transcript}, ordered by year ASC, semester ASC,
     * course_id ASC.  This method iterates the cursor, maps every row to
     * a {@link TranscriptRow}, and closes the cursor before returning.
     *
     * <p>If the student ID does not exist, the procedure raises
     * {@code ORA-20002}, which propagates here as a {@link SQLException}.
     *
     * @param studentId the student primary key (e.g. {@code "S001"})
     * @return an ordered {@link List} of {@link TranscriptRow} objects —
     *         one per enrollment record; never {@code null} but may be
     *         empty if the student has no enrollment records
     * @throws SQLException if the student is not found (ORA-20002) or a
     *                      database access error occurs
     */
    public List<TranscriptRow> getTranscript(String studentId) throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();

        List<TranscriptRow> transcript = new ArrayList<>();

        try (CallableStatement cs = conn.prepareCall(SQL_GET_TRANSCRIPT)) {

            // ---- Bind IN parameter (1) ------------------------------
            cs.setString(1, studentId);         // p_student_id

            // ---- Register OUT CURSOR parameter (2) ------------------
            // SYS_REFCURSOR must be registered with OracleTypes.CURSOR,
            // not java.sql.Types — the standard JDBC type has no CURSOR.
            cs.registerOutParameter(2, OracleTypes.CURSOR);

            // ---- Execute the procedure ------------------------------
            cs.execute();

            // ---- Retrieve and iterate the cursor --------------------
            // getObject(2) returns the SYS_REFCURSOR as a ResultSet.
            try (ResultSet rs = (ResultSet) cs.getObject(2)) {
                while (rs != null && rs.next()) {
                    transcript.add(mapRow(rs));
                }
            }
            // The cursor ResultSet is closed by the inner try-with-resources.
        }
        // CallableStatement is closed by the outer try-with-resources.
        // Connection is left open — no commit/rollback needed (read-only).

        return transcript;
    }
}
