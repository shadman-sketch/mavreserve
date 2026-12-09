package edu.uta.mavreserve;

/**
 * Entry point. A plain class that starts the JavaFX app, so the program also runs
 * from IDEs that put JavaFX on the class path instead of the module path.
 */
public final class Main {

    private Main() { }

    public static void main(String[] args) {
        try {
            Class.forName("javafx.application.Application");
        } catch (ClassNotFoundException e) {
            System.err.println("JavaFX was not found. Run with --module-path <path to javafx-sdk>/lib "
                + "--add-modules javafx.controls (see README.md).");
            System.exit(1);
        }
        javafx.application.Application.launch(MavReserveApp.class, args);
    }
}
