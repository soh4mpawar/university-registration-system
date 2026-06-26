import ui.ConsoleUI;

/**
 * Application entry point.
 *
 * <p>Delegates entirely to {@link ConsoleUI#start()}, which owns the
 * menu loop, all service wiring, and graceful shutdown.
 *
 * <p>Run via Maven (credentials must be set in environment first):
 * <pre>
 *   $env:DB_USER="system"
 *   $env:DB_PASS="student"
 *   mvn compile exec:java
 * </pre>
 */
public class Main {

    public static void main(String[] args) {
        new ConsoleUI().start();
    }
}
