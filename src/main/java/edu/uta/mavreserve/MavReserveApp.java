package edu.uta.mavreserve;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.service.ServiceException;
import edu.uta.mavreserve.ui.AppShell;

import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * MavReserve: University Center room and event reservations.
 *
 * Layers (same as the architecture slide):
 *   ui/        JavaFX screens
 *   service/   AuthService, ConflictChecker, NotificationService, ReportGenerator, ReservationService
 *   model/     the 11 entity classes
 *   db/        Apache Derby (embedded SQL database, 12 tables from schema.sql)
 *
 * Start it with Main (or this class). Pass --reset to wipe the data and reload the demo bookings.
 */
public class MavReserveApp extends Application {

    @Override
    public void init() {
        List<String> args = getParameters().getRaw();
        Database.open(args.contains("--reset"));
    }

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> Platform.runLater(() -> showError(e)));
        AppShell shell = new AppShell(stage);
        Scene scene = new Scene(shell.root(), 1240, 820);
        scene.getStylesheets().add(MavReserveApp.class.getResource("mavreserve.css").toExternalForm());
        stage.setTitle("MavReserve \u2014 UTA University Center reservations");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.setScene(scene);
        shell.showLogin();
        stage.show();
    }

    @Override
    public void stop() {
        Database.close();
    }

    private static void showError(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && !(root instanceof ServiceException)) {
            root = root.getCause();
        }
        Alert a = new Alert(Alert.AlertType.ERROR, String.valueOf(root.getMessage()));
        a.setTitle("MavReserve");
        a.setHeaderText(root instanceof ServiceException ? "That can't be done" : "Something went wrong");
        a.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
