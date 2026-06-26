package dao;

import db.DBConnection;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Data Access Object for enrollment operations on the {@code TAKES} table.
 *
 * <p>All writes go through the Oracle stored procedure {@code enroll_student},
 * which handles duplicate-enrolment detection and fires the
 * {@code check_prerequisite} compound trigger.  This class never issues a
 * {@code COMMIT} — transaction boundaries are the responsibility of the
 * calling service layer.
 *
 * <p>Stored procedure signature (defined in {@code 02_plsql_triggers_final.sql}):
 * <pre>
 *   PROCEDURE enroll_student (
 *       p_student_id  IN  takes.student_id%TYPE,   -- param 1
 *       p_course_id   IN  takes.course_id%TYPE,    -- param 2
 *       p_sec_id      IN  takes.sec_id%TYPE,       -- param 3
 *       p_semester    IN  takes.semester%TYPE,     -- param 4
 *       p_year        IN  takes.year%TYPE,         -- param 5
 *       p_message     OUT VARCHAR2                 -- param 6
 *   );
 * </pre>
 *
 * <p>The procedure sets {@code p_message} to either:
 * <ul>
 *   <li>{@code "SUCCESS: …"} – enrolment inserted successfully</li>
 *   <li>{@code "ERROR: …"}   – duplicate enrolment or other business rule</li>
 * </ul>
 * Prerequisite violations are raised as {@code ORA-20001} exceptions by the
 * trigger, which will propagate as a {@link SQLException} to the caller.
 */
public class EnrollmentDAO {

    // ------------------------------------------------------------------
    // SQL constant
    // ------------------------------------------------------------------

    /**
     * JDBC escape syntax for calling a stored procedure with 5 IN params
     * and 1 OUT param.  The question-mark placeholders are bound by index:
     * 1=p_student_id, 2=p_course_id, 3=p_sec_id, 4=p_semester,
     * 5=p_year, 6=p_message (OUT).
     */
    private static final String SQL_ENROLL =
            "{ call enroll_student(?, ?, ?, ?, ?, ?) }";

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Calls the {@code enroll_student} stored procedure to enrol a student
     * into a specific course section.
     *
     * <p>Transaction note: this method intentionally does <em>not</em> commit
     * or roll back.  The caller (service layer) is responsible for calling
     * {@link Connection#commit()} on success or {@link Connection#rollback()}
     * on failure.
     *
     * <p>If the {@code check_prerequisite} trigger raises {@code ORA-20001},
     * the driver wraps it in a {@link SQLException} with error code
     * {@code -20001}; callers should catch and present that message to the user.
     *
     * @param studentId the student primary key (e.g. {@code "S001"})
     * @param courseId  the course identifier  (e.g. {@code "CS201"})
     * @param secId     the section identifier (e.g. {@code "1"})
     * @param semester  the academic term      (Fall | Spring | Summer | Winter)
     * @param year      the four-digit academic year (e.g. {@code 2025})
     * @return the {@code p_message} OUT value from the procedure —
     *         starts with {@code "SUCCESS:"} or {@code "ERROR:"}
     * @throws SQLException if a database access error occurs or the
     *                      prerequisite trigger raises an application error
     */
    public String enroll(String studentId, String courseId, String secId,
                         String semester, int year) throws SQLException {

        Connection conn = DBConnection.getInstance().getConnection();

        try (CallableStatement cs = conn.prepareCall(SQL_ENROLL)) {

            // ---- Bind IN parameters (1–5) ----------------------------
            cs.setString(1, studentId);   // p_student_id
            cs.setString(2, courseId);    // p_course_id
            cs.setString(3, secId);       // p_sec_id
            cs.setString(4, semester);    // p_semester
            cs.setInt   (5, year);        // p_year

            // ---- Register OUT parameter (6) --------------------------
            // Oracle's VARCHAR2 maps to java.sql.Types.VARCHAR.
            cs.registerOutParameter(6, Types.VARCHAR);   // p_message

            // ---- Execute the procedure --------------------------------
            cs.execute();

            // ---- Retrieve and return the OUT message -----------------
            return cs.getString(6);
        }
        // CallableStatement is closed by try-with-resources.
        // Connection is left open — the caller controls commit/rollback.
    }
}
