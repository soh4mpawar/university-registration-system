package model;

/**
 * Model class representing one row returned by the {@code get_transcript}
 * stored procedure, which queries the {@code vw_student_transcript} view.
 *
 * <p>Each row corresponds to a single course enrollment for a student,
 * enriched with running GPA calculations computed by Oracle window functions.
 *
 * <pre>
 * View columns (vw_student_transcript):
 *   student_id      VARCHAR2   ← student.student_id
 *   student_name    VARCHAR2   ← student.s_name
 *   dept_name       VARCHAR2   ← department.dept_name
 *   total_credits   NUMBER     ← student.tot_cred
 *   course_id       VARCHAR2   ← takes.course_id
 *   course_title    VARCHAR2   ← course.title
 *   credits         NUMBER     ← course.credits
 *   sec_id          VARCHAR2   ← takes.sec_id
 *   semester        VARCHAR2   ← takes.semester
 *   year            NUMBER     ← takes.year
 *   grade           VARCHAR2   ← NVL(takes.grade, 'In Progress')
 *   grade_points    NUMBER     ← GPA weight of the grade (e.g. A=4.0)
 *   cumulative_gpa  NUMBER     ← running cumulative GPA up to this row
 * </pre>
 */
public class TranscriptRow {

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------

    /** Student primary key. */
    private String  studentId;

    /** Student full name. */
    private String  studentName;

    /** Department name (denormalised from department table). */
    private String  deptName;

    /** Total credits earned by the student (from student.tot_cred). */
    private Integer totalCredits;

    /** Course identifier. */
    private String  courseId;

    /** Course title. */
    private String  courseTitle;

    /** Credit hours for this course. */
    private Integer credits;

    /** Section identifier. */
    private String  secId;

    /** Academic term (Fall | Spring | Summer | Winter). */
    private String  semester;

    /** Four-digit academic year. */
    private Integer year;

    /**
     * Letter grade or "In Progress" if no grade assigned yet.
     * Maps to {@code NVL(takes.grade, 'In Progress')} in the view.
     */
    private String  grade;

    /**
     * Numeric grade points for this course entry (e.g. A=4.0, B+=3.3).
     * {@code null} for "In Progress" or "W" rows.
     */
    private Double  gradePoints;

    /**
     * Cumulative GPA as of this row (running total computed by the view's
     * window function, rounded to 2 decimal places).
     * {@code null} when no graded courses exist yet.
     */
    private Double  cumulativeGpa;

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** No-arg constructor required for reflective / JDBC mapping. */
    public TranscriptRow() {}

    /**
     * Full constructor – all fields.
     *
     * @param studentId     student PK
     * @param studentName   student full name
     * @param deptName      department name
     * @param totalCredits  total earned credits
     * @param courseId      course identifier
     * @param courseTitle   course title
     * @param credits       course credit hours
     * @param secId         section identifier
     * @param semester      academic term
     * @param year          academic year
     * @param grade         letter grade or "In Progress"
     * @param gradePoints   numeric grade points (may be null)
     * @param cumulativeGpa running cumulative GPA (may be null)
     */
    public TranscriptRow(String studentId, String studentName, String deptName,
                         Integer totalCredits, String courseId, String courseTitle,
                         Integer credits, String secId, String semester, Integer year,
                         String grade, Double gradePoints, Double cumulativeGpa) {
        this.studentId    = studentId;
        this.studentName  = studentName;
        this.deptName     = deptName;
        this.totalCredits = totalCredits;
        this.courseId     = courseId;
        this.courseTitle  = courseTitle;
        this.credits      = credits;
        this.secId        = secId;
        this.semester     = semester;
        this.year         = year;
        this.grade        = grade;
        this.gradePoints  = gradePoints;
        this.cumulativeGpa = cumulativeGpa;
    }

    // ------------------------------------------------------------------
    // Getters & Setters
    // ------------------------------------------------------------------

    public String  getStudentId()                  { return studentId; }
    public void    setStudentId(String val)         { this.studentId = val; }

    public String  getStudentName()                { return studentName; }
    public void    setStudentName(String val)       { this.studentName = val; }

    public String  getDeptName()                   { return deptName; }
    public void    setDeptName(String val)          { this.deptName = val; }

    public Integer getTotalCredits()               { return totalCredits; }
    public void    setTotalCredits(Integer val)     { this.totalCredits = val; }

    public String  getCourseId()                   { return courseId; }
    public void    setCourseId(String val)          { this.courseId = val; }

    public String  getCourseTitle()                { return courseTitle; }
    public void    setCourseTitle(String val)       { this.courseTitle = val; }

    public Integer getCredits()                    { return credits; }
    public void    setCredits(Integer val)          { this.credits = val; }

    public String  getSecId()                      { return secId; }
    public void    setSecId(String val)             { this.secId = val; }

    public String  getSemester()                   { return semester; }
    public void    setSemester(String val)          { this.semester = val; }

    public Integer getYear()                       { return year; }
    public void    setYear(Integer val)             { this.year = val; }

    public String  getGrade()                      { return grade; }
    public void    setGrade(String val)             { this.grade = val; }

    public Double  getGradePoints()                { return gradePoints; }
    public void    setGradePoints(Double val)       { this.gradePoints = val; }

    public Double  getCumulativeGpa()              { return cumulativeGpa; }
    public void    setCumulativeGpa(Double val)     { this.cumulativeGpa = val; }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "TranscriptRow{" +
               "studentId='"     + studentId    + '\'' +
               ", studentName='" + studentName  + '\'' +
               ", deptName='"    + deptName     + '\'' +
               ", totalCredits=" + totalCredits +
               ", courseId='"    + courseId     + '\'' +
               ", courseTitle='" + courseTitle  + '\'' +
               ", credits="      + credits      +
               ", secId='"       + secId        + '\'' +
               ", semester='"    + semester     + '\'' +
               ", year="         + year         +
               ", grade='"       + grade        + '\'' +
               ", gradePoints="  + gradePoints  +
               ", cumulativeGpa="+ cumulativeGpa+
               '}';
    }
}
