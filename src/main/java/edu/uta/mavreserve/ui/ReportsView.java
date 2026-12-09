package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.model.Reservation.Status;
import edu.uta.mavreserve.service.ReportGenerator.RoomUsage;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** FR22: the questions nobody could answer before: request counts, turnaround, room use. */
final class ReportsView extends VBox {

    ReportsView(AppShell app) {
        Map<Status, Integer> counts = app.reports.statusCounts();
        OptionalDouble turnaround = app.reports.avgTurnaroundHours();
        List<RoomUsage> usage = app.reports.utilization();

        HBox tiles = new HBox(12);
        for (Status s : Status.values()) {
            tiles.getChildren().add(tile(s.label(), String.valueOf(counts.get(s))));
        }
        tiles.getChildren().add(tile("Avg. approval turnaround",
            turnaround.isPresent() ? String.format("%.1f h", turnaround.getAsDouble()) : "\u2014"));

        TableView<RoomUsage> table = new TableView<>();
        table.getColumns().add(Ui.textColumn("Room", RoomUsage::getRoom));
        table.getColumns().add(Ui.textColumn("Capacity", u -> String.valueOf(u.getCapacity())));
        table.getColumns().add(Ui.textColumn("Approved bookings", u -> String.valueOf(u.getBookings())));
        table.getColumns().add(Ui.textColumn("Hours booked", u -> String.format("%.1f", u.getHours())));
        table.getItems().setAll(usage);
        Ui.fitRows(table, 34);
        Ui.columnShares(table, 0.4, 0.2, 0.2, 0.2);

        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setLabel("Hours booked");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(280);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (RoomUsage u : usage) {
            series.getData().add(new XYChart.Data<>(u.getRoom(), u.getHours()));
        }
        chart.getData().add(series);

        getChildren().add(Ui.page("Reports", "Each number is one query over the reservations table.",
            tiles,
            Ui.card(Ui.h2("Room utilization (approved bookings)"), table),
            Ui.card(Ui.h2("Hours booked per room"), chart)));
    }

    private static VBox tile(String label, String value) {
        Label number = new Label(value);
        number.getStyleClass().add("stat");
        VBox tile = Ui.card(Ui.muted(label), number);
        tile.setSpacing(2);
        HBox.setHgrow(tile, Priority.ALWAYS);
        tile.setMaxWidth(Double.MAX_VALUE);
        return tile;
    }
}
