import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.*;
import edu.uta.mavreserve.service.*;
import java.time.*;
import java.util.*;

/**
 * Automated checks of MavReserve's business rules, run against a fresh copy of the
 * demo database (build/test-data). Covers sign-in, role checks, room search, the
 * conflict rule (including back-to-back bookings), capacity and lead-time limits,
 * the double-booking block, alternate rooms, approve, deny, cancel, notifications,
 * work orders, reports, and data surviving a restart and a reset. Also covers the booking
 * policy (pending requests compete; only approved bookings hold a room), rooms that close
 * after a request is filed, and the 400-character limit on decision notes.
 *
 * Run with ./run-tests.sh (or run-tests.bat). Prints "ok" per check and exits on the first failure.
 */
public class ServiceTest {
    static int pass = 0;
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError("FAIL: " + what); pass++; System.out.println("ok  " + what); }
    static void fails(Runnable r, String expectContains, String what) {
        try { r.run(); throw new AssertionError("FAIL (no error): " + what); }
        catch (ServiceException e) { check(e.getMessage().contains(expectContains), what + "  -> " + e.getMessage()); }
    }
    public static void main(String[] a) {
        System.setProperty("mavreserve.data", "build/test-data");
        Database.open(true);
        AuthService auth = new AuthService();
        NotificationService notes = new NotificationService();
        ConflictChecker cc = new ConflictChecker();
        ReservationService rs = new ReservationService(cc, notes);
        ReportGenerator rep = new ReportGenerator();
        LocalDate day = LocalDate.now().plusDays(1);

        check(auth.login("officer@mavreserve.test", "wrong").isEmpty(), "wrong password rejected");
        check(auth.login("nobody@x.test", "demo1234").isEmpty(), "unknown email rejected");
        User officer = auth.login(" OFFICER@mavreserve.test ", "demo1234").orElseThrow();
        check(officer.is(User.Role.OFFICER) && "Bangladesh Student Organization".equals(officer.getOrgName()), "officer signs in (email trimmed, case-insensitive)");
        User coord = auth.login("coordinator@mavreserve.test", "demo1234").orElseThrow();
        User admin = auth.login("admin@mavreserve.test", "demo1234").orElseThrow();
        User student = auth.login("student@mavreserve.test", "demo1234").orElseThrow();
        check(student.is(User.Role.STUDENT), "student account exists");

        var res = rs.search(day, LocalTime.of(10,0), LocalTime.of(12,0), 50);
        Map<String, ReservationService.RoomResult> by = new HashMap<>();
        res.forEach(r -> by.put(r.getRoom().getName(), r));
        check(res.size() == 6, "search returns all 6 rooms");
        check(by.get("Rio Grande Ballroom").getAvailability() == ReservationService.Availability.BOOKED, "ballroom booked 10-12: " + by.get("Rio Grande Ballroom").getReason());
        check(by.get("San Saba Room").getAvailability() == ReservationService.Availability.TOO_SMALL, "San Saba too small for 50");
        check(by.get("Guadalupe Room 200").getAvailability() == ReservationService.Availability.AVAILABLE, "Guadalupe available");
        check(by.get("Rio Grande Ballroom").getDayBookings().size() == 3, "ballroom shows 3 bookings that day");
        var late = rs.search(day, LocalTime.of(21,0), LocalTime.of(22,0), 1);
        check(late.get(0).getAvailability() == ReservationService.Availability.AVAILABLE, "ballroom free 9-10 PM (back-to-back with 6-9 PM)");
        fails(() -> rs.search(day, LocalTime.of(12,0), LocalTime.of(10,0), 1), "end time after", "search rejects end before start");

        ReservationService.RequestForm f = new ReservationService.RequestForm();
        f.roomId = by.get("Guadalupe Room 200").getRoom().getId(); f.eventTitle = "Eid Dinner"; f.eventType = "Cultural"; f.attendance = 80;
        f.start = day.atTime(10,0); f.end = day.atTime(12,0); f.layout = "Rounds"; f.furniture = "10 round tables, 80 chairs"; f.avEquipment = "Projector, 2 microphones"; f.cateringVendor = "Maverick Catering";
        fails(() -> rs.submit(coord, f), "cannot do this", "coordinator cannot submit a request");
        int saved = f.attendance; f.attendance = 500;
        fails(() -> rs.submit(officer, f), "holds up to 90", "attendance over capacity rejected"); f.attendance = saved;
        LocalDateTime s0 = f.start, e0 = f.end; f.start = LocalDate.now().atTime(10,0); f.end = LocalDate.now().atTime(12,0);
        fails(() -> rs.submit(officer, f), "notice", "lead time enforced"); f.start = s0; f.end = e0;
        int gid = f.roomId; f.roomId = by.get("Rio Grande Ballroom").getRoom().getId();
        fails(() -> rs.submit(officer, f), "just booked", "submit into approved booking blocked"); f.roomId = gid;
        Reservation eid = rs.submit(officer, f);
        check(eid.getStatus() == Reservation.Status.PENDING && eid.ref().startsWith("RSV-"), "Eid Dinner submitted: " + eid.ref());
        check(rs.setupFor(eid.getId()).get().getCrewEstimate() == 3, "crew estimate 2+1 = 3");
        check(notes.recent(coord.getId(), 10).stream().anyMatch(n -> n.getMessage().contains("Eid Dinner")), "coordinator notified");

        List<Reservation> queue = rs.listFor(coord);
        check(queue.get(0).getStatus() == Reservation.Status.PENDING, "queue lists pending first");
        Reservation hack = queue.stream().filter(r -> r.getEventTitle().equals("Hackathon Kickoff")).findFirst().get();
        check(hack.hasConflict(), "hackathon flagged as conflict");
        check(!queue.stream().filter(r -> r.getEventTitle().equals("Eid Dinner")).findFirst().get().hasConflict(), "Eid Dinner not flagged");
        check(rs.listFor(officer).stream().noneMatch(r -> r.getEventTitle().equals("Hackathon Kickoff")), "officer sees only own reservations");
        fails(() -> rs.get(officer, hack.getId()), "not your", "officer cannot open someone else's request");

        fails(() -> rs.approve(officer, hack.getId(), null, ""), "cannot do this", "officer cannot approve");
        fails(() -> rs.approve(coord, hack.getId(), null, ""), "already approved for Homecoming", "approve into ballroom blocked (double booking)");
        List<Room> alts = rs.alternatesFor(hack);
        check(alts.size() == 1 && alts.get(0).getName().equals("Palo Duro Lounge"), "alternates for 110 people: " + alts);
        fails(() -> rs.approve(coord, hack.getId(), by.get("San Saba Room").getRoom().getId(), ""), "too small", "approve into too-small room blocked");
        fails(() -> rs.deny(coord, hack.getId(), "  "), "written reason", "deny needs a reason");
        Reservation ok = rs.approve(coord, hack.getId(), alts.get(0).getId(), "Moved to Palo Duro");
        check(ok.getStatus() == Reservation.Status.APPROVED && ok.getRoomName().equals("Palo Duro Lounge"), "hackathon approved into Palo Duro");
        fails(() -> rs.approve(coord, hack.getId(), null, ""), "already been decided", "cannot decide twice");
        check(rs.workOrder(coord, hack.getId()).getId() > 0, "work order generated");
        fails(() -> rs.workOrder(officer, hack.getId()), "cannot do this", "officer cannot open work order");
        fails(() -> rs.workOrder(coord, eid.getId()), "not approved", "no work order for pending request");

        // Booking policy: a pending request does not hold the room. Competing requests are allowed,
        // both are flagged in the queue, and the coordinator approves one.
        var guad = rs.search(day, LocalTime.of(10,0), LocalTime.of(12,0), 50).stream()
            .filter(r -> r.getRoom().getId() == gid).findFirst().get();
        check(guad.getAvailability() == ReservationService.Availability.REQUESTED && guad.getAvailability().requestable(), "pending overlap shows as Requested and can still be requested: " + guad.getReason());
        ReservationService.RequestForm f2 = new ReservationService.RequestForm();
        f2.roomId = gid; f2.eventTitle = "Robotics Demo"; f2.eventType = "Academic"; f2.attendance = 40;
        f2.start = day.atTime(11,0); f2.end = day.atTime(13,0); f2.layout = "Theater";
        Reservation rival = rs.submit(officer, f2);
        check(rival.getStatus() == Reservation.Status.PENDING, "competing request accepted while Eid Dinner is pending");
        check(rs.listFor(coord).stream().filter(r -> r.getId() == eid.getId() || r.getId() == rival.getId()).allMatch(Reservation::hasConflict), "both competing requests flagged in the queue");

        // Closures: a room that closes after a request is filed cannot be approved or requested.
        Database.update("INSERT INTO room_closures (room_id, start_date, end_date, reason) VALUES (?,?,?,?)",
            gid, java.sql.Date.valueOf(day), java.sql.Date.valueOf(day), "Carpet cleaning");
        fails(() -> rs.approve(coord, eid.getId(), null, ""), "closed then", "approval blocked when the room closed after the request was filed");
        check(rs.closureFor(eid).map(c -> c.getReason().equals("Carpet cleaning")).orElse(false), "review screen can read the closure reason");
        check(rs.listFor(coord).stream().filter(r -> r.getId() == eid.getId()).allMatch(Reservation::roomClosed), "queue flags the request as Room closed");
        check(!rs.alternatesFor(eid).isEmpty(), "coordinator is offered open alternates for a closure-only problem");
        check(rs.search(day, LocalTime.of(10,0), LocalTime.of(12,0), 50).stream().filter(r -> r.getRoom().getId() == gid).findFirst().get().getAvailability() == ReservationService.Availability.CLOSED, "search shows the closed room as Closed");
        fails(() -> rs.submit(officer, f), "closed then", "submit into a closed room blocked");
        Database.update("DELETE FROM room_closures WHERE room_id = ?", gid);
        check(rs.closureFor(eid).isEmpty() && rs.listFor(coord).stream().noneMatch(Reservation::roomClosed), "flag clears when the closure is lifted");
        Room alt = rs.alternatesFor(rival).get(0);
        Database.update("INSERT INTO room_closures (room_id, start_date, end_date, reason) VALUES (?,?,?,?)",
            alt.getId(), java.sql.Date.valueOf(day), java.sql.Date.valueOf(day), "Painting");
        check(rs.alternatesFor(rival).stream().noneMatch(r -> r.getId() == alt.getId()), "closed room dropped from the alternates (" + alt.getName() + ")");
        Database.update("DELETE FROM room_closures WHERE room_id = ?", alt.getId());
        fails(() -> rs.approve(coord, eid.getId(), null, "x".repeat(ReservationService.MAX_NOTE + 1)), "400 characters", "approval note over 400 characters rejected");

        rs.approve(coord, eid.getId(), null, "");
        check(notes.recent(officer.getId(), 10).get(0).getMessage().contains("approved for Guadalupe"), "officer notified of approval");
        fails(() -> rs.approve(coord, rival.getId(), null, ""), "already approved for Eid Dinner", "competing request cannot be approved on top of Eid Dinner");
        Reservation bso = rs.listFor(officer).stream().filter(r -> r.getEventTitle().equals("BSO General Meeting")).findFirst().get();
        String longReason = "Concho Room is reserved for finals review. ";
        String reason400 = longReason + "x".repeat(ReservationService.MAX_NOTE - longReason.length());
        fails(() -> rs.deny(coord, bso.getId(), reason400 + "x"), "400 characters", "denial reason over 400 characters rejected (nothing saved)");
        check(rs.get(coord, bso.getId()).getStatus() == Reservation.Status.PENDING, "rejected denial left the request pending");
        Reservation denied = rs.deny(coord, bso.getId(), reason400);
        check(denied.getStatus() == Reservation.Status.DENIED && denied.getDecisionNote().length() == 400 && denied.getDecisionNote().contains("finals"), "deny stores a full 400-character reason");
        check(notes.recent(officer.getId(), 10).get(0).getMessage().endsWith(reason400), "officer notified with the full reason");
        fails(() -> rs.cancel(officer, bso.getId()), "already closed", "cannot cancel a denied request");
        rs.cancel(officer, eid.getId());
        check(rs.get(officer, eid.getId()).getStatus() == Reservation.Status.CANCELLED, "officer cancels approved request");
        check(rs.calendar(day).values().stream().flatMap(List::stream).noneMatch(r -> r.getId() == eid.getId()), "cancelled booking leaves the calendar");

        var counts = rep.statusCounts();
        check(counts.get(Reservation.Status.APPROVED) == 3 && counts.get(Reservation.Status.DENIED) == 1 && counts.get(Reservation.Status.CANCELLED) == 1, "status counts " + counts);
        check(rep.avgTurnaroundHours().isPresent(), "turnaround " + rep.avgTurnaroundHours());
        var util = rep.utilization();
        check(util.size() == 6 && util.get(0).getRoom().equals("Rio Grande Ballroom") && util.get(0).getHours() == 10.0, "ballroom 10 h booked");

        Database.close();
        Database.open(false);
        check(new AuthService().login("officer@mavreserve.test","demo1234").isPresent(), "data survives restart");
        Database.reset();
        check(new ReportGenerator().statusCounts().get(Reservation.Status.CANCELLED) == 0, "reset restores demo data");
        Database.close();
        System.out.println("\nALL " + pass + " CHECKS PASSED");
    }
}
