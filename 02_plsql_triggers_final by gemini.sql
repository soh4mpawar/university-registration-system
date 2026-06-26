-- =============================================================
-- FILE: 02_plsql_triggers.sql (UPDATED)
-- PROJECT: University Student Registration & Grade Management
-- NOTE: Refactored get_transcript to use a View for Oracle 11g compatibility.
-- =============================================================

-- =============================================================
-- TRIGGER 1: check_prerequisite (COMPOUND TRIGGER)
-- =============================================================
CREATE OR REPLACE TRIGGER check_prerequisite
FOR INSERT ON takes
COMPOUND TRIGGER

    TYPE t_enrollment_rec IS RECORD (
        student_id  takes.student_id%TYPE,
        course_id   takes.course_id%TYPE
    );
    TYPE t_enrollment_tab IS TABLE OF t_enrollment_rec
        INDEX BY PLS_INTEGER;

    g_enrollments   t_enrollment_tab;   
    g_idx           PLS_INTEGER := 0;   

    BEFORE STATEMENT IS
    BEGIN
        g_enrollments.DELETE;
        g_idx := 0;
    END BEFORE STATEMENT;

    BEFORE EACH ROW IS
    BEGIN
        g_idx := g_idx + 1;
        g_enrollments(g_idx).student_id := :NEW.student_id;
        g_enrollments(g_idx).course_id  := :NEW.course_id;
    END BEFORE EACH ROW;

    AFTER STATEMENT IS
        v_total_prereqs     NUMBER;
        v_completed_prereqs NUMBER;
        v_course_title      VARCHAR2(50);
    BEGIN
        FOR i IN 1 .. g_idx LOOP
            SELECT COUNT(*)
            INTO   v_total_prereqs
            FROM   prereq
            WHERE  course_id = g_enrollments(i).course_id;

            IF v_total_prereqs > 0 THEN
                SELECT COUNT(*)
                INTO   v_completed_prereqs
                FROM   prereq p
                WHERE  p.course_id = g_enrollments(i).course_id
                  AND  EXISTS (
                           SELECT 1
                           FROM   takes t
                           WHERE  t.student_id = g_enrollments(i).student_id
                             AND  t.course_id  = p.prereq_id
                             AND  t.grade IS NOT NULL
                             AND  t.grade NOT IN ('F', 'W')
                       );

                IF v_completed_prereqs < v_total_prereqs THEN
                    SELECT title
                    INTO   v_course_title
                    FROM   course
                    WHERE  course_id = g_enrollments(i).course_id;

                    RAISE_APPLICATION_ERROR(
                        -20001,
                        'ENROLLMENT BLOCKED: Student ' || g_enrollments(i).student_id ||
                        ' has not completed all prerequisites for [' ||
                        g_enrollments(i).course_id || '] ' || v_course_title || '. ' ||
                        'Prereqs passed: ' || v_completed_prereqs ||
                        ' of '             || v_total_prereqs || ' required.'
                    );
                END IF;
            END IF;
        END LOOP;
    END AFTER STATEMENT;

END check_prerequisite;
/


-- =============================================================
-- TRIGGER 2: update_student_credits
-- =============================================================
CREATE OR REPLACE TRIGGER update_student_credits
AFTER UPDATE OF grade ON takes
FOR EACH ROW
DECLARE
    v_credits   NUMBER := 0;
    v_was_pass  BOOLEAN;
    v_now_pass  BOOLEAN;
BEGIN
    v_was_pass := (:OLD.grade IS NOT NULL AND :OLD.grade NOT IN ('F', 'W'));
    v_now_pass := (:NEW.grade IS NOT NULL AND :NEW.grade NOT IN ('F', 'W'));

    IF (NOT v_was_pass) AND v_now_pass THEN
        SELECT credits INTO v_credits
        FROM   course
        WHERE  course_id = :NEW.course_id;

        UPDATE student
        SET    tot_cred = tot_cred + v_credits
        WHERE  student_id = :NEW.student_id;

    ELSIF v_was_pass AND (NOT v_now_pass) THEN
        SELECT credits INTO v_credits
        FROM   course
        WHERE  course_id = :NEW.course_id;

        UPDATE student
        SET    tot_cred = GREATEST(tot_cred - v_credits, 0)
        WHERE  student_id = :NEW.student_id;

    END IF;
END update_student_credits;
/


-- =============================================================
-- VIEW: vw_student_transcript
-- Decoupled Common Table Expression to handle analytical math safely
-- =============================================================
CREATE OR REPLACE VIEW vw_student_transcript AS
WITH grade_data AS (
    SELECT
        t.student_id, t.course_id, t.sec_id, t.semester, t.year, t.grade,
        c.title AS course_title, c.credits,
        CASE t.grade
            WHEN 'A+' THEN 4.0 WHEN 'A' THEN 4.0 WHEN 'A-' THEN 3.7
            WHEN 'B+' THEN 3.3 WHEN 'B' THEN 3.0 WHEN 'B-' THEN 2.7
            WHEN 'C+' THEN 2.3 WHEN 'C' THEN 2.0 WHEN 'C-' THEN 1.7
            WHEN 'D' THEN 1.0 WHEN 'F' THEN 0.0 ELSE NULL
        END AS gp,
        CASE
            WHEN t.grade IS NOT NULL AND t.grade != 'W' THEN
                CASE t.grade
                    WHEN 'A+' THEN 4.0 WHEN 'A' THEN 4.0 WHEN 'A-' THEN 3.7
                    WHEN 'B+' THEN 3.3 WHEN 'B' THEN 3.0 WHEN 'B-' THEN 2.7
                    WHEN 'C+' THEN 2.3 WHEN 'C' THEN 2.0 WHEN 'C-' THEN 1.7
                    WHEN 'D' THEN 1.0 WHEN 'F' THEN 0.0 ELSE 0
                END * c.credits
            ELSE 0
        END AS earned_points,
        CASE
            WHEN t.grade IS NOT NULL AND t.grade NOT IN ('W', 'F') THEN c.credits
            ELSE 0
        END AS gpa_credits
    FROM takes t
    JOIN course c ON c.course_id = t.course_id
),
running_totals AS (
    SELECT
        gd.*,
        SUM(gd.earned_points) OVER (
            PARTITION BY gd.student_id
            ORDER BY gd.year ASC, gd.semester ASC, gd.course_id ASC
        ) AS running_points,
        SUM(gd.gpa_credits) OVER (
            PARTITION BY gd.student_id
            ORDER BY gd.year ASC, gd.semester ASC, gd.course_id ASC
        ) AS running_credits
    FROM grade_data gd
)
SELECT
    s.student_id,
    s.s_name AS student_name,
    d.dept_name,
    s.tot_cred AS total_credits,
    rt.course_id,
    rt.course_title,
    rt.credits,
    rt.sec_id,
    rt.semester,
    rt.year,
    NVL(rt.grade, 'In Progress') AS grade,
    rt.gp AS grade_points,
    ROUND(rt.running_points / NULLIF(rt.running_credits, 0), 2) AS cumulative_gpa
FROM student s
JOIN running_totals rt ON s.student_id = rt.student_id
LEFT JOIN department d ON d.dept_id = s.dept_id;
/


-- =============================================================
-- PROCEDURE 1: get_transcript
-- Simplified to query the newly built view
-- =============================================================
CREATE OR REPLACE PROCEDURE get_transcript (
    p_student_id  IN  student.student_id%TYPE,
    p_cursor      OUT SYS_REFCURSOR
)
AS
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM   student
    WHERE  student_id = p_student_id;

    IF v_count = 0 THEN
        RAISE_APPLICATION_ERROR(-20002, 'Student ID ' || p_student_id || ' not found.');
    END IF;

    OPEN p_cursor FOR
        SELECT * FROM vw_student_transcript
        WHERE  student_id = p_student_id
        ORDER  BY year ASC, semester ASC, course_id ASC;
        
END get_transcript;
/


-- =============================================================
-- PROCEDURE 2: enroll_student
-- =============================================================
CREATE OR REPLACE PROCEDURE enroll_student (
    p_student_id IN  takes.student_id%TYPE,
    p_course_id  IN  takes.course_id%TYPE,
    p_sec_id     IN  takes.sec_id%TYPE,
    p_semester   IN  takes.semester%TYPE,
    p_year       IN  takes.year%TYPE,
    p_message    OUT VARCHAR2
)
AS
    v_already NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_already
    FROM   takes
    WHERE  student_id = p_student_id
      AND  course_id  = p_course_id
      AND  sec_id     = p_sec_id
      AND  semester   = p_semester
      AND  year       = p_year;

    IF v_already > 0 THEN
        p_message := 'ERROR: Student is already enrolled in this section.';
        RETURN;
    END IF;

    INSERT INTO takes (student_id, course_id, sec_id, semester, year, grade)
    VALUES (p_student_id, p_course_id, p_sec_id, p_semester, p_year, NULL);

    p_message := 'SUCCESS: Enrollment confirmed for ' || p_student_id ||
                 ' in ' || p_course_id || '-' || p_sec_id ||
                 ' (' || p_semester || ' ' || p_year || ').';

EXCEPTION
    WHEN OTHERS THEN
        p_message := 'ERROR: ' || SQLERRM;
        RAISE; 
END enroll_student;
/