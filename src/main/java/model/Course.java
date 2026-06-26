package model;

/**
 * Model class mapping to the COURSE table.
 *
 * <pre>
 *   course_id  VARCHAR2(10)  PK
 *   title      VARCHAR2(50)
 *   dept_id    VARCHAR2(10)  FK → department
 *   credits    NUMBER(2,0)   CHECK (credits > 0)
 * </pre>
 */
public class Course {

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------

    /** Primary key – course identifier (e.g. "CS301"). */
    private String  courseId;

    /** Human-readable course title (e.g. "Database Systems"). */
    private String  title;

    /** Foreign key to department (e.g. "CS"). */
    private String  deptId;

    /** Credit hours awarded on successful completion. */
    private Integer credits;

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** No-arg constructor required for reflective / JDBC mapping. */
    public Course() {}

    /**
     * Full constructor.
     *
     * @param courseId course identifier PK
     * @param title    course title
     * @param deptId   department FK
     * @param credits  credit hours
     */
    public Course(String courseId, String title, String deptId, Integer credits) {
        this.courseId = courseId;
        this.title    = title;
        this.deptId   = deptId;
        this.credits  = credits;
    }

    // ------------------------------------------------------------------
    // Getters & Setters
    // ------------------------------------------------------------------

    public String getCourseId()              { return courseId; }
    public void   setCourseId(String val)    { this.courseId = val; }

    public String getTitle()                 { return title; }
    public void   setTitle(String val)       { this.title = val; }

    public String getDeptId()                { return deptId; }
    public void   setDeptId(String val)      { this.deptId = val; }

    public Integer getCredits()              { return credits; }
    public void    setCredits(Integer val)   { this.credits = val; }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "Course{" +
               "courseId='"  + courseId + '\'' +
               ", title='"   + title    + '\'' +
               ", deptId='"  + deptId   + '\'' +
               ", credits="  + credits  +
               '}';
    }
}
