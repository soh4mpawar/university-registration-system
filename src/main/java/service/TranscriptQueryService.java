package service;

import dao.TranscriptDAO;
import model.TranscriptRow;

import java.sql.SQLException;
import java.util.List;

/**
 * Service wrapper around {@link TranscriptDAO} that exposes
 * {@code List<TranscriptRow>} for the JavaFX {@code TableView}.
 *
 * <p>{@link TranscriptService#printTranscript} writes to stdout and is
 * unsuitable for a GUI.  This class provides the raw row data instead,
 * while still satisfying the "GUI never calls DAO directly" constraint.
 */
public class TranscriptQueryService {

    private final TranscriptDAO transcriptDAO;

    public TranscriptQueryService(TranscriptDAO transcriptDAO) {
        this.transcriptDAO = transcriptDAO;
    }

    /**
     * Returns the ordered list of transcript rows for a student.
     *
     * <p>Ordered: year ASC → semester ASC → course_id ASC (defined by the
     * {@code get_transcript} procedure and {@code vw_student_transcript} view).
     *
     * @param studentId the student primary key
     * @return list of transcript rows; never null, may be empty
     * @throws SQLException if the student is not found (ORA-20002) or DB error
     */
    public List<TranscriptRow> getTranscriptRows(String studentId) throws SQLException {
        return transcriptDAO.getTranscript(studentId);
    }
}
