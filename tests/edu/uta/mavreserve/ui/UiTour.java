package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.MavReserveApp;
import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.Reservation;
import java.io.File;
import java.util.concurrent.*;
import javafx.application.*;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/**
 * Automated walkthrough of the JavaFX screens. It opens the real window, clicks through
 * the whole demo (officer request, coordinator conflict resolution, calendar, work order,
 * reports, admin and student views), checks what each screen shows, and saves a
 * screenshot of every screen to build/ui-tour/.
 *
 * Run with ./run-tests.sh --ui (needs a display; takes about a minute).
 */
public class UiTour extends Application {
    static Scene scene; static Stage stage; static AppShell shell;
    static final String OUT = System.getProperty("tour.out", "build/ui-tour");

    public static void main(String[] a) { launch(a); }

    @Override public void start(Stage s) {
        System.setProperty("mavreserve.data", "build/ui-tour-data");
        Database.open(true);
        stage = s; shell = new AppShell(s);
        scene = new Scene(shell.root(), 1240, 860);
        scene.getStylesheets().add(MavReserveApp.class.getResource("mavreserve.css").toExternalForm());
        s.setScene(scene); shell.showLogin(); s.show();
        new Thread(UiTour::tour).start();
    }

    static void fx(Runnable r) {
        CompletableFuture<Void> f = new CompletableFuture<>();
        Platform.runLater(() -> { try { r.run(); f.complete(null); } catch (Throwable t) { f.completeExceptionally(t); } });
        try { f.get(10, TimeUnit.SECONDS); Thread.sleep(350); } catch (Exception e) { throw new RuntimeException(e); }
    }
    static Node byId(String id) { Node n = scene.lookup("#" + id); if (n == null) throw new IllegalStateException("no #" + id); return n; }
    static void click(String id) { fx(() -> ((ButtonBase) byId(id)).fire()); }
    static void type(String id, String text) { fx(() -> ((TextInputControl) byId(id)).setText(text)); }
    static void nav(String text) { fx(() -> scene.getRoot().lookupAll(".nav-button").stream().map(n -> (ToggleButton) n)
        .filter(b -> b.getText().equals(text)).findFirst().orElseThrow().fire()); }
    static void clickText(String text) { fx(() -> find(scene.getRoot(), text).fire()); }
    static ButtonBase find(Node n, String text) {
        if (n instanceof ButtonBase && text.equals(((ButtonBase) n).getText()) && n.isVisible()) return (ButtonBase) n;
        if (n instanceof Parent) for (Node c : ((Parent) n).getChildrenUnmodifiable()) { ButtonBase b = find(c, text); if (b != null) return b; }
        if (n instanceof TableView) { /* cells are children */ }
        return null;
    }
    static void shot(String name) { fx(() -> { try { ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png", new File(OUT, name + ".png")); } catch (Exception e) { throw new RuntimeException(e); } }); System.out.println("shot " + name); }
    static void login(String email) { type("email", email); type("password", "demo1234"); click("signIn"); }
    static String text(Node root) { StringBuilder sb = new StringBuilder(); collect(root, sb); return sb.toString(); }
    static void collect(Node n, StringBuilder sb) { if (n instanceof Labeled) sb.append(((Labeled) n).getText()).append(" | "); if (n instanceof Parent) for (Node c : ((Parent) n).getChildrenUnmodifiable()) collect(c, sb); }
    static void expect(String contains, String what) { String[] t = new String[1]; fx(() -> t[0] = text(scene.getRoot())); if (!t[0].contains(contains)) throw new AssertionError(what + ": missing '" + contains + "'"); System.out.println("ok  " + what); }

    @SuppressWarnings("unchecked")
    static void tour() {
        try {
            new File(OUT).mkdirs();
            Thread.sleep(800);
            shot("01-login");
            type("password", "nope"); click("signIn"); expect("Wrong email or password", "bad password shows error"); shot("01b-login-error");
            login("officer@mavreserve.test");
            expect("Rio Grande Ballroom", "search ran on open"); expect("Approved for Homecoming Committee Setup (7:00 AM", "ballroom shows approved booking");
            shot("02-find-room");
            int guadalupe = shell.reservations.rooms().stream().filter(r -> r.getName().startsWith("Guadalupe")).findFirst().get().getId();
            click("request-" + guadalupe);
            type("eventTitle", "Eid Dinner"); fx(() -> ((ComboBox<String>) byId("eventType")).setValue("Cultural"));
            type("attendance", "80"); type("furniture", "10 round tables, 80 chairs"); type("av", "Projector, 2 microphones"); type("catering", "Maverick Catering");
            shot("03-request-form");
            type("attendance", "500"); click("submit"); expect("holds up to 90 people", "over-capacity error on form"); type("attendance", "80");
            click("submit"); expect("waiting for a facility coordinator", "request submitted"); expect("Printable work order for the coordinator", "workflow line names the printable work order"); shot("04-submitted");
            click("seeMine"); expect("Eid Dinner", "my reservations lists the new request"); shot("05-my-reservations");
            click("signOut"); login("coordinator@mavreserve.test");
            expect("Conflict", "queue flags conflict"); shot("06-queue");
            int hack = shell.reservations.listFor(shell.user()).stream().filter(r -> r.getEventTitle().equals("Hackathon Kickoff")).findFirst().get().getId();
            int eid = shell.reservations.listFor(shell.user()).stream().filter(r -> r.getEventTitle().equals("Eid Dinner")).findFirst().get().getId();
            click("review-" + hack); expect("Scheduling conflict", "review shows conflict"); shot("07-review-conflict");
            click("approve"); expect("Pick an alternate room", "double booking blocked"); shot("08-approve-blocked");
            fx(() -> ((ComboBox<?>) byId("alternate")).getSelectionModel().select(1));
            type("note", "The ballroom is held for Homecoming setup that morning, so I moved you to Palo Duro Lounge for the same hours.");
            shot("08b-alternate-chosen");
            click("approve"); expect("Request queue", "back on queue after approve");
            click("review-" + eid); click("approve");
            shot("09-queue-after");
            nav("Master calendar"); expect("Palo Duro Lounge", "calendar"); shot("10-calendar");
            nav("Request queue"); click("workOrder-" + eid); expect("Maverick Catering", "work order carries officer's setup"); shot("11-work-order");
            nav("Reports"); expect("Avg. decision turnaround", "reports"); shot("12-reports");
            // A room that closes after a request is filed: the review screen must still let the coordinator act.
            Reservation bso = shell.reservations.listFor(shell.user()).stream().filter(r -> r.getEventTitle().equals("BSO General Meeting")).findFirst().get();
            Database.update("INSERT INTO room_closures (room_id, start_date, end_date, reason) VALUES (?,?,?,?)",
                bso.getRoomId(), java.sql.Date.valueOf(bso.getStart().toLocalDate()), java.sql.Date.valueOf(bso.getStart().toLocalDate()), "Carpet cleaning");
            nav("Request queue"); expect("Room closed", "queue flags the closed room"); shot("12b-queue-room-closed");
            click("review-" + bso.getId()); expect("is closed", "review shows the closure reason");
            fx(() -> { if (((ComboBox<?>) byId("alternate")).getValue() == null) throw new AssertionError("no alternate preselected"); });
            System.out.println("ok  alternate picker shown and preselected for a closure-only problem"); shot("12c-review-room-closed");
            click("approve"); expect("Request queue", "approved into the alternate room");
            if (shell.reservations.get(shell.user(), bso.getId()).getRoomId() == bso.getRoomId()) throw new AssertionError("still in the closed room");
            System.out.println("ok  booking moved out of the closed room");
            click("signOut"); login("officer@mavreserve.test"); nav("My reservations"); expect("approved for Guadalupe Room 200", "officer notified"); shot("13-officer-notified");
            click("signOut"); login("admin@mavreserve.test"); shot("14-admin-reports"); nav("All reservations"); shot("15-admin-all");
            click("signOut"); login("student@mavreserve.test"); expect("Master calendar", "student sees calendar"); shot("16-student");
            System.out.println("TOUR OK");
        } catch (Throwable t) { t.printStackTrace(); System.out.println("TOUR FAILED"); }
        finally { Platform.runLater(() -> { Database.close(); Platform.exit(); }); }
    }
}
