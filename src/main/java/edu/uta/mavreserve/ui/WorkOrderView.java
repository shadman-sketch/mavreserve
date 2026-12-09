package edu.uta.mavreserve.ui;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.SetupRequest;
import edu.uta.mavreserve.model.User.Role;
import edu.uta.mavreserve.model.WorkOrder;

import javafx.print.PrinterJob;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** FR18: the approved booking as a printable crew sheet. Nothing is retyped. */
final class WorkOrderView extends VBox {

    WorkOrderView(AppShell app, int reservationId) {
        Reservation r = app.reservations.get(app.user(), reservationId);
        WorkOrder w = app.reservations.workOrder(app.user(), reservationId);
        SetupRequest s = app.reservations.setupFor(reservationId).orElse(null);

        Hyperlink back = new Hyperlink("\u2190 Back");
        back.setOnAction(e -> app.open(app.user().is(Role.ADMIN)
            ? "All reservations" : "Request queue"));

        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setVgap(9);
        String[][] rows = {
            {"Event", r.getEventTitle() + " (" + r.getEventType() + ")"},
            {"Room", r.getRoomName()},
            {"When", Fmt.when(r)},
            {"Attendance", String.valueOf(r.getAttendance())},
            {"Layout", s == null ? "" : s.getLayout()},
            {"Furniture", s == null ? "" : s.getFurniture()},
            {"AV equipment", s == null ? "" : s.getAvEquipment()},
            {"Catering", s == null || s.getCateringVendor() == null ? "None" : s.getCateringVendor()},
            {"Crew needed", s == null || s.getCrewEstimate() == null ? "" : String.valueOf(s.getCrewEstimate())},
            {"On-site contact", r.getRequesterName() + (r.getOrgName() == null ? "" : " \u00b7 " + r.getOrgName())},
        };
        for (int i = 0; i < rows.length; i++) {
            ReviewView.addPair(grid, i, 0, rows[i][0], rows[i][1]);
        }
        VBox sheet = Ui.card(Ui.h1("Work order #" + w.getId()),
            Ui.muted(r.ref() + " \u00b7 generated " + Fmt.stamp(w.getGeneratedAt())), grid);

        Button print = Ui.button("Print", "navy");
        print.setId("print");
        print.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(app.stage())) {
                if (job.printPage(sheet)) {
                    job.endJob();
                }
            }
        });

        VBox page = Ui.page(null, null, back, sheet, print);
        getChildren().add(page);
    }
}
