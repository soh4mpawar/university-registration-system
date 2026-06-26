package ui;

import dao.EnrollmentDAO;
import dao.GradeDAO;
import dao.StudentDAO;
import dao.TranscriptDAO;
import db.DBConnection;
import model.Student;
import service.GradeService;
import service.RegistrationService;
import service.RegistrationService.EnrollmentRequest;
import service.TranscriptService;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * ConsoleUI – Interactive menu-driven front-end for the University
 * Student Registration &amp; Grade Management system.
 *
 * <p>Wires together all DAOs and service objects and exposes them through
 * a numbered Scanner loop.  All {@link SQLException}s and other runtime
 * errors are caught here and displayed as friendly, single-line messages;
 * raw stack traces are never shown to the user.
 *
 * <h2>Menu options</h2>
 * <ol>
 *   <li>Look up student by ID</li>
 *   <li>Enroll student in a course</li>
 *   <li>Submit / update a grade</li>
 *   <li>View full transcript</li>
 *   <li>Exit</li>
 * </ol>
 */
public class ConsoleUI {

    // ------------------------------------------------------------------
    // UI constants
    // ------------------------------------------------------------------

    private static final int    MENU_WIDTH = 52;
    private static final String BORDER     = "=".repeat(MENU_WIDTH);
    private static final String THIN       = "-".repeat(MENU_WIDTH);

    // ------------------------------------------------------------------
    // Dependencies
    // ------------------------------------------------------------------

    private final Scanner             scanner;
    private final StudentDAO          studentDAO;
    private final RegistrationService registrationService;
    private final GradeService        gradeService;
    private final TranscriptService   transcriptService;

    // ------------------------------------------------------------------
    // Constructor – wires all dependencies
    // ------------------------------------------------------------------

    /**
     * Initialises the UI and constructs all DAO and service objects
     * using constructor injection.
     */
    public ConsoleUI() {
        this.scanner             = new Scanner(System.in);
        this.studentDAO          = new StudentDAO();
        this.registrationService = new RegistrationService(new EnrollmentDAO());
        this.gradeService        = new GradeService(new GradeDAO());
        this.transcriptService   = new TranscriptService(new TranscriptDAO());
    }

    // ------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------

    /**
     * Starts the interactive menu loop.  Runs until the user selects
     * option 5 (Exit) or presses Ctrl-C.
     */
    public void start() {
        printBanner();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readMenuChoice();

            switch (choice) {
                case 1  -> handleLookupStudent();
                case 2  -> handleEnrollStudent();
                case 3  -> handleSubmitGrade();
                case 4  -> handleViewTranscript();
                case 5  -> running = false;
                default -> printError("Invalid choice. Please enter a number from 1 to 5.");
            }
        }

        exit();
    }

    // ------------------------------------------------------------------
    // Menu handlers
    // ------------------------------------------------------------------

    /**
     * Option 1 – Look up a student by their primary key and display
     * their name, department, and total earned credits.
     */
    private void handleLookupStudent() {
        printSectionHeader("Look Up Student");
        String studentId = prompt("  Student ID: ");
        if (studentId.isEmpty()) { printError("Student ID cannot be blank."); return; }

        try {
            Optional<Student> result = studentDAO.findById(studentId);
            if (result.isPresent()) {
                Student s = result.get();
                System.out.println();
                System.out.println("  " + THIN);
                System.out.printf ("  Student ID : %s%n",  s.getStudentId());
                System.out.printf ("  Name       : %s%n",  s.getName());
                System.out.printf ("  Department : %s%n",  s.getDeptId());
                System.out.printf ("  Credits    : %d%n",  s.getTotCred());
                System.out.println("  " + THIN);
            } else {
                printError("No student found with ID: " + studentId);
            }
        } catch (SQLException e) {
            printError("Database error: " + friendlyMessage(e));
        }
    }

    /**
     * Option 2 – Enroll a student in a single course section.
     * Delegates to {@link RegistrationService} so the enrollment is
     * atomic and prerequisite checking fires via the DB trigger.
     */
    private void handleEnrollStudent() {
        printSectionHeader("Enroll Student in Course");

        String studentId = prompt("  Student ID  : ");
        if (studentId.isEmpty()) { printError("Student ID cannot be blank."); return; }

        String courseId = prompt("  Course ID   : ");
        if (courseId.isEmpty()) { printError("Course ID cannot be blank."); return; }

        String secId = prompt("  Section ID  : ");
        if (secId.isEmpty()) { printError("Section ID cannot be blank."); return; }

        String semester = prompt("  Semester    : [Fall/Spring/Summer/Winter] ");
        if (semester.isEmpty()) { printError("Semester cannot be blank."); return; }

        int year = readYear("  Year        : ");
        if (year == -1) return; // invalid year — error already printed

        try {
            List<String> messages = registrationService.enrollStudentInCourses(
                    studentId,
                    List.of(new EnrollmentRequest(courseId, secId, semester, year))
            );
            System.out.println();
            messages.forEach(m -> System.out.println("  >> " + m));
            System.out.println();
        } catch (SQLException e) {
            printError("Database error: " + friendlyMessage(e));
        }
    }

    /**
     * Option 3 – Submit or update a grade for an existing enrollment.
     * Calls {@link GradeService} which validates the grade value and
     * commits; the {@code update_student_credits} trigger adjusts
     * {@code tot_cred} automatically.
     */
    private void handleSubmitGrade() {
        printSectionHeader("Submit / Update Grade");

        String studentId = prompt("  Student ID  : ");
        if (studentId.isEmpty()) { printError("Student ID cannot be blank."); return; }

        String courseId = prompt("  Course ID   : ");
        if (courseId.isEmpty()) { printError("Course ID cannot be blank."); return; }

        String secId = prompt("  Section ID  : ");
        if (secId.isEmpty()) { printError("Section ID cannot be blank."); return; }

        String semester = prompt("  Semester    : [Fall/Spring/Summer/Winter] ");
        if (semester.isEmpty()) { printError("Semester cannot be blank."); return; }

        int year = readYear("  Year        : ");
        if (year == -1) return;

        String grade = prompt("  Grade       : [A+/A/A-/B+/B/B-/C+/C/C-/D/F/W] ");
        if (grade.isEmpty()) { printError("Grade cannot be blank."); return; }

        String result = gradeService.submitGrade(
                studentId, courseId, secId, semester, year, grade);

        System.out.println();
        System.out.println("  >> " + result);
        System.out.println();
    }

    /**
     * Option 4 – Retrieve and print the full academic transcript for a
     * student via {@link TranscriptService#printTranscript}.
     */
    private void handleViewTranscript() {
        printSectionHeader("View Full Transcript");
        String studentId = prompt("  Student ID: ");
        if (studentId.isEmpty()) { printError("Student ID cannot be blank."); return; }

        System.out.println();
        try {
            transcriptService.printTranscript(studentId);
        } catch (SQLException e) {
            printError("Database error: " + friendlyMessage(e));
        }
        System.out.println();
    }

    // ------------------------------------------------------------------
    // Display helpers
    // ------------------------------------------------------------------

    /** Prints the application banner on startup. */
    private void printBanner() {
        System.out.println();
        System.out.println("  " + BORDER);
        System.out.println("    University Student Registration System");
        System.out.println("    Grade Management Console  v1.0");
        System.out.println("  " + BORDER);
        System.out.println();
    }

    /** Prints the numbered main menu. */
    private void printMenu() {
        System.out.println("  " + BORDER);
        System.out.println("    MAIN MENU");
        System.out.println("  " + THIN);
        System.out.println("    1.  Look up student by ID");
        System.out.println("    2.  Enroll student in a course");
        System.out.println("    3.  Submit / update a grade");
        System.out.println("    4.  View full transcript");
        System.out.println("    5.  Exit");
        System.out.println("  " + BORDER);
    }

    /** Prints a titled section header for each operation. */
    private void printSectionHeader(String title) {
        System.out.println();
        System.out.println("  " + THIN);
        System.out.printf ("  [ %s ]%n", title);
        System.out.println("  " + THIN);
    }

    /** Prints a user-friendly error line (no stack trace). */
    private void printError(String message) {
        System.out.println();
        System.out.println("  [ERROR] " + message);
        System.out.println();
    }

    /** Gracefully shuts down the application. */
    private void exit() {
        System.out.println();
        System.out.println("  " + BORDER);
        System.out.println("    Goodbye! Closing database connection...");
        DBConnection.getInstance().closeConnection();
        System.out.println("  " + BORDER);
        System.out.println();
        scanner.close();
    }

    // ------------------------------------------------------------------
    // Input helpers
    // ------------------------------------------------------------------

    /**
     * Prints a prompt and reads a trimmed, non-null line from stdin.
     * Returns an empty string if the user presses Enter with no input.
     */
    private String prompt(String promptText) {
        System.out.print(promptText);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    /**
     * Reads the menu choice from stdin.  Consumes and ignores non-integer
     * input, returning {@code -1} so the switch falls to the default case.
     */
    private int readMenuChoice() {
        System.out.print("\n  Enter choice [1-5]: ");
        String line = scanner.hasNextLine() ? scanner.nextLine().trim() : "0";
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Prompts for a four-digit year and returns the parsed integer.
     * Returns {@code -1} and prints an error if the input is not numeric.
     */
    private int readYear(String promptText) {
        String line = prompt(promptText);
        try {
            int y = Integer.parseInt(line);
            if (y < 1900 || y > 2100) {
                printError("Year must be between 1900 and 2100.");
                return -1;
            }
            return y;
        } catch (NumberFormatException e) {
            printError("'" + line + "' is not a valid year. Please enter a four-digit number.");
            return -1;
        }
    }

    /**
     * Extracts the most useful single-line message from a
     * {@link SQLException}, stripping ORA error codes for end-users.
     *
     * @param e the exception to summarise
     * @return a clean, readable error message
     */
    private String friendlyMessage(SQLException e) {
        String raw = e.getMessage();
        if (raw == null) return "Unknown database error.";

        // Strip leading "ORA-NNNNN: " prefix for a cleaner display.
        String firstLine = raw.trim().lines().findFirst().orElse(raw);
        if (firstLine.matches("ORA-\\d+:.*")) {
            return firstLine.replaceFirst("ORA-\\d+:\\s*", "");
        }
        return firstLine;
    }
}
