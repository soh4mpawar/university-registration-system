package model;

/**
 * Model class mapping to the TAKES table.
 *
 * <p>An enrollment record links a {@link Student} to a {@link Section}.
 * The {@code grade} field is {@code null} when the course is still
 * in progress, or one of the allowed letter grades once finalised.
 *
 * <pre>
 *   student_id  VARCHAR2(10)  PK + FK → student
 *   course_id   VARCHAR2(10)  PK + FK → section (composite)
 *   sec_id      VARCHAR2(10)  PK + FK → section (composite)
 *   semester    VARCHAR2(6)   PK + FK → section (composite)
 *   year        NUMBER(4,0)   PK + FK → section (composite)
 *   grade       VARCHAR2(2)   nullable; A+|A|A-|B+|B|B-|C+|C|C-|D|F|W
 * </pre>
 *
 * <p>Allowed grade values: A+, A, A-, B+, B, B-, C+, C, C-, D, F, W, or NULL
 * (in-progress). Enforced by {@code chk_grade} DB constraint and the
 * {@code check_prerequisite} compound trigger.
 */
public class Enrollment {

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------

    /** Part of composite PK – references STUDENT.student_id. */
    private String  studentId;

    /** Part of composite PK – references COURSE.course_id. */
    private String  courseId;

    /** Part of composite PK – section identifier. */
    private String  secId;

    /** Part of composite PK – academic term (Fall | Spring | Summer | Winter). */
    private String  semester;

    /** Part of composite PK – four-digit academic year. */
    private Integer year;

    /**
     * Letter grade; {@code null} means the course is still in progress.
     * Persisted values: A+, A, A-, B+, B, B-, C+, C, C-, D, F, W.
     */
    private String  grade;

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** No-arg constructor required for reflective / JDBC mapping. */
    public Enrollment() {}

    /**
     * Full constructor.
     *
     * @param studentId student FK / PK part
     * @param courseId  course FK / PK part
     * @param secId     section identifier PK part
     * @param semester  academic term PK part
     * @param year      academic year PK part
     * @param grade     letter grade, or {@code null} if in progress
     */
    public Enrollment(String studentId, String courseId, String secId,
                      String semester, Integer year, String grade) {
        this.studentId = studentId;
        this.courseId  = courseId;
        this.secId     = secId;
        this.semester  = semester;
        this.year      = year;
        this.grade     = grade;
    }

    // ------------------------------------------------------------------
    // Getters & Setters
    // ------------------------------------------------------------------

    public String getStudentId()              { return studentId; }
    public void   setStudentId(String val)    { this.studentId = val; }

    public String getCourseId()               { return courseId; }
    public void   setCourseId(String val)     { this.courseId = val; }

    public String getSecId()                  { return secId; }
    public void   setSecId(String val)        { this.secId = val; }

    public String getSemester()               { return semester; }
    public void   setSemester(String val)     { this.semester = val; }

    public Integer getYear()                  { return year; }
    public void    setYear(Integer val)       { this.year = val; }

    public String getGrade()                  { return grade; }
    public void   setGrade(String val)        { this.grade = val; }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "Enrollment{" +
               "studentId='"  + studentId + '\'' +
               ", courseId='" + courseId  + '\'' +
               ", secId='"    + secId     + '\'' +
               ", semester='" + semester  + '\'' +
               ", year="      + year      +
               ", grade='"    + grade     + '\'' +
               '}';
    }
}
