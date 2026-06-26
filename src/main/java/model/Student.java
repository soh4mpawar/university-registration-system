package model;

/**
 * Model class mapping to the STUDENT table.
 *
 * <pre>
 *   student_id  VARCHAR2(10)  PK
 *   s_name      VARCHAR2(50)
 *   dept_id     VARCHAR2(10)  FK → department
 *   tot_cred    NUMBER(3,0)   auto-maintained by update_student_credits trigger
 * </pre>
 */
public class Student {

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------

    /** Primary key – student identifier (e.g. "S001"). */
    private String  studentId;

    /** Full name of the student (maps to s_name column). */
    private String  name;

    /** Foreign key to department (e.g. "CS", "MATH"). */
    private String  deptId;

    /** Total credits earned; auto-updated by the DB trigger on grade changes. */
    private Integer totCred;

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** No-arg constructor required for reflective / JDBC mapping. */
    public Student() {}

    /**
     * Full constructor.
     *
     * @param studentId primary key
     * @param name      student full name
     * @param deptId    department FK
     * @param totCred   total earned credits
     */
    public Student(String studentId, String name, String deptId, Integer totCred) {
        this.studentId = studentId;
        this.name      = name;
        this.deptId    = deptId;
        this.totCred   = totCred;
    }

    // ------------------------------------------------------------------
    // Getters & Setters
    // ------------------------------------------------------------------

    public String getStudentId()              { return studentId; }
    public void   setStudentId(String val)    { this.studentId = val; }

    public String getName()                   { return name; }
    public void   setName(String val)         { this.name = val; }

    public String getDeptId()                 { return deptId; }
    public void   setDeptId(String val)       { this.deptId = val; }

    public Integer getTotCred()               { return totCred; }
    public void    setTotCred(Integer val)    { this.totCred = val; }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "Student{" +
               "studentId='" + studentId + '\'' +
               ", name='"    + name      + '\'' +
               ", deptId='"  + deptId    + '\'' +
               ", totCred="  + totCred   +
               '}';
    }
}
