package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Notification;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Reservation.Status;
import edu.uta.mavreserve.service.ServiceException;

import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

/** FR12, FR13: every request in every state, notifications, and cancel. */
final class MyReservationsView extends VBox {

    MyReservationsView(AppShell app) {
        VBox message = new VBox();
        VBox page = Ui.page("My reservations", "Every request, in every state.");

        List<Notification> notes = app.notifications.recent(app.user().getId(), 10);
        if (!notes.isEmpty()) {
            VBox card = Ui.card(Ui.h2("Notifications"));
            card.setSpacing(4);
            for (Notification n : notes) {
                card.getChildren().add(Ui.muted(Fmt.stamp(n.getSentAt()) + " \u2014 " + n.getMessage()));
            }
            page.getChildren().add(card);
        }

        TableView<Reservation> table = new TableView<>();
        table.setId("myReservations");
        table.setPlaceholder(new Label("No reservations yet. Use Find a room to make one."));
        table.getColumns().add(Ui.textColumn("Ref", Reservation::ref));
        table.getColumns().add(Ui.textColumn("Event", r -> r.getEventTitle()
            + (r.getDecisionNote() == null ? "" : "\nNote: " + r.getDecisionNote())));
        table.getColumns().add(Ui.textColumn("Room", Reservation::getRoomName));
        table.getColumns().add(Ui.textColumn("When", Fmt::whenTwoLines));
        table.getColumns().add(Ui.nodeColumn("Status", r -> Ui.statusBadge(r.getStatus())));
        table.getColumns().add(Ui.nodeColumn("", r -> cancelButton(app, r, message)));
        Ui.columnShares(table, 0.13, 0.29, 0.19, 0.17, 0.11, 0.11);
        table.getItems().setAll(app.reservations.listFor(app.user()));
        Ui.fitRows(table);

        page.getChildren().addAll(message, Ui.card(table));
        getChildren().add(page);
    }

    private Node cancelButton(AppShell app, Reservation r, VBox message) {
        if (r.getStatus() != Status.PENDING && r.getStatus() != Status.APPROVED) {
            return null;
        }
        Button cancel = Ui.button("Cancel", "ghost");
        cancel.setOnAction(e -> {
            if (!Ui.confirm("Cancel " + r.ref() + "?", r.getEventTitle() + " will be removed from the calendar.")) {
                return;
            }
            try {
                app.reservations.cancel(app.user(), r.getId());
                app.open("My reservations");
            } catch (ServiceException ex) {
                Ui.showError(message, ex.getMessage());
            }
        });
        return cancel;
    }
}
