package main;

import dao.TranscriptDAO;
import db.DBConnection;
import service.TranscriptService;

import java.sql.SQLException;

/**
 * Main – Application entry point.
 *
 * <p>Smoke-tests TranscriptService across four scenarios:
 * <ol>
 *   <li>Alice (S001)       – two graded courses + one in-progress.</li>
 *   <li>David (S004)       – single graded course (MATH101).</li>
 *   <li>Eva (S005)         – no enrollment records → "No records found."</li>
 *   <li>Non-existent XXXX  – ORA-20002 SQLException caught.</li>
 * </ol>
 * Also calls getLatestCumulativeGpa() for Alice and Eva.
 *
 * <p>Run via Maven:
 * <pre>
 *   $env:DB_USER="system"; $env:DB_PASS="student"; mvn compile exec:java
 * </pre>
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("  University Student Registration System");
        System.out.println("  TranscriptService Verification");
        System.out.println("=================================================\n");

        TranscriptService service = new TranscriptService(new TranscriptDAO());

        // ---------------------------------------------------------------
        // Test 1: Alice (S001) – full transcript with GPA calculation
        // ---------------------------------------------------------------
        printAndGet(service, "S001");

        // ---------------------------------------------------------------
        // Test 2: David (S004) – single-course transcript
        // ---------------------------------------------------------------
        printAndGet(service, "S004");

        // ---------------------------------------------------------------
        // Test 3: Eva (S005) – exists but has no enrollment records
        // ---------------------------------------------------------------
        printAndGet(service, "S005");

        // ---------------------------------------------------------------
        // Test 4: Non-existent student – ORA-20002
        // ---------------------------------------------------------------
        System.out.println("\n--- Transcript for XXXX (non-existent) ---");
        try {
            service.printTranscript("XXXX");
        } catch (SQLException e) {
            System.out.println("  SQLException (expected ORA-20002): "
                    + e.getMessage().trim().lines().findFirst().orElse(""));
        }

        DBConnection.getInstance().closeConnection();

        System.out.println("\n=================================================");
        System.out.println("  TranscriptService verification complete.");
        System.out.println("=================================================");
    }

    /** Prints the full transcript and then the GPA summary line. */
    private static void printAndGet(TranscriptService service, String studentId) {
        System.out.println();
        try {
            service.printTranscript(studentId);
            double gpa = service.getLatestCumulativeGpa(studentId);
            System.out.printf("  [getLatestCumulativeGpa] -> %.2f%n%n", gpa);
        } catch (SQLException e) {
            System.err.println("  Error: " + e.getMessage());
        }
    }
}
