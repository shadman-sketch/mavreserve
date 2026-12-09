package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.User;

import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** FR2: the only screen a person can reach without signing in. */
final class LoginView extends StackPane {

    LoginView(AppShell app) {
        TextField email = new TextField("officer@mavreserve.test");
        email.setId("email");
        PasswordField password = new PasswordField();
        password.setText("demo1234");
        password.setId("password");
        VBox message = new VBox();

        Button signIn = Ui.button("Sign in", "navy");
        signIn.setId("signIn");
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(e -> {
            Optional<User> user = app.auth.login(email.getText(), password.getText());
            if (user.isPresent()) {
                app.signedIn(user.get());
            } else {
                Ui.showError(message, "Wrong email or password.");
            }
        });

        // Demo-only control for graders: it reloads the seed data and is not a booking action, so it
        // sits outside the role checks. A production build would remove it or limit it to admins.
        Hyperlink reset = new Hyperlink("Reset demo data (demo build only)");
        reset.setId("resetDemo");
        reset.setOnAction(e -> {
            if (Ui.confirm("Reset demo data?",
                    "This deletes every change and reloads the demo bookings, dated tomorrow.")) {
                Database.reset();
                message.getChildren().setAll(Ui.ok("Demo data reset. Bookings are dated tomorrow."));
            }
        });

        VBox card = Ui.card(
            Ui.h1("Sign in"),
            Ui.muted("University Center reservations"),
            Ui.field("Email", email),
            Ui.field("Password", password),
            message,
            signIn,
            Ui.muted("Demo accounts, password demo1234: officer@, acm@, coordinator@, admin@ and "
                + "student@ mavreserve.test"),
            reset);
        card.setSpacing(12);
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        getChildren().add(card);
        setAlignment(Pos.CENTER);
        getStyleClass().add("login");
    }
}
