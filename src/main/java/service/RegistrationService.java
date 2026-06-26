package service;

import dao.EnrollmentDAO;
import db.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service layer for student course registration.
 *
 * <p>This class owns the transaction boundary for batch enrolment.
 * It coordinates one or more {@link EnrollmentDAO#enroll} calls into a
 * single atomic unit of work: either <em>all</em> enrolments in the batch
 * succeed and are committed together, or <em>any</em> failure causes the
 * entire batch to be rolled back — leaving the database exactly as it was
 * before the call.
 *
 * <h2>Transaction contract</h2>
 * <ul>
 *   <li>{@link EnrollmentDAO} never commits or rolls back — it only executes
 *       statements on the shared {@link Connection}.</li>
 *   <li>This service calls {@link Connection#commit()} when every item in
 *       the batch reports success.</li>
 *   <li>This service calls {@link Connection#rollback()} when any item
 *       returns an {@code "ERROR: …"} message <em>or</em> when the Oracle
 *       {@code check_prerequisite} trigger raises an {@code ORA-20001}
 *       exception.</li>
 * </ul>
 */
public class RegistrationService {

    // ------------------------------------------------------------------
    // Inner record – represents a single enrolment request in a batch
    // ------------------------------------------------------------------

    /**
     * An immutable value object describing one course-section to enrol in.
     *
     * <p>Declared as a {@code record} (Java 16+) for conciseness; the
     * compiler generates the canonical constructor, accessors, {@code equals},
     * {@code hashCode}, and {@code toString} automatically.
     *
     * @param courseId the course identifier  (e.g. {@code "CS201"})
     * @param secId    the section identifier (e.g. {@code "1"})
     * @param semester the academic term      (Fall | Spring | Summer | Winter)
     * @param year     the four-digit academic year (e.g. {@code 2025})
     */
    public record EnrollmentRequest(
            String courseId,
            String secId,
            String semester,
            int    year
    ) {}

    // ------------------------------------------------------------------
    // Dependencies
    // ------------------------------------------------------------------

    /** DAO that executes the {@code enroll_student} stored procedure. */
    private final EnrollmentDAO enrollmentDAO;

    // ------------------------------------------------------------------
    // Constructor (dependency injection)
    // ------------------------------------------------------------------

    /**
     * Constructs a {@code RegistrationService} with its required DAO.
     *
     * @param enrollmentDAO the DAO used to call {@code enroll_student}
     */
    public RegistrationService(EnrollmentDAO enrollmentDAO) {
        this.enrollmentDAO = enrollmentDAO;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Enrols a student in one or more course sections as a single atomic
     * database transaction.
     *
     * <p>Processing rules:
     * <ol>
     *   <li>Each {@link EnrollmentRequest} in {@code requests} is processed
     *       in order by calling {@link EnrollmentDAO#enroll}.</li>
     *   <li>The {@code OUT} message from the stored procedure is accumulated
     *       in the results list.</li>
     *   <li>If any message starts with {@code "ERROR"} or the procedure
     *       throws a {@link SQLException} (e.g. ORA-20001 from the
     *       prerequisite trigger), the entire batch is <strong>rolled
     *       back</strong> and the method returns immediately with a list
     *       containing all messages collected so far plus the error.</li>
     *   <li>If every message starts with {@code "SUCCESS"}, the batch is
     *       <strong>committed</strong> and the full list of success messages
     *       is returned.</li>
     * </ol>
     *
     * @param studentId the student to enrol (e.g. {@code "S001"})
     * @param requests  ordered list of enrolment requests; must not be
     *                  {@code null} or empty
     * @return a list of result messages — one per request on success, or
     *         the messages collected up to and including the first failure
     * @throws SQLException if a low-level database error occurs that
     *                      prevents even the rollback from completing
     */
    public List<String> enrollStudentInCourses(String studentId,
                                               List<EnrollmentRequest> requests)
            throws SQLException {

        List<String> messages = new ArrayList<>();
        Connection   conn     = DBConnection.getInstance().getConnection();

        try {
            for (EnrollmentRequest req : requests) {

                String msg;

                try {
                    // Delegate to DAO — no commit/rollback inside the DAO.
                    msg = enrollmentDAO.enroll(
                            studentId,
                            req.courseId(),
                            req.secId(),
                            req.semester(),
                            req.year()
                    );
                } catch (SQLException ex) {
                    // ORA-20001 (prerequisite trigger) or other DB error:
                    // treat as a hard failure — roll back the whole batch.
                    String errMsg = "ERROR: [" + req.courseId() + "] " + ex.getMessage()
                                    .trim().lines().findFirst().orElse(ex.getMessage());
                    messages.add(errMsg);
                    conn.rollback();
                    System.out.println("[RegistrationService] Batch ROLLED BACK due to exception.");
                    return messages;
                }

                messages.add(msg);

                // Soft failure returned by the procedure (duplicate, etc.)
                if (msg.startsWith("ERROR")) {
                    conn.rollback();
                    System.out.println("[RegistrationService] Batch ROLLED BACK: " + msg);
                    return messages;
                }
            }

            // All requests succeeded — commit the entire batch atomically.
            conn.commit();
            System.out.println("[RegistrationService] Batch COMMITTED ("
                    + messages.size() + " enrolment(s)).");

        } catch (SQLException ex) {
            // Unexpected error outside the per-request loop.
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw ex;
        }

        return messages;
    }
}
