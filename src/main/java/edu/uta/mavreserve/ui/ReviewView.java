package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Room;
import edu.uta.mavreserve.model.SetupRequest;
import edu.uta.mavreserve.service.ServiceException;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** FR11, FR16, FR17: review a request, see its conflict, approve into a free room or deny with a reason. */
final class ReviewView extends VBox {

    ReviewView(AppShell app, int reservationId) {
        Reservation r = app.reservations.get(app.user(), reservationId);
        SetupRequest s = app.reservations.setupFor(r.getId()).orElse(null);
        List<Reservation> conflicts = app.reservations.conflictsWith(r);

        Hyperlink back = new Hyperlink("\u2190 Request queue");
        back.setOnAction(e -> app.open("Request queue"));

        HBox header = new HBox(10, Ui.h1(r.getEventTitle()), Ui.spacer());
        header.setAlignment(Pos.CENTER_LEFT);
        if (!conflicts.isEmpty()) {
            header.getChildren().add(Ui.badge("Conflict detected", "conflict"));
        }
        GridPane details = new GridPane();
        details.getStyleClass().add("details");
        details.setHgap(18);
        details.setVgap(8);
        addPair(details, 0, 0, "Room", r.getRoomName() + " (capacity " + r.getRoomCapacity() + ")");
        addPair(details, 0, 2, "Attendance", String.valueOf(r.getAttendance()));
        addPair(details, 1, 0, "When", Fmt.when(r));
        addPair(details, 1, 2, "Layout", s == null ? "" : s.getLayout());
        addPair(details, 2, 0, "Furniture", s == null ? "" : s.getFurniture());
        addPair(details, 2, 2, "AV", s == null ? "" : s.getAvEquipment());
        addPair(details, 3, 0, "Catering", s == null || s.getCateringVendor() == null ? "None" : s.getCateringVendor());
        addPair(details, 3, 2, "Type", r.getEventType());

        VBox summary = Ui.card(header,
            Ui.muted(r.ref() + " \u00b7 " + (r.getOrgName() == null ? "" : r.getOrgName() + " \u00b7 ")
                + "submitted by " + r.getRequesterName()),
            details);

        // Alternate rooms: the first choice keeps the requested room.
        ComboBox<Room> room = new ComboBox<>();
        room.setId("alternate");
        VBox conflictCard = null;
        if (!conflicts.isEmpty()) {
            conflictCard = Ui.card(Ui.h2("Scheduling conflict"));
            for (Reservation c : conflicts) {
                conflictCard.getChildren().add(Ui.warn(r.getRoomName() + " is "
                    + (c.getStatus() == Reservation.Status.APPROVED ? "held " : "also requested ")
                    + Fmt.range(c.getStart(), c.getEnd()) + " for " + c.getEventTitle()
                    + " (" + c.ref() + ", " + c.getStatus().label().toLowerCase() + ")."));
            }
            List<Room> alternates = app.reservations.alternatesFor(r);
            room.getItems().add(null);
            room.getItems().addAll(alternates);
            room.setConverter(new StringConverter<Room>() {
                @Override public String toString(Room x) {
                    return x == null ? "Keep " + r.getRoomName() : x.getName() + " (capacity " + x.getCapacity() + ")";
                }
                @Override public Room fromString(String text) { return null; }
            });
            room.setMaxWidth(Double.MAX_VALUE);
            conflictCard.getChildren().add(Ui.field("Approve into another room that is free for the same window", room));
            if (alternates.isEmpty()) {
                conflictCard.getChildren().add(Ui.muted("No other room fits " + r.getAttendance()
                    + " people at this time."));
            }
        }

        TextArea note = new TextArea();
        note.setId("note");
        note.setPrefRowCount(2);
        note.setWrapText(true);
        VBox message = new VBox();
        Button approve = Ui.button("Approve", "green");
        approve.setId("approve");
        Button deny = Ui.button("Deny request", "ghost");
        deny.setId("deny");
        VBox decision = Ui.card(Ui.h2("Decision"),
            Ui.field("Message to the requester (required to deny)", note),
            message, new HBox(12, approve, deny));

        approve.setOnAction(e -> {
            try {
                Room chosen = room.getValue();
                app.reservations.approve(app.user(), r.getId(), chosen == null ? null : chosen.getId(), note.getText());
                app.open("Request queue");
            } catch (ServiceException ex) {
                Ui.showError(message, ex.getMessage());
            }
        });
        deny.setOnAction(e -> {
            try {
                app.reservations.deny(app.user(), r.getId(), note.getText());
                app.open("Request queue");
            } catch (ServiceException ex) {
                Ui.showError(message, ex.getMessage());
            }
        });

        VBox page = Ui.page(null, null, back, summary);   // the summary card carries the title
        if (conflictCard != null) {
            page.getChildren().add(conflictCard);
        }
        page.getChildren().add(decision);
        getChildren().add(page);
    }

    static void addPair(GridPane grid, int row, int col, String label, String value) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        Label v = new Label(value == null ? "" : value);
        v.setWrapText(true);
        grid.add(l, col, row);
        grid.add(v, col + 1, row);
    }
}
