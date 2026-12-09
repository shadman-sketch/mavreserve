package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.model.User;
import edu.uta.mavreserve.model.User.Role;
import edu.uta.mavreserve.service.AuthService;
import edu.uta.mavreserve.service.ConflictChecker;
import edu.uta.mavreserve.service.NotificationService;
import edu.uta.mavreserve.service.ReportGenerator;
import edu.uta.mavreserve.service.ReservationService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/**
 * The window frame: top bar with the screens the signed-in role may use (FR4),
 * and the current screen underneath. Screens are swapped in the centre.
 */
public final class AppShell {

    final AuthService auth = new AuthService();
    final NotificationService notifications = new NotificationService();
    final ReservationService reservations = new ReservationService(new ConflictChecker(), notifications);
    final ReportGenerator reports = new ReportGenerator();

    private final Stage stage;
    private final BorderPane root = new BorderPane();
    private final HBox nav = new HBox(4);
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Map<String, ToggleButton> navButtons = new LinkedHashMap<>();

    public AppShell(Stage stage) {
        this.stage = stage;
        root.getStyleClass().add("app");
    }

    public Parent root() {
        return root;
    }

    Stage stage() {
        return stage;
    }

    User user() {
        return auth.current();
    }

    public void showLogin() {
        auth.logout();
        root.setTop(null);
        navButtons.clear();
        root.setCenter(new LoginView(this));
    }

    void signedIn(User user) {
        root.setTop(topBar(user));
        Map<String, Supplier<Node>> screens = screensFor(user.getRole());
        nav.getChildren().clear();
        navButtons.clear();
        for (Map.Entry<String, Supplier<Node>> e : screens.entrySet()) {
            ToggleButton b = new ToggleButton(e.getKey());
            b.getStyleClass().add("nav-button");
            b.setToggleGroup(navGroup);
            b.setOnAction(ev -> {
                b.setSelected(true);
                show(e.getValue().get());
            });
            navButtons.put(e.getKey(), b);
            nav.getChildren().add(b);
        }
        open(screens.keySet().iterator().next());
    }

    /** Open a top-level screen by its menu name, e.g. "My reservations". */
    void open(String screen) {
        ToggleButton b = navButtons.get(screen);
        if (b != null) {
            b.fire();
        }
    }

    /** Show any screen in the content area. */
    void show(Node view) {
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("content");
        root.setCenter(scroll);
    }

    private Map<String, Supplier<Node>> screensFor(Role role) {
        Map<String, Supplier<Node>> m = new LinkedHashMap<>();
        switch (role) {
            case OFFICER:
                m.put("Find a room", () -> new FindRoomView(this));
                m.put("My reservations", () -> new MyReservationsView(this));
                m.put("Master calendar", () -> new MasterCalendarView(this));
                break;
            case COORDINATOR:
                m.put("Request queue", () -> new RequestQueueView(this));
                m.put("Master calendar", () -> new MasterCalendarView(this));
                m.put("Reports", () -> new ReportsView(this));
                break;
            case ADMIN:
                m.put("Reports", () -> new ReportsView(this));
                m.put("All reservations", () -> new RequestQueueView(this));
                m.put("Master calendar", () -> new MasterCalendarView(this));
                break;
            default:
                m.put("Master calendar", () -> new MasterCalendarView(this));
                break;
        }
        return m;
    }

    private HBox topBar(User user) {
        Label logo = new Label("M");
        logo.getStyleClass().add("logo");
        Label brand = new Label("MavReserve");
        brand.getStyleClass().add("brand");
        HBox brandBox = new HBox(10, logo, brand);
        brandBox.setAlignment(Pos.CENTER_LEFT);

        Label who = new Label(user.getFullName() + " \u00b7 " + user.getRole().label());
        who.getStyleClass().add("who");
        Hyperlink signOut = new Hyperlink("Sign out");
        signOut.setId("signOut");
        signOut.setOnAction(e -> showLogin());

        HBox bar = new HBox(18, brandBox, nav, Ui.spacer(), who, signOut);
        bar.getStyleClass().add("top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }
}
