package app;

import db.DBConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX application entry point for the University Registration System GUI.
 *
 * <p>Bootstraps {@link AppContext} (which opens the Oracle JDBC connection),
 * loads {@code main.fxml}, and presents the primary stage.
 *
 * <p>Run with:
 * <pre>
 *   $env:DB_USER="system"; $env:DB_PASS="student"
 *   mvn javafx:run
 * </pre>
 */
public class UniversityApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Eagerly initialise all services (opens the DB connection).
        AppContext.getInstance();

        // Load the main shell (sidebar + content area).
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/main.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1100, 700);
        scene.getStylesheets().add(
                getClass().getResource("/css/university.css").toExternalForm());

        primaryStage.setTitle("University Registration System");
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        // Gracefully close the JDBC connection when the window is closed.
        DBConnection.getInstance().closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
