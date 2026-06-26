-- =============================================================
-- FILE: 03_sample_data.sql
-- PROJECT: University Student Registration & Grade Management
-- STEP: Run this THIRD. Populates tables for testing.
-- =============================================================

-- Departments
INSERT INTO department VALUES ('CS',   'Computer Science', 'Taylor', 100000);
INSERT INTO department VALUES ('EE',   'Electrical Eng.',  'Edison',  85000);
INSERT INTO department VALUES ('MATH', 'Mathematics',      'Newton',  70000);
INSERT INTO department VALUES ('PHY',  'Physics',          'Bohr',    75000);

-- Time Slots
INSERT INTO time_slot VALUES ('A', 'M', 8, 0, 9, 0);
INSERT INTO time_slot VALUES ('A', 'W', 8, 0, 9, 0);
INSERT INTO time_slot VALUES ('A', 'F', 8, 0, 9, 0);
INSERT INTO time_slot VALUES ('B', 'T', 10, 0, 11, 30);
INSERT INTO time_slot VALUES ('B', 'R', 10, 0, 11, 30);
INSERT INTO time_slot VALUES ('C', 'M', 14, 0, 15, 0);
INSERT INTO time_slot VALUES ('C', 'W', 14, 0, 15, 0);

-- Courses
INSERT INTO course VALUES ('CS101', 'Intro to Programming',   'CS',   3);
INSERT INTO course VALUES ('CS201', 'Data Structures',        'CS',   3);
INSERT INTO course VALUES ('CS301', 'Database Systems',       'CS',   3);
INSERT INTO course VALUES ('CS401', 'Software Engineering',   'CS',   3);
INSERT INTO course VALUES ('MATH101','Calculus I',            'MATH', 4);
INSERT INTO course VALUES ('MATH201','Calculus II',           'MATH', 4);
INSERT INTO course VALUES ('EE101', 'Circuit Analysis',       'EE',   3);

-- Prerequisites
-- CS201 requires CS101
INSERT INTO prereq VALUES ('CS201', 'CS101');
-- CS301 requires CS201
INSERT INTO prereq VALUES ('CS301', 'CS201');
-- CS401 requires CS301
INSERT INTO prereq VALUES ('CS401', 'CS301');
-- MATH201 requires MATH101
INSERT INTO prereq VALUES ('MATH201', 'MATH101');

-- Sections (Spring 2025)
INSERT INTO section VALUES ('CS101',  '1', 'Spring', 2025, 'Taylor', '101', 'A');
INSERT INTO section VALUES ('CS201',  '1', 'Spring', 2025, 'Taylor', '102', 'B');
INSERT INTO section VALUES ('CS301',  '1', 'Spring', 2025, 'Taylor', '201', 'C');
INSERT INTO section VALUES ('MATH101','1', 'Spring', 2025, 'Newton', '101', 'A');
INSERT INTO section VALUES ('MATH201','1', 'Spring', 2025, 'Newton', '102', 'B');
INSERT INTO section VALUES ('EE101',  '1', 'Spring', 2025, 'Edison', '101', 'C');
-- Sections (Fall 2025)
INSERT INTO section VALUES ('CS101',  '1', 'Fall',   2025, 'Taylor', '101', 'A');
INSERT INTO section VALUES ('CS201',  '1', 'Fall',   2025, 'Taylor', '102', 'B');
INSERT INTO section VALUES ('CS401',  '1', 'Fall',   2025, 'Taylor', '301', 'C');
INSERT INTO section VALUES ('MATH101','1', 'Fall',   2025, 'Newton', '101', 'A');

-- Students
INSERT INTO student VALUES ('S001', 'Alice Johnson',  'CS',   0);
INSERT INTO student VALUES ('S002', 'Bob Smith',      'CS',   0);
INSERT INTO student VALUES ('S003', 'Carol White',    'EE',   0);
INSERT INTO student VALUES ('S004', 'David Brown',    'MATH', 0);
INSERT INTO student VALUES ('S005', 'Eva Davis',      'CS',   0);

-- Enrollments & Grades (Past semester - Spring 2025)
-- Alice passed CS101 and MATH101
INSERT INTO takes VALUES ('S001', 'CS101',  '1', 'Spring', 2025, 'A');
INSERT INTO takes VALUES ('S001', 'MATH101','1', 'Spring', 2025, 'B+');
-- Bob passed CS101, failed MATH101
INSERT INTO takes VALUES ('S002', 'CS101',  '1', 'Spring', 2025, 'B');
INSERT INTO takes VALUES ('S002', 'MATH101','1', 'Spring', 2025, 'F');
-- Carol passed EE101
INSERT INTO takes VALUES ('S003', 'EE101',  '1', 'Spring', 2025, 'A-');
-- David passed MATH101
INSERT INTO takes VALUES ('S004', 'MATH101','1', 'Spring', 2025, 'A');

-- NOTE: tot_cred is 0 because grades were inserted directly.
-- In the real app, grades are UPDATED (not inserted), which fires the trigger.
-- Manually sync for demo data:
UPDATE student SET tot_cred = 7 WHERE student_id = 'S001'; -- CS101(3) + MATH101(4)
UPDATE student SET tot_cred = 3 WHERE student_id = 'S002'; -- CS101(3) only (MATH101=F)
UPDATE student SET tot_cred = 3 WHERE student_id = 'S003'; -- EE101(3)
UPDATE student SET tot_cred = 4 WHERE student_id = 'S004'; -- MATH101(4)

COMMIT;

-- =============================================================
-- QUICK VERIFICATION QUERIES
-- Run these after inserting data to confirm everything is set up.
-- =============================================================

-- Check all students
SELECT student_id, s_name, dept_id, tot_cred FROM student ORDER BY student_id;

-- Check all courses and prerequisites
SELECT c.course_id, c.title, c.credits, p.prereq_id
FROM   course c
LEFT JOIN prereq p ON p.course_id = c.course_id
ORDER  BY c.course_id;

-- Check Alice's transcript (should show CS101 and MATH101)
SELECT t.course_id, c.title, t.semester, t.year, t.grade
FROM   takes t JOIN course c ON c.course_id = t.course_id
WHERE  t.student_id = 'S001';

-- TEST prerequisite trigger:
-- This should SUCCEED (Alice passed CS101, so she can take CS201)
-- INSERT INTO takes VALUES ('S001','CS201','1','Fall',2025, NULL);

-- This should FAIL (Bob failed MATH101, so he cannot take MATH201)
-- INSERT INTO takes VALUES ('S002','MATH201','1','Fall',2025, NULL);

SELECT 'Sample data loaded successfully.' AS status FROM dual;
