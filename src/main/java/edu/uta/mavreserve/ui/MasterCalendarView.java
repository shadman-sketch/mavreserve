package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Room;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** FR8: one day, every room, each booking drawn at its exact start and end time. */
final class MasterCalendarView extends VBox {

    static final int FIRST_HOUR = 7;
    static final int HOURS = 16;           // 7:00 AM to 11:00 PM

    private final AppShell app;
    private final VBox body = new VBox(12);

    MasterCalendarView(AppShell app) {
        this.app = app;
        DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
        date.setId("calDate");
        date.valueProperty().addListener((obs, old, d) -> draw(d));
        HBox picker = new HBox(Ui.field("Date", date));
        picker.setMaxWidth(220);
        body.getChildren().add(picker);
        getChildren().add(Ui.page("Master calendar",
            "One day, every room, each booking at its exact start and end time.", Ui.card(body)));
        draw(date.getValue());
    }

    private void draw(LocalDate day) {
        if (day == null) {
            return;
        }
        Map<Room, List<Reservation>> cal = app.reservations.calendar(day);
        GridPane grid = new GridPane();
        grid.setVgap(0);
        ColumnConstraints names = new ColumnConstraints(190);
        ColumnConstraints track = new ColumnConstraints();
        track.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(names, track);

        HBox hours = new HBox();
        for (int i = 0; i < HOURS; i++) {
            Label h = new Label(Fmt.time(LocalTime.of(FIRST_HOUR + i, 0)).replace(":00", ""));
            h.getStyleClass().add("muted");
            h.setMaxWidth(Double.MAX_VALUE);
            h.setMinWidth(0);
            HBox.setHgrow(h, Priority.ALWAYS);
            hours.getChildren().add(h);
        }
        grid.add(hours, 1, 0);

        int row = 1;
        for (Map.Entry<Room, List<Reservation>> e : cal.entrySet()) {
            Label name = new Label(e.getKey().getName());
            name.getStyleClass().addAll("strong", "cal-room");
            name.setMaxHeight(Double.MAX_VALUE);
            grid.add(name, 0, row);
            grid.add(new DayTrack(e.getValue()), 1, row);
            row++;
        }
        body.getChildren().setAll(body.getChildren().get(0), grid,
            Ui.muted("Navy = approved \u00b7 Amber = pending \u00b7 Hover a booking for details"));
    }

    /** One room's day: hour ticks plus a block for each booking, positioned by time. */
    static final class DayTrack extends Pane {

        DayTrack(List<Reservation> bookings) {
            getStyleClass().add("cal-track");
            setPrefHeight(40);
            setMinHeight(40);
            setMinWidth(0);
            for (int i = 1; i < HOURS; i++) {
                Region tick = new Region();
                tick.getStyleClass().add("cal-tick");
                tick.setUserData(i);
                getChildren().add(tick);
            }
            for (Reservation r : bookings) {
                Label block = new Label(r.getEventTitle());
                block.getStyleClass().addAll("cal-block", r.getStatus().dbValue());
                block.setMinWidth(0);
                block.setUserData(r);
                block.setTooltip(new Tooltip(r.getEventTitle() + "\n" + Fmt.range(r.getStart(), r.getEnd())
                    + " \u00b7 " + r.getStatus().label() + "\n" + r.getRequesterName()));
                getChildren().add(block);
            }
        }

        static double fraction(LocalTime t) {
            double hours = t.getHour() + t.getMinute() / 60.0;
            return Math.max(0, Math.min(1, (hours - FIRST_HOUR) / HOURS));
        }

        @Override
        protected void layoutChildren() {
            double w = getWidth();
            double h = getHeight();
            for (Node n : getChildren()) {
                Object data = n.getUserData();
                if (data instanceof Integer) {
                    double x = Math.round(w * (Integer) data / HOURS);
                    n.resizeRelocate(x, 0, 1, h);
                } else if (data instanceof Reservation) {
                    Reservation r = (Reservation) data;
                    double x1 = fraction(r.getStart().toLocalTime()) * w;
                    boolean nextDay = r.getEnd().toLocalDate().isAfter(r.getStart().toLocalDate());
                    double x2 = (nextDay ? 1 : fraction(r.getEnd().toLocalTime())) * w;
                    n.resizeRelocate(x1 + 1, 4, Math.max(3, x2 - x1 - 2), h - 8);
                }
            }
        }
    }
}
