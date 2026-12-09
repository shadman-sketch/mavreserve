package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Small building blocks shared by every screen, so they all look the same. */
final class Ui {

    static final double ROW_HEIGHT = 58;

    private Ui() { }

    /** A screen: title, one-line subtitle, then the content. A null title or subtitle is left out. */
    static VBox page(String title, String subtitle, Node... content) {
        VBox page = new VBox();
        page.getStyleClass().add("page");
        if (title != null) {
            page.getChildren().add(h1(title));
        }
        if (subtitle != null) {
            page.getChildren().add(styled(new Label(subtitle), "sub"));
        }
        page.getChildren().addAll(content);
        return page;
    }

    static VBox card(Node... children) {
        VBox card = new VBox(children);
        card.getStyleClass().add("card");
        return card;
    }

    static Label h1(String text) { return styled(new Label(text), "h1"); }
    static Label h2(String text) { return styled(new Label(text), "h2"); }
    static Label muted(String text) { return wrap(styled(new Label(text), "muted")); }

    static Label badge(String text, String styleClass) {
        Label b = new Label(text);
        b.getStyleClass().addAll("badge", styleClass);
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    static Label statusBadge(Reservation.Status s) {
        return badge(s.label(), s.dbValue());
    }

    static Label error(String text) { return wrap(styled(new Label(text), "msg-error")); }
    static Label ok(String text) { return wrap(styled(new Label(text), "msg-ok")); }
    static Label warn(String text) { return wrap(styled(new Label(text), "msg-warn")); }

    /** Replace whatever is in the holder with an error message. */
    static void showError(Pane holder, String message) {
        holder.getChildren().setAll(error(message));
    }

    static Button button(String text, String color) {
        Button b = new Button(text);
        b.getStyleClass().addAll("btn", "btn-" + color);
        return b;
    }

    /** A small grey label above a form control. */
    static VBox field(String label, Node control) {
        Label l = styled(new Label(label), "field-label");
        VBox box = new VBox(4, l, control);
        HBox.setHgrow(box, Priority.ALWAYS);
        if (control instanceof Region) {
            ((Region) control).setMaxWidth(Double.MAX_VALUE);
        }
        return box;
    }

    static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    static HBox row(Node... children) {
        HBox row = new HBox(12, children);
        row.setAlignment(Pos.BOTTOM_LEFT);
        return row;
    }

    /** Half-hour times from 7:00 AM to 11:00 PM, shown as "2:30 PM". */
    static ComboBox<LocalTime> timeBox(LocalTime initial) {
        List<LocalTime> times = new ArrayList<>();
        for (int minutes = 7 * 60; minutes <= 23 * 60; minutes += 30) {
            times.add(LocalTime.of(minutes / 60, minutes % 60));
        }
        ComboBox<LocalTime> box = new ComboBox<>();
        box.getItems().setAll(times);
        box.setConverter(new StringConverter<LocalTime>() {
            @Override public String toString(LocalTime t) { return t == null ? "" : Fmt.time(t); }
            @Override public LocalTime fromString(String s) { return null; }
        });
        box.setValue(initial);
        box.setVisibleRowCount(10);
        return box;
    }

    static boolean confirm(String header, String body) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, body, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle("MavReserve");
        a.setHeaderText(header);
        return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    // ------------------------------------------------------------------ tables

    static <T> TableColumn<T, String> textColumn(String title, Function<T, String> value) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        c.setSortable(false);
        c.setCellFactory(col -> new TableCell<T, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setWrapText(true);           // long names wrap instead of being cut off
            }
        });
        return c;
    }

    /** A column whose cells are built from the whole row (badges, buttons). */
    static <T> TableColumn<T, T> nodeColumn(String title, Function<T, Node> build) {
        TableColumn<T, T> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        c.setSortable(false);
        c.setCellFactory(col -> new TableCell<T, T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : build.apply(item));
            }
        });
        return c;
    }

    /** Size a table to its rows so the page scrolls, not the table. */
    static <T> void fitRows(TableView<T> table) {
        fitRows(table, ROW_HEIGHT);
    }

    static <T> void fitRows(TableView<T> table, double rowHeight) {
        table.setFixedCellSize(rowHeight);
        int rows = Math.max(table.getItems().size(), 1);
        table.setPrefHeight(48 + rows * rowHeight);
        table.setMinHeight(Region.USE_PREF_SIZE);
    }

    /** Give each column a share of the table's width (shares should add up to 1). */
    static <T> void columnShares(TableView<T> table, double... shares) {
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        for (int i = 0; i < shares.length && i < table.getColumns().size(); i++) {
            TableColumn<T, ?> c = table.getColumns().get(i);
            c.prefWidthProperty().bind(table.widthProperty().subtract(4).multiply(shares[i]));
            c.setResizable(false);
            c.setReorderable(false);
        }
    }

    private static <T extends Label> T styled(T label, String styleClass) {
        label.getStyleClass().add(styleClass);
        return label;
    }

    private static Label wrap(Label label) {
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }
}
