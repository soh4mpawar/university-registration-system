package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection – Thread-safe Singleton JDBC connection manager.
 *
 * <p>Design notes:
 * <ul>
 *   <li>Uses the <em>Initialization-on-Demand Holder</em> (Bill Pugh) idiom
 *       so that the instance is created lazily, exactly once, without any
 *       explicit synchronization overhead on {@link #getConnection()}.</li>
 *   <li>The single {@link Connection} is created in the private constructor.
 *       {@code autoCommit} is explicitly disabled so that every database
 *       operation in the application layer requires a deliberate
 *       {@code commit()} or {@code rollback()}.</li>
 *   <li>Credentials are read from the environment variables
 *       {@code DB_USER} and {@code DB_PASS} so that no passwords are
 *       hard-coded in source control.</li>
 * </ul>
 *
 * <p><b>Environment variables required before running:</b>
 * <pre>
 *   DB_USER=&lt;oracle-username&gt;
 *   DB_PASS=&lt;oracle-password&gt;
 * </pre>
 *
 * <p><b>JDBC URL:</b> {@value #JDBC_URL}
 */
public final class DBConnection {

    // ------------------------------------------------------------------
    // Constants
    // ------------------------------------------------------------------

    /** Oracle XE thin-driver URL (localhost – Oracle 21c XE listener on port 1522). */
    private static final String JDBC_URL =
            "jdbc:oracle:thin:@localhost:1522/XE";

    /** Environment variable name for the Oracle schema / username. */
    private static final String ENV_USER = "DB_USER";

    /** Environment variable name for the Oracle password. */
    private static final String ENV_PASS = "DB_PASS";

    // ------------------------------------------------------------------
    // State
    // ------------------------------------------------------------------

    /** The single managed JDBC connection for this JVM process. */
    private Connection connection;

    // ------------------------------------------------------------------
    // Private constructor – called exactly once by the Holder
    // ------------------------------------------------------------------

    /**
     * Reads credentials from environment variables, opens the JDBC
     * connection, and configures {@code autoCommit = false}.
     *
     * @throws ExceptionInInitializerError if credentials are missing or
     *         the database cannot be reached.
     */
    private DBConnection() {
        String user = System.getenv(ENV_USER);
        String pass = System.getenv(ENV_PASS);

        if (user == null || user.isBlank()) {
            throw new ExceptionInInitializerError(
                "Missing environment variable: " + ENV_USER +
                ". Set it before starting the application.");
        }
        if (pass == null) {                      // allow empty password
            throw new ExceptionInInitializerError(
                "Missing environment variable: " + ENV_PASS +
                ". Set it before starting the application.");
        }

        try {
            /*
             * DriverManager locates oracle.jdbc.OracleDriver automatically
             * via the Service Loader (META-INF/services) bundled in ojdbc11.
             * No Class.forName() call is needed with JDBC 4.0+.
             */
            connection = DriverManager.getConnection(JDBC_URL, user, pass);

            // Disable auto-commit: every write operation must be explicitly
            // committed or rolled back by the calling service layer.
            connection.setAutoCommit(false);

            System.out.println("[DBConnection] Connection OK – connected to " + JDBC_URL);

        } catch (SQLException e) {
            throw new ExceptionInInitializerError(
                "[DBConnection] Failed to establish database connection: " +
                e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Initialization-on-Demand Holder (thread-safe lazy singleton)
    // ------------------------------------------------------------------

    /**
     * Inner static holder class. The JVM guarantees that this class is
     * loaded and {@code INSTANCE} is initialized only when
     * {@link #getInstance()} is first called, providing thread-safe
     * lazy initialization without synchronization.
     */
    private static final class Holder {
        private static final DBConnection INSTANCE = new DBConnection();
    }

    /**
     * Returns the singleton {@link DBConnection} instance.
     * On the very first call the private constructor runs, opens the
     * connection, and prints "Connection OK".
     *
     * @return the singleton DBConnection
     */
    public static DBConnection getInstance() {
        return Holder.INSTANCE;
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Returns the live {@link Connection}.  Callers should <em>not</em>
     * close this connection directly; use {@link #closeConnection()} instead.
     *
     * <p>If the connection was closed unexpectedly (e.g. due to a network
     * blip), this method attempts to re-open it transparently.
     *
     * @return a valid, open {@link Connection} with {@code autoCommit=false}
     * @throws SQLException if the connection cannot be re-opened
     */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            System.out.println("[DBConnection] Re-opening closed connection...");

            String user = System.getenv(ENV_USER);
            String pass = System.getenv(ENV_PASS);

            connection = DriverManager.getConnection(JDBC_URL, user, pass);
            connection.setAutoCommit(false);

            System.out.println("[DBConnection] Connection restored.");
        }
        return connection;
    }

    /**
     * Gracefully closes the managed JDBC connection.
     * Any uncommitted transaction is rolled back automatically by the
     * Oracle driver when the connection closes.
     *
     * <p>Safe to call multiple times; subsequent calls are no-ops.
     */
    public void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                    System.out.println("[DBConnection] Connection closed.");
                }
            } catch (SQLException e) {
                System.err.println("[DBConnection] Warning – error while closing connection: "
                        + e.getMessage());
            } finally {
                connection = null;
            }
        }
    }
}
