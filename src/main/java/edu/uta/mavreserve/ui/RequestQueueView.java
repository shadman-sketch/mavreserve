package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Reservation.Status;
import edu.uta.mavreserve.model.User.Role;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** FR15: one queue instead of an inbox. Pending first, conflicts flagged before anyone opens them. */
final class RequestQueueView extends VBox {

    RequestQueueView(AppShell app) {
        boolean coordinator = app.user().is(Role.COORDINATOR);
        TableView<Reservation> table = new TableView<>();
        table.setId("queue");
        table.getColumns().add(Ui.textColumn("Ref", Reservation::ref));
        table.getColumns().add(Ui.textColumn("Event", r -> r.getEventTitle() + "\n" + r.getAttendance() + " people"));
        table.getColumns().add(Ui.textColumn("Requester", r -> r.getRequesterName()
            + (r.getOrgName() == null ? "" : "\n" + r.getOrgName())));
        table.getColumns().add(Ui.textColumn("Room", Reservation::getRoomName));
        table.getColumns().add(Ui.textColumn("When", Fmt::whenTwoLines));
        table.getColumns().add(Ui.nodeColumn("Status", r -> {
            HBox badges = new HBox(6, Ui.statusBadge(r.getStatus()));
            if (r.hasConflict()) {
                badges.getChildren().add(Ui.badge("Conflict", "conflict"));
            }
            if (r.roomClosed()) {
                badges.getChildren().add(Ui.badge("Room closed", "conflict"));
            }
            return badges;
        }));
        table.getColumns().add(Ui.nodeColumn("", r -> action(app, r, coordinator)));
        Ui.columnShares(table, 0.11, 0.17, 0.17, 0.14, 0.15, 0.15, 0.11);
        table.getItems().setAll(app.reservations.listFor(app.user()));
        Ui.fitRows(table);

        getChildren().add(Ui.page(coordinator ? "Request queue" : "All reservations",
            "Pending requests first. Conflicts and closed rooms are flagged before you open them.",
            Ui.card(table)));
    }

    private Node action(AppShell app, Reservation r, boolean coordinator) {
        if (r.getStatus() == Status.PENDING && coordinator) {
            Button review = Ui.button("Review", "navy");
            review.setId("review-" + r.getId());
            review.setOnAction(e -> app.show(new ReviewView(app, r.getId())));
            return review;
        }
        if (r.getStatus() == Status.APPROVED) {
            Hyperlink wo = new Hyperlink("Work order");
            wo.setId("workOrder-" + r.getId());
            wo.setOnAction(e -> app.show(new WorkOrderView(app, r.getId())));
            return wo;
        }
        return null;
    }
}
