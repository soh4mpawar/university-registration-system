package dao;

import db.DBConnection;
import model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for the {@code STUDENT} table.
 *
 * <p>All queries use {@link PreparedStatement}s exclusively — no string
 * concatenation — to prevent SQL injection and improve performance via
 * Oracle's cursor cache.
 *
 * <p>The connection is obtained from the {@link DBConnection} singleton on
 * every call so that any transparent reconnect performed by
 * {@link DBConnection#getConnection()} is respected automatically.
 *
 * <p>This DAO is read-only for Phase 3; write operations (enrolment,
 * grade updates) are handled through stored procedures in later phases.
 */
public class StudentDAO {

    // ------------------------------------------------------------------
    // SQL constants
    // ------------------------------------------------------------------

    /**
     * Select a single student by primary key.
     * Columns returned: student_id, s_name, dept_id, tot_cred.
     */
    private static final String SQL_FIND_BY_ID =
            "SELECT student_id, s_name, dept_id, tot_cred " +
            "FROM   student " +
            "WHERE  student_id = ?";

    /**
     * Select every student, ordered by primary key for deterministic output.
     * Columns returned: student_id, s_name, dept_id, tot_cred.
     */
    private static final String SQL_LIST_ALL =
            "SELECT student_id, s_name, dept_id, tot_cred " +
            "FROM   student " +
            "ORDER BY student_id ASC";

    // ------------------------------------------------------------------
    // ResultSet → model helper
    // ------------------------------------------------------------------

    /**
     * Maps the current row of a {@link ResultSet} to a {@link Student}.
     * The caller is responsible for ensuring {@code rs.next()} has been
     * called and returned {@code true} before invoking this method.
     *
     * @param rs an open {@link ResultSet} positioned on a valid row
     * @return a fully populated {@link Student} instance
     * @throws SQLException if any column cannot be read
     */
    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setStudentId(rs.getString("student_id"));
        s.setName     (rs.getString("s_name"));
        s.setDeptId   (rs.getString("dept_id"));

        // tot_cred is NUMBER(3,0) – getInt() returns 0 for SQL NULL,
        // so we check wasNull() to preserve a true null in the model.
        int totCred = rs.getInt("tot_cred");
        s.setTotCred(rs.wasNull() ? null : totCred);

        return s;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Finds a single student by their primary key.
     *
     * <pre>
     *   SELECT student_id, s_name, dept_id, tot_cred
     *   FROM   student
     *   WHERE  student_id = ?
     * </pre>
     *
     * @param studentId the student primary key (e.g. {@code "S001"})
     * @return an {@link Optional} containing the matching {@link Student},
     *         or {@link Optional#empty()} if no row was found
     * @throws SQLException if a database access error occurs
     */
    public Optional<Student> findById(String studentId) throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setString(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    /**
     * Returns all students in the database, ordered by {@code student_id}.
     *
     * <pre>
     *   SELECT student_id, s_name, dept_id, tot_cred
     *   FROM   student
     *   ORDER BY student_id ASC
     * </pre>
     *
     * @return a {@link List} of {@link Student} objects; never {@code null},
     *         but may be empty if the table contains no rows
     * @throws SQLException if a database access error occurs
     */
    public List<Student> listAll() throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();

        List<Student> results = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(SQL_LIST_ALL);
             ResultSet         rs = ps.executeQuery()) {

            while (rs.next()) {
                results.add(mapRow(rs));
            }
        }

        return results;
    }
}
