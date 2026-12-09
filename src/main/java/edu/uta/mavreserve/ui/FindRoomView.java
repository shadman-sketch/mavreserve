package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Room;
import edu.uta.mavreserve.service.ReservationService.Availability;
import edu.uta.mavreserve.service.ReservationService.RoomResult;
import edu.uta.mavreserve.service.ServiceException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** FR6, FR7: search by exact time window. Unavailable rooms still show, and say why. */
final class FindRoomView extends VBox {

    private static final double CARD_WIDTH = 268;

    private final AppShell app;
    private final FlowPane results = new FlowPane(14, 14);
    private final VBox message = new VBox();

    FindRoomView(AppShell app) {
        this.app = app;
        DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
        date.setId("date");
        ComboBox<LocalTime> from = Ui.timeBox(LocalTime.of(10, 0));
        from.setId("from");
        ComboBox<LocalTime> to = Ui.timeBox(LocalTime.of(12, 0));
        to.setId("to");
        TextField capacity = new TextField("50");
        capacity.setId("capacity");
        Button search = Ui.button("Search", "orange");
        search.setId("search");
        search.setDefaultButton(true);

        HBox form = Ui.row(Ui.field("Date", date), Ui.field("From", from), Ui.field("To", to),
            Ui.field("Minimum capacity", capacity), search);
        VBox formCard = Ui.card(form);

        results.setRowValignment(javafx.geometry.VPos.TOP);

        search.setOnAction(e -> {
            int need;
            try {
                need = Integer.parseInt(capacity.getText().trim());
            } catch (NumberFormatException ex) {
                Ui.showError(message, "Capacity must be a whole number.");
                results.getChildren().clear();
                return;
            }
            try {
                List<RoomResult> rooms = app.reservations.search(date.getValue(), from.getValue(), to.getValue(), need);
                message.getChildren().clear();
                results.getChildren().clear();
                for (RoomResult r : rooms) {
                    results.getChildren().add(card(r, date.getValue(), from.getValue(), to.getValue(), need));
                }
            } catch (ServiceException ex) {
                Ui.showError(message, ex.getMessage());
                results.getChildren().clear();
            }
        });

        getChildren().add(Ui.page("Find a room",
            "The system checks the exact time window. Unavailable rooms still show, and say why.",
            formCard, message, results));
        search.fire();
    }

    private VBox card(RoomResult result, LocalDate date, LocalTime from, LocalTime to, int need) {
        Room room = result.getRoom();
        Label name = Ui.h2(room.getName());
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        HBox header = new HBox(8, name,
            Ui.badge(result.getAvailability().label(), result.getAvailability().name().toLowerCase()));
        header.setAlignment(Pos.TOP_LEFT);

        VBox booked = new VBox(2);
        List<Reservation> day = result.getDayBookings();
        Label heading = new Label(day.isEmpty() ? "No bookings that day" : "Booked that day:");
        heading.getStyleClass().add("strong");
        heading.setMaxWidth(Double.MAX_VALUE);
        booked.getChildren().add(heading);
        for (Reservation r : day) {
            Label line = new Label(Fmt.range(r.getStart(), r.getEnd()) + " \u2014 " + r.getEventTitle()
                + "  (" + r.getStatus().label().toLowerCase() + ")");
            line.setWrapText(true);
            line.setMaxWidth(Double.MAX_VALUE);
            booked.getChildren().add(line);
        }

        VBox card = Ui.card(header,
            Ui.muted("Capacity " + room.getCapacity() + " \u00b7 " + String.join(", ", room.getEquipment())),
            booked);
        if (result.getAvailability() == Availability.REQUESTED) {
            card.getChildren().add(Ui.warn(result.getReason()));
        }
        if (result.getAvailability().requestable()) {
            Button request = Ui.button("Request this room", "orange");
            request.setId("request-" + room.getId());
            request.setOnAction(e -> app.show(new RequestFormView(app, room, date, from, to, need)));
            card.getChildren().add(request);
        } else {
            card.getChildren().add(Ui.error(result.getReason()));
        }
        card.setPrefWidth(CARD_WIDTH);   // a fixed width lets the labels wrap instead of cutting off
        card.setMaxWidth(CARD_WIDTH);
        return card;
    }
}
