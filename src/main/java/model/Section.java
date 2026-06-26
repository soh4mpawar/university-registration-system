package model;

/**
 * Model class mapping to the SECTION table.
 *
 * <p>A section is a specific offering of a {@link Course} in a given
 * semester and year, assigned to a physical room and time slot.
 *
 * <pre>
 *   course_id     VARCHAR2(10)  PK + FK → course
 *   sec_id        VARCHAR2(10)  PK
 *   semester      VARCHAR2(6)   PK  CHECK IN ('Fall','Spring','Summer','Winter')
 *   year          NUMBER(4,0)   PK
 *   building      VARCHAR2(30)
 *   room_no       VARCHAR2(10)
 *   time_slot_id  VARCHAR2(10)  FK → time_slot
 * </pre>
 */
public class Section {

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------

    /** Part of composite PK – references COURSE.course_id. */
    private String  courseId;

    /** Part of composite PK – section identifier within a course (e.g. "1"). */
    private String  secId;

    /** Part of composite PK – academic term (Fall | Spring | Summer | Winter). */
    private String  semester;

    /** Part of composite PK – four-digit academic year (e.g. 2025). */
    private Integer year;

    /** Building where this section meets (e.g. "Taylor"). */
    private String  building;

    /** Room number within the building (e.g. "101"). */
    private String  roomNo;

    /** References TIME_SLOT.time_slot_id (e.g. "A"). */
    private String  timeSlotId;

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** No-arg constructor required for reflective / JDBC mapping. */
    public Section() {}

    /**
     * Full constructor.
     *
     * @param courseId   course FK / PK part
     * @param secId      section identifier PK part
     * @param semester   academic term PK part
     * @param year       academic year PK part
     * @param building   building name
     * @param roomNo     room number
     * @param timeSlotId time-slot FK
     */
    public Section(String courseId, String secId, String semester, Integer year,
                   String building, String roomNo, String timeSlotId) {
        this.courseId   = courseId;
        this.secId      = secId;
        this.semester   = semester;
        this.year       = year;
        this.building   = building;
        this.roomNo     = roomNo;
        this.timeSlotId = timeSlotId;
    }

    // ------------------------------------------------------------------
    // Getters & Setters
    // ------------------------------------------------------------------

    public String getCourseId()               { return courseId; }
    public void   setCourseId(String val)     { this.courseId = val; }

    public String getSecId()                  { return secId; }
    public void   setSecId(String val)        { this.secId = val; }

    public String getSemester()               { return semester; }
    public void   setSemester(String val)     { this.semester = val; }

    public Integer getYear()                  { return year; }
    public void    setYear(Integer val)       { this.year = val; }

    public String getBuilding()               { return building; }
    public void   setBuilding(String val)     { this.building = val; }

    public String getRoomNo()                 { return roomNo; }
    public void   setRoomNo(String val)       { this.roomNo = val; }

    public String getTimeSlotId()             { return timeSlotId; }
    public void   setTimeSlotId(String val)   { this.timeSlotId = val; }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "Section{" +
               "courseId='"   + courseId   + '\'' +
               ", secId='"    + secId      + '\'' +
               ", semester='" + semester   + '\'' +
               ", year="      + year       +
               ", building='" + building   + '\'' +
               ", roomNo='"   + roomNo     + '\'' +
               ", timeSlotId='"+ timeSlotId+ '\'' +
               '}';
    }
}
