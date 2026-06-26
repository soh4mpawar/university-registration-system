-- =============================================================
-- FILE: 01_schema_ddl.sql
-- PROJECT: University Student Registration & Grade Management
-- STEP: Run this FIRST in SQL Developer to create all tables.
-- =============================================================

-- Drop tables in reverse dependency order (safe re-run)
BEGIN EXECUTE IMMEDIATE 'DROP TABLE takes';       EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE section';     EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE prereq';      EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE course';      EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE student';     EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE department';  EXCEPTION WHEN OTHERS THEN NULL; END;
/
BEGIN EXECUTE IMMEDIATE 'DROP TABLE time_slot';   EXCEPTION WHEN OTHERS THEN NULL; END;
/

-- =============================================================
-- TABLE: department
-- Stores academic departments (e.g., CS, Math, Physics)
-- =============================================================
CREATE TABLE department (
    dept_id     VARCHAR2(10)    NOT NULL,
    dept_name   VARCHAR2(50)    NOT NULL,
    building    VARCHAR2(30),
    budget      NUMBER(12, 2),
    CONSTRAINT pk_department PRIMARY KEY (dept_id)
);

-- =============================================================
-- TABLE: time_slot
-- Stores weekly schedule slots (day + start/end time)
-- CHECK constraints prevent impossible schedule data at the
-- database level, independent of any application bug.
-- =============================================================
CREATE TABLE time_slot (
    time_slot_id    VARCHAR2(10)    NOT NULL,
    day             CHAR(1)         NOT NULL, -- M=Mon, T=Tue, W=Wed, R=Thu, F=Fri, S=Sat, U=Sun
    start_hr        NUMBER(2, 0)    NOT NULL,
    start_min       NUMBER(2, 0)    DEFAULT 0 NOT NULL,
    end_hr          NUMBER(2, 0)    NOT NULL,
    end_min         NUMBER(2, 0)    DEFAULT 0 NOT NULL,
    CONSTRAINT pk_time_slot  PRIMARY KEY (time_slot_id, day, start_hr, start_min),
    CONSTRAINT chk_day       CHECK (day IN ('M', 'T', 'W', 'R', 'F', 'S', 'U')),
    CONSTRAINT chk_start_hr  CHECK (start_hr  BETWEEN 0 AND 23),
    CONSTRAINT chk_end_hr    CHECK (end_hr    BETWEEN 0 AND 23),
    CONSTRAINT chk_mins      CHECK (start_min BETWEEN 0 AND 59 AND end_min BETWEEN 0 AND 59)
);

-- =============================================================
-- TABLE: student
-- Core student entity with accumulated credit tracking
-- =============================================================
CREATE TABLE student (
    student_id  VARCHAR2(10)    NOT NULL,
    s_name      VARCHAR2(50)    NOT NULL,
    dept_id     VARCHAR2(10),
    tot_cred    NUMBER(3, 0)    DEFAULT 0,
    CONSTRAINT pk_student       PRIMARY KEY (student_id),
    CONSTRAINT fk_student_dept  FOREIGN KEY (dept_id)   REFERENCES department(dept_id),
    CONSTRAINT chk_tot_cred     CHECK (tot_cred >= 0)
);

-- =============================================================
-- TABLE: course
-- Course catalogue with department and credit information
-- =============================================================
CREATE TABLE course (
    course_id   VARCHAR2(10)    NOT NULL,
    title       VARCHAR2(50)    NOT NULL,
    dept_id     VARCHAR2(10),
    credits     NUMBER(2, 0),
    CONSTRAINT pk_course        PRIMARY KEY (course_id),
    CONSTRAINT fk_course_dept   FOREIGN KEY (dept_id)   REFERENCES department(dept_id),
    CONSTRAINT chk_credits      CHECK (credits > 0)
);

-- =============================================================
-- TABLE: prereq
-- Maps each course to its required prerequisite courses (M:M)
-- =============================================================
CREATE TABLE prereq (
    course_id   VARCHAR2(10)    NOT NULL,
    prereq_id   VARCHAR2(10)    NOT NULL,
    CONSTRAINT pk_prereq            PRIMARY KEY (course_id, prereq_id),
    CONSTRAINT fk_prereq_course     FOREIGN KEY (course_id)  REFERENCES course(course_id),
    CONSTRAINT fk_prereq_prereqcrs  FOREIGN KEY (prereq_id)  REFERENCES course(course_id)
);

-- =============================================================
-- TABLE: section
-- Specific offering of a course in a given semester/year/room
-- =============================================================
CREATE TABLE section (
    course_id       VARCHAR2(10)    NOT NULL,
    sec_id          VARCHAR2(10)    NOT NULL,
    semester        VARCHAR2(6)     NOT NULL,
    year            NUMBER(4, 0)    NOT NULL,
    building        VARCHAR2(30),
    room_no         VARCHAR2(10),
    time_slot_id    VARCHAR2(10),
    CONSTRAINT pk_section       PRIMARY KEY (course_id, sec_id, semester, year),
    CONSTRAINT fk_section_crs   FOREIGN KEY (course_id)     REFERENCES course(course_id),
    CONSTRAINT chk_semester     CHECK (semester IN ('Fall', 'Spring', 'Summer', 'Winter'))
);

-- =============================================================
-- TABLE: takes
-- Enrollment records: links students to sections + grade
-- =============================================================
CREATE TABLE takes (
    student_id  VARCHAR2(10)    NOT NULL,
    course_id   VARCHAR2(10)    NOT NULL,
    sec_id      VARCHAR2(10)    NOT NULL,
    semester    VARCHAR2(6)     NOT NULL,
    year        NUMBER(4, 0)    NOT NULL,
    grade       VARCHAR2(2),
    CONSTRAINT pk_takes         PRIMARY KEY (student_id, course_id, sec_id, semester, year),
    CONSTRAINT fk_takes_student FOREIGN KEY (student_id)
        REFERENCES student(student_id),
    CONSTRAINT fk_takes_section FOREIGN KEY (course_id, sec_id, semester, year)
        REFERENCES section(course_id, sec_id, semester, year),
    CONSTRAINT chk_grade        CHECK (grade IN ('A+','A','A-','B+','B','B-','C+','C','C-','D','F','W') OR grade IS NULL)
);

-- =============================================================
-- INDEXES for performance
-- =============================================================
CREATE INDEX idx_takes_student   ON takes(student_id);
CREATE INDEX idx_takes_course    ON takes(course_id);
CREATE INDEX idx_student_dept    ON student(dept_id);
CREATE INDEX idx_course_dept     ON course(dept_id);

COMMIT;

SELECT 'Schema created successfully.' AS status FROM dual;
