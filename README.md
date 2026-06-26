# 🎓 University Student Registration & Grade Management System

<div align="center">

![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=openjdk)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue?style=for-the-badge&logo=java)
![Oracle](https://img.shields.io/badge/Oracle-XE%2021c-red?style=for-the-badge&logo=oracle)
![Maven](https://img.shields.io/badge/Maven-3.9-purple?style=for-the-badge&logo=apachemaven)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

A full-stack university management application built with **Java 17 + JavaFX 21** on top of an **Oracle XE** database — featuring student enrollment, grade management, prerequisite enforcement via PL/SQL triggers, and a dark-themed GUI.

</div>

---

## ✨ Features

| Feature | Description |
|---|---|
| 🔍 **Student Lookup** | Search any student by ID — instantly view name, department, and earned credits |
| 📚 **Course Enrollment** | Enroll a student in a course section with atomic transaction control |
| ✏️ **Grade Submission** | Assign or update grades; the `update_student_credits` DB trigger fires automatically |
| 📜 **Academic Transcript** | Full transcript view with GPA calculation via Oracle `SYS_REFCURSOR` |
| 🛡️ **Prerequisite Enforcement** | PL/SQL compound trigger blocks enrollment if prerequisites are not met |
| 🖥️ **Dual Interface** | Both a dark-themed JavaFX GUI and a full console UI are included |

---

## 🛠️ Tech Stack

- **Language**: Java 17
- **GUI**: JavaFX 21 (FXML + CSS — dark GitHub-inspired theme)
- **Database**: Oracle XE 21c (port 1522)
- **JDBC**: ojdbc11 v23.4 — `PreparedStatement` only, no string concatenation
- **Build**: Apache Maven 3.9
- **DB Layer**: Stored procedures (`enroll_student`, `get_transcript`), compound triggers, a view (`vw_student_transcript`)

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Presentation Layer                    │
│  JavaFX GUI (ui/fx/)           Console UI (ui/)         │
│  UniversityApp + 5 Controllers  ConsoleUI (Scanner loop) │
└───────────────────┬────────────────────────┬────────────┘
                    │ calls only             │
┌───────────────────▼────────────────────────▼────────────┐
│                     Service Layer                        │
│  StudentQueryService    RegistrationService              │
│  TranscriptQueryService GradeService                     │
│                         TranscriptService                │
└───────────────────┬─────────────────────────────────────┘
                    │ calls only
┌───────────────────▼─────────────────────────────────────┐
│                       DAO Layer                          │
│  StudentDAO  EnrollmentDAO  GradeDAO  TranscriptDAO      │
└───────────────────┬─────────────────────────────────────┘
                    │
┌───────────────────▼─────────────────────────────────────┐
│              DBConnection (Singleton)                    │
│         Oracle XE · jdbc:oracle:thin:@localhost:1522/XE  │
│         autoCommit = false · transactions in service     │
└─────────────────────────────────────────────────────────┘
```

### Transaction Rules
- **DAOs** never commit or rollback — they only execute statements.
- **Service layer** owns every transaction boundary (`commit` / `rollback`).
- **RegistrationService** treats a multi-course batch as a single atomic transaction.

---

## 📁 Project Structure

```
university-registration-system/
│
├── pom.xml                          # Maven build — ojdbc11 + JavaFX 21
│
├── 01_schema_ddl.sql                # Table & view DDL
├── 02_plsql_triggers_final.sql      # Stored procedures & triggers
├── 03_sample_data.sql               # Seed data (5 students, 6 courses)
│
└── src/main/
    ├── java/
    │   ├── Main.java                # Console UI entry point  (mvn exec:java)
    │   ├── app/
    │   │   ├── AppContext.java      # Singleton service registry
    │   │   └── UniversityApp.java  # JavaFX Application      (mvn javafx:run)
    │   ├── db/
    │   │   └── DBConnection.java   # Thread-safe JDBC singleton
    │   ├── model/
    │   │   ├── Student.java
    │   │   ├── Course.java
    │   │   ├── Section.java
    │   │   ├── Enrollment.java
    │   │   └── TranscriptRow.java
    │   ├── dao/
    │   │   ├── StudentDAO.java
    │   │   ├── EnrollmentDAO.java  # Calls enroll_student stored procedure
    │   │   ├── GradeDAO.java
    │   │   └── TranscriptDAO.java  # Calls get_transcript → SYS_REFCURSOR
    │   ├── service/
    │   │   ├── StudentQueryService.java
    │   │   ├── RegistrationService.java
    │   │   ├── GradeService.java
    │   │   ├── TranscriptService.java
    │   │   └── TranscriptQueryService.java
    │   └── ui/
    │       ├── ConsoleUI.java       # 5-option Scanner menu loop
    │       └── fx/
    │           ├── MainController.java
    │           ├── StudentLookupController.java
    │           ├── EnrollController.java
    │           ├── GradeController.java
    │           └── TranscriptController.java
    └── resources/
        ├── css/university.css       # Dark GitHub-inspired theme
        └── fxml/
            ├── main.fxml
            ├── student_lookup.fxml
            ├── enroll.fxml
            ├── grade.fxml
            └── transcript.fxml
```

---

## ⚙️ Prerequisites

| Requirement | Version |
|---|---|
| Java (JDK) | 17 or higher |
| Apache Maven | 3.6 or higher |
| Oracle XE | 21c (listener on port **1522**) |
| Oracle JDBC | Pulled automatically by Maven |

> **Note**: The Oracle listener port is **1522**, not the default 1521. Verify with:
> ```sql
> SELECT * FROM v$listener_network;
> ```

---

## 🗄️ Database Setup

Run the three SQL scripts in order against your Oracle XE instance:

```sql
-- 1. Create schema (tables, views, sequences)
@01_schema_ddl.sql

-- 2. Create stored procedures and triggers
@02_plsql_triggers_final.sql

-- 3. Load sample data (optional but recommended for testing)
@03_sample_data.sql
```

### Key DB objects created

| Object | Type | Purpose |
|---|---|---|
| `student`, `course`, `section`, `takes` | Tables | Core schema |
| `vw_student_transcript` | View | Transcript with running GPA window function |
| `enroll_student` | Stored Procedure | Enrollment with OUT message parameter |
| `get_transcript` | Stored Procedure | Returns a `SYS_REFCURSOR` |
| `check_prerequisite` | Compound Trigger | Blocks enrollment if prereqs not met (ORA-20001) |
| `update_student_credits` | Trigger | Adjusts `tot_cred` on grade pass↔fail transitions |

---

## 🚀 Running the Application

### 1. Set environment credentials

```powershell
# PowerShell (Windows)
$env:DB_USER = "system"
$env:DB_PASS = "student"
```

```bash
# Bash (Linux/macOS)
export DB_USER=system
export DB_PASS=student
```

### 2. Launch the JavaFX GUI

```powershell
mvn javafx:run
```

### 3. Launch the Console UI (alternative)

```powershell
mvn exec:java
```

---

## 🖥️ GUI Screens

### Student Lookup
Search a student by ID. Displays name, department, and total earned credits in a card.

### Enroll in Course
Fill in Student ID, Course ID, Section ID, Semester, and Year.
The `check_prerequisite` trigger runs automatically — any prerequisite failure surfaces as a friendly red error message.

### Submit Grade
Select from the full grade scale (`A+` → `W`). On save, the `update_student_credits` trigger adjusts `tot_cred` automatically in the same transaction.

### Academic Transcript
Loads the full enrollment history as a colour-coded table:
- 🟢 Passing grades (A–D)
- 🔴 Failing grades (F, W)
- 🟡 In-progress enrollments

The header card shows student metadata and the overall cumulative GPA.

---

## 🔒 Security Notes

- Credentials are **never hardcoded** — they are read from environment variables at runtime.
- `.env` and `*.class` are excluded via `.gitignore`.
- All queries use `PreparedStatement` — no SQL string concatenation anywhere.
- `autoCommit` is set to `false`; every write operation is explicitly committed or rolled back by the service layer.

---

## 📊 Sample Data

The seed script includes:

| Student | Dept | Enrolled In |
|---|---|---|
| Alice Johnson (S001) | CS | CS101 ✓, MATH101 ✓, CS201 (in progress) |
| Bob Smith (S002) | CS | CS101 ✓, MATH101 ✗ (F) |
| Carol White (S003) | MATH | MATH101 ✓, MATH201 ✓ |
| David Brown (S004) | MATH | MATH101 ✓ |
| Eva Green (S005) | EE | (enrolled, no grades yet) |

---

## 🧪 Verified Test Cases

| Test | Expected | Result |
|---|---|---|
| Enroll Alice in CS201 (has CS101 prereq) | SUCCESS | ✅ |
| Enroll Bob in MATH201 (failed MATH101) | ORA-20001 BLOCKED | ✅ |
| Update grade B+ → F → A (credit trigger) | tot_cred: 7 → 4 → 7 | ✅ |
| Transcript for non-existent student | ORA-20002 friendly message | ✅ |
| Invalid grade submitted (GUI/console) | Validation error, no DB call | ✅ |

---

## 👨‍💻 Author

**Soham Pawar** — [soh4mpawar](https://github.com/soh4mpawar)

---

<div align="center">
  <sub>Built with Java 17 · JavaFX 21 · Oracle XE 21c · Maven</sub>
</div>
