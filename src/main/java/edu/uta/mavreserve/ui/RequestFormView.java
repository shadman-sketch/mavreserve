package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Room;
import edu.uta.mavreserve.service.ReservationService.RequestForm;
import edu.uta.mavreserve.service.ServiceException;

import java.time.LocalDate;
import java.time.LocalTime;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** FR9, FR10, FR14: event details and setup needs on one form, submitted once. */
final class RequestFormView extends VBox {

    RequestFormView(AppShell app, Room room, LocalDate date, LocalTime from, LocalTime to, int need) {
        TextField title = new TextField();
        title.setId("eventTitle");
        title.setPromptText("e.g. Eid Dinner");
        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("Meeting", "Cultural", "Academic", "Social");
        type.setValue("Meeting");
        type.setId("eventType");
        TextField attendance = new TextField(String.valueOf(Math.min(need, room.getCapacity())));
        attendance.setId("attendance");

        ComboBox<String> layout = new ComboBox<>();
        layout.getItems().addAll("Rounds", "Theater", "Classroom", "Conference");
        layout.setValue("Rounds");
        layout.setId("layout");
        TextField furniture = new TextField();
        furniture.setPromptText("e.g. 10 tables, 80 chairs");
        furniture.setId("furniture");
        TextField av = new TextField();
        av.setPromptText("e.g. projector, 2 microphones");
        av.setId("av");
        TextField catering = new TextField();
        catering.setPromptText("optional");
        catering.setId("catering");

        VBox message = new VBox();
        Button submit = Ui.button("Submit request", "orange");
        submit.setId("submit");
        Hyperlink back = new Hyperlink("Back to search");
        back.setOnAction(e -> app.open("Find a room"));

        VBox form = Ui.card(
            Ui.h2("Event details"),
            Ui.row(Ui.field("Event title", title), Ui.field("Type", type),
                Ui.field("Expected attendance (max " + room.getCapacity() + ")", attendance)),
            Ui.h2("Setup and AV"),
            Ui.row(Ui.field("Layout", layout), Ui.field("Furniture", furniture),
                Ui.field("AV equipment", av), Ui.field("Catering vendor", catering)),
            message,
            new HBox(12, submit, back));
        form.setSpacing(14);

        VBox page = Ui.page("Request " + room.getName(),
            Fmt.day(date) + " \u00b7 " + Fmt.time(from) + " \u2013 " + Fmt.time(to)
                + " \u00b7 capacity " + room.getCapacity(),
            form);
        getChildren().add(page);

        submit.setOnAction(e -> {
            RequestForm f = new RequestForm();
            f.roomId = room.getId();
            f.eventTitle = title.getText();
            f.eventType = type.getValue();
            f.start = date.atTime(from);
            f.end = date.atTime(to);
            f.layout = layout.getValue();
            f.furniture = furniture.getText();
            f.avEquipment = av.getText();
            f.cateringVendor = catering.getText();
            try {
                f.attendance = Integer.parseInt(attendance.getText().trim());
            } catch (NumberFormatException ex) {
                Ui.showError(message, "Expected attendance must be a whole number.");
                return;
            }
            try {
                Reservation r = app.reservations.submit(app.user(), f);
                showSubmitted(app, r);
            } catch (ServiceException ex) {
                Ui.showError(message, ex.getMessage());
            }
        });
    }

    private void showSubmitted(AppShell app, Reservation r) {
        Button mine = Ui.button("See my reservations", "navy");
        mine.setId("seeMine");
        mine.setOnAction(e -> app.open("My reservations"));
        app.show(Ui.page("Request submitted", null, Ui.card(
            Ui.ok("Reference " + r.ref() + " \u2014 waiting for a facility coordinator."),
            Ui.muted("Submitted \u2192 Coordinator review \u2192 Approved \u2192 Printable work order for the coordinator"),
            mine)));
    }
}
