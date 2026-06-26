package service;

import dao.StudentDAO;
import model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service wrapper around {@link StudentDAO} for use by the GUI layer.
 * Ensures controllers never import DAO classes directly.
 */
public class StudentQueryService {

    private final StudentDAO studentDAO;

    public StudentQueryService(StudentDAO studentDAO) {
        this.studentDAO = studentDAO;
    }

    /**
     * Finds a student by primary key.
     *
     * @param studentId the student ID to look up
     * @return an {@link Optional} containing the student, or empty if not found
     * @throws SQLException on DB error
     */
    public Optional<Student> findById(String studentId) throws SQLException {
        return studentDAO.findById(studentId);
    }

    /**
     * Returns all students ordered by student_id ASC.
     *
     * @return list of all students
     * @throws SQLException on DB error
     */
    public List<Student> listAll() throws SQLException {
        return studentDAO.listAll();
    }
}
