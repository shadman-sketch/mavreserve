package edu.uta.mavreserve.service;

import edu.uta.mavreserve.Fmt;
import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Reservation.Status;
import edu.uta.mavreserve.model.Room;
import edu.uta.mavreserve.model.RoomClosure;
import edu.uta.mavreserve.model.SetupRequest;
import edu.uta.mavreserve.model.User;
import edu.uta.mavreserve.model.User.Role;
import edu.uta.mavreserve.model.WorkOrder;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The booking workflow: search (FR6-FR8), request (FR9, FR10, FR14), the coordinator's
 * queue and decision (FR15-FR17), cancel (FR13) and work orders (FR18).
 *
 * Every method that changes data takes the acting user and checks the role first.
 */
public class ReservationService {

    /** Why a room can or cannot be booked for a window. */
    public enum Availability {
        AVAILABLE("Available"), REQUESTED("Requested"), BOOKED("Booked"), CLOSED("Closed"), TOO_SMALL("Too small");

        /** True when an officer may still submit a request for the room. */
        public boolean requestable() { return this == AVAILABLE || this == REQUESTED; }

        private final String label;
        Availability(String label) { this.label = label; }
        public String label() { return label; }
    }

    /** One room in a search result. */
    public static final class RoomResult {
        private final Room room;
        private final Availability availability;
        private final String reason;
        private final List<Reservation> dayBookings;

        RoomResult(Room room, Availability availability, String reason, List<Reservation> dayBookings) {
            this.room = room;
            this.availability = availability;
            this.reason = reason;
            this.dayBookings = dayBookings;
        }

        public Room getRoom() { return room; }
        public Availability getAvailability() { return availability; }
        public String getReason() { return reason; }
        public List<Reservation> getDayBookings() { return dayBookings; }
    }

    /** Everything the officer types on the request form. */
    public static final class RequestForm {
        public int roomId;
        public String eventTitle;
        public String eventType;
        public int attendance;
        public LocalDateTime start;
        public LocalDateTime end;
        public String layout;
        public String furniture;
        public String avEquipment;
        public String cateringVendor;
    }

    static final String RES_SELECT =
        "SELECT r.*, rm.name AS room_name, rm.capacity AS room_capacity,"
            + " u.full_name AS requester_name, o.name AS org_name"
            + " FROM reservations r"
            + " JOIN rooms rm ON rm.room_id = r.room_id"
            + " JOIN users u ON u.user_id = r.requester_id"
            + " LEFT JOIN organizations o ON o.org_id = u.org_id";

    private final ConflictChecker conflicts;
    private final NotificationService notifications;

    public ReservationService(ConflictChecker conflicts, NotificationService notifications) {
        this.conflicts = conflicts;
        this.notifications = notifications;
    }

    // ------------------------------------------------------------------ rooms and search

    public List<Room> rooms() {
        Map<Integer, List<String>> equipment = new LinkedHashMap<>();
        Database.query(
            "SELECT re.room_id, e.name FROM room_equipment re JOIN equipment e ON e.equipment_id = re.equipment_id"
                + " ORDER BY e.equipment_id",
            rs -> equipment.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(rs.getString(2)));
        return Database.query("SELECT * FROM rooms WHERE active = TRUE ORDER BY capacity DESC, name",
            rs -> new Room(rs.getInt("room_id"), rs.getString("name"), rs.getString("building"),
                rs.getInt("capacity"), rs.getInt("lead_time_days"), rs.getBoolean("active"),
                equipment.getOrDefault(rs.getInt("room_id"), List.of())));
    }

    public Room room(int roomId) {
        return rooms().stream().filter(r -> r.getId() == roomId).findFirst()
            .orElseThrow(() -> new ServiceException("That room does not exist."));
    }

    /**
     * FR6, FR7: every room for a window, with the reason it is unavailable.
     * Booking policy: only an approved booking holds a room. A pending request does not;
     * it competes with any other request for the same time, and the coordinator approves one.
     */
    public List<RoomResult> search(LocalDate date, LocalTime from, LocalTime to, int minCapacity) {
        if (date == null || from == null || to == null || !to.isAfter(from)) {
            throw new ServiceException("Pick a date, and an end time after the start time.");
        }
        LocalDateTime start = date.atTime(from);
        LocalDateTime end = date.atTime(to);
        int need = Math.max(minCapacity, 1);
        List<RoomResult> out = new ArrayList<>();
        for (Room room : rooms()) {
            List<Reservation> day = dayBookings(room.getId(), date);
            List<Reservation> clash = conflicts.checkConflict(room.getId(), start, end, ConflictChecker.HOLDS_ROOM, null);
            List<Reservation> competing = conflicts.checkConflict(room.getId(), start, end,
                EnumSet.of(Status.PENDING), null);
            Optional<RoomClosure> closed = conflicts.closure(room.getId(), start, end);
            if (closed.isPresent()) {
                out.add(new RoomResult(room, Availability.CLOSED, "Closed: " + closed.get().getReason(), day));
            } else if (room.getCapacity() < need) {
                out.add(new RoomResult(room, Availability.TOO_SMALL, "Below your " + need + "-person minimum", day));
            } else if (!clash.isEmpty()) {
                Reservation c = clash.get(0);
                out.add(new RoomResult(room, Availability.BOOKED, "Approved for " + c.getEventTitle() + " ("
                    + Fmt.range(c.getStart(), c.getEnd()) + ")", day));
            } else if (!competing.isEmpty()) {
                Reservation c = competing.get(0);
                out.add(new RoomResult(room, Availability.REQUESTED, "Also requested: " + c.getEventTitle() + " ("
                    + Fmt.range(c.getStart(), c.getEnd()) + "), pending. The coordinator approves one.", day));
            } else {
                out.add(new RoomResult(room, Availability.AVAILABLE, "", day));
            }
        }
        return out;
    }

    /** Pending and approved bookings in one room on one day. */
    public List<Reservation> dayBookings(int roomId, LocalDate date) {
        return conflicts.checkConflict(roomId, date.atStartOfDay(), date.plusDays(1).atStartOfDay(),
            ConflictChecker.HELD, null);
    }

    /** FR8: one day, every room, each booking at its exact time. */
    public Map<Room, List<Reservation>> calendar(LocalDate date) {
        Map<Room, List<Reservation>> out = new LinkedHashMap<>();
        for (Room room : rooms()) {
            out.put(room, dayBookings(room.getId(), date));
        }
        return out;
    }

    // ------------------------------------------------------------------ requests

    /** FR9, FR10, FR14: one request carries the event and its setup needs. */
    public Reservation submit(User actor, RequestForm f) {
        AuthService.requireRole(actor, Role.OFFICER);
        Room room = room(f.roomId);
        String title = f.eventTitle == null ? "" : f.eventTitle.trim();
        if (title.isEmpty()) {
            throw new ServiceException("Give the event a title.");
        }
        if (f.start == null || f.end == null || !f.end.isAfter(f.start)) {
            throw new ServiceException("End time must be after start time.");
        }
        if (f.attendance < 1 || f.attendance > room.getCapacity()) {
            throw new ServiceException(room.getName() + " holds up to " + room.getCapacity() + " people.");
        }
        LocalDate earliest = LocalDate.now().plusDays(room.getLeadTimeDays());
        if (f.start.toLocalDate().isBefore(earliest)) {
            throw new ServiceException(room.getName() + " needs " + room.getLeadTimeDays() + " day(s) of notice.");
        }
        if (title.length() > 120) {
            throw new ServiceException("Keep the event title to 120 characters.");
        }
        // Re-check on submit: the room may have closed, or been approved for someone else, since the search.
        Optional<RoomClosure> closed = conflicts.closure(room.getId(), f.start, f.end);
        if (closed.isPresent()) {
            throw new ServiceException(room.getName() + " is closed then: " + closed.get().getReason() + ".");
        }
        if (!conflicts.checkConflict(room.getId(), f.start, f.end, ConflictChecker.HOLDS_ROOM, null).isEmpty()) {
            throw new ServiceException("That room was just booked for this time. Search again.");
        }

        int[] id = new int[1];
        String av = f.avEquipment == null ? "" : f.avEquipment.trim();
        Database.inTransaction(() -> {
            id[0] = Database.add(
                "INSERT INTO reservations (requester_id, room_id, event_title, event_type, attendance,"
                    + " start_time, end_time, created_at) VALUES (?,?,?,?,?,?,?,?)",
                actor.getId(), room.getId(), title, blankToDefault(f.eventType, "Meeting"), f.attendance,
                Database.ts(f.start), Database.ts(f.end), Database.ts(LocalDateTime.now().withNano(0)));
            Database.add(
                "INSERT INTO setup_requests (reservation_id, layout, furniture, av_equipment, catering_vendor,"
                    + " crew_estimate) VALUES (?,?,?,?,?,?)",
                id[0], f.layout, trimOrNull(f.furniture), trimOrNull(av), trimOrNull(f.cateringVendor),
                estimateCrew(f.attendance, av));
            Reservation r = find(id[0]);
            notifications.notifyRole(Role.COORDINATOR, "new_request", "New request " + r.ref() + ": " + title);
        });
        return find(id[0]);
    }

    /** Officers see their own requests (FR12); staff see the whole queue, pending first (FR15). */
    public List<Reservation> listFor(User actor) {
        List<Reservation> rows;
        if (actor.is(Role.COORDINATOR) || actor.is(Role.ADMIN)) {
            rows = Database.query(RES_SELECT
                + " ORDER BY CASE WHEN r.status = 'pending' THEN 0 ELSE 1 END, r.start_time",
                ReservationService::mapReservation);
        } else {
            rows = Database.query(RES_SELECT + " WHERE r.requester_id = ? ORDER BY r.start_time",
                ReservationService::mapReservation, actor.getId());
        }
        for (Reservation r : rows) {
            r.setHasConflict(r.getStatus() == Status.PENDING && !conflictsWith(r).isEmpty());
            r.setRoomClosed(r.getStatus() == Status.PENDING && closureFor(r).isPresent());
        }
        return rows;
    }

    /** A reservation the actor is allowed to see. */
    public Reservation get(User actor, int reservationId) {
        Reservation r = find(reservationId);
        boolean staff = actor.is(Role.COORDINATOR) || actor.is(Role.ADMIN);
        if (!staff && r.getRequesterId() != actor.getId()) {
            throw new ServiceException("That is not your reservation.");
        }
        return r;
    }

    public Optional<SetupRequest> setupFor(int reservationId) {
        return Database.query("SELECT * FROM setup_requests WHERE reservation_id = ?",
            rs -> {
                int crew = rs.getInt("crew_estimate");
                Integer crewEstimate = rs.wasNull() ? null : crew;   // wasNull() must follow the getInt directly
                return new SetupRequest(rs.getInt("setup_id"), rs.getInt("reservation_id"), rs.getString("layout"),
                    rs.getString("furniture"), rs.getString("av_equipment"), rs.getString("catering_vendor"),
                    rs.getString("permit_doc_url"), crewEstimate);
            }, reservationId).stream().findFirst();
    }

    /** Other pending or approved bookings that overlap this one in the same room. */
    public List<Reservation> conflictsWith(Reservation r) {
        return conflicts.checkConflict(r.getRoomId(), r.getStart(), r.getEnd(), ConflictChecker.HELD, r.getId());
    }

    /** The closure, if any, that covers the requested room at the reservation's time. */
    public Optional<RoomClosure> closureFor(Reservation r) {
        return conflicts.closure(r.getRoomId(), r.getStart(), r.getEnd());
    }

    public List<Room> alternatesFor(Reservation r) {
        return conflicts.findAlternates(r, rooms());
    }

    /** FR13: the requester can cancel while the request is pending or approved. */
    public void cancel(User actor, int reservationId) {
        AuthService.requireRole(actor, Role.OFFICER);
        Reservation r = get(actor, reservationId);
        if (r.getStatus() != Status.PENDING && r.getStatus() != Status.APPROVED) {
            throw new ServiceException("This reservation is already closed.");
        }
        Database.update("UPDATE reservations SET status = 'cancelled' WHERE reservation_id = ?", reservationId);
    }

    /**
     * FR16, FR18: approve, optionally into another room. This is the rule that ends
     * double bookings: a request is never approved on top of an approved booking or into
     * a room that is closed for that time. Approval creates a printable work order.
     */
    public Reservation approve(User actor, int reservationId, Integer roomId, String note) {
        AuthService.requireRole(actor, Role.COORDINATOR);
        Reservation r = requirePending(reservationId);
        Room room = room(roomId == null ? r.getRoomId() : roomId);
        if (room.getCapacity() < r.getAttendance()) {
            throw new ServiceException(room.getName() + " is too small for " + r.getAttendance() + " people.");
        }
        Optional<RoomClosure> closed = conflicts.closure(room.getId(), r.getStart(), r.getEnd());
        if (closed.isPresent()) {
            throw new ServiceException(room.getName() + " is closed then (" + closed.get().getReason()
                + "). Pick an alternate room.");
        }
        String approvalNote = checkNote(note);
        List<Reservation> clash = conflicts.checkConflict(room.getId(), r.getStart(), r.getEnd(),
            ConflictChecker.HOLDS_ROOM, r.getId());
        if (!clash.isEmpty()) {
            Reservation c = clash.get(0);
            throw new ServiceException(room.getName() + " is already approved for " + c.getEventTitle() + " ("
                + Fmt.range(c.getStart(), c.getEnd()) + "). Pick an alternate room.");
        }
        Database.inTransaction(() -> {
            LocalDateTime now = LocalDateTime.now().withNano(0);
            Database.update("UPDATE reservations SET status = 'approved', room_id = ?, decided_at = ?,"
                + " decision_note = ? WHERE reservation_id = ?", room.getId(), Database.ts(now),
                approvalNote, reservationId);
            Database.add("INSERT INTO work_orders (reservation_id, generated_at) VALUES (?,?)",
                reservationId, Database.ts(now));
            notifications.notify(r.getRequesterId(), "approved", r.ref() + " approved for " + room.getName() + ".");
        });
        return find(reservationId);
    }

    /** FR17: a denial always carries a written reason for the requester. */
    public Reservation deny(User actor, int reservationId, String note) {
        AuthService.requireRole(actor, Role.COORDINATOR);
        Reservation r = requirePending(reservationId);
        String reason = note == null ? "" : note.trim();
        if (reason.isEmpty()) {
            throw new ServiceException("A denial needs a written reason.");
        }
        checkNote(reason);
        Database.inTransaction(() -> {
            Database.update("UPDATE reservations SET status = 'denied', decided_at = ?, decision_note = ?"
                + " WHERE reservation_id = ?", Database.ts(LocalDateTime.now().withNano(0)), reason, reservationId);
            notifications.notify(r.getRequesterId(), "denied", r.ref() + " was denied: " + reason);
        });
        return find(reservationId);
    }

    /** FR18: the printable work order, built from what the requester typed. */
    public WorkOrder workOrder(User actor, int reservationId) {
        AuthService.requireRole(actor, Role.COORDINATOR, Role.ADMIN);
        return Database.query("SELECT * FROM work_orders WHERE reservation_id = ?",
            rs -> new WorkOrder(rs.getInt("work_order_id"), rs.getInt("reservation_id"), rs.getString("crew_assigned"),
                rs.getString("av_tech"), rs.getString("building_manager"),
                Database.ldt(rs.getTimestamp("generated_at"))), reservationId)
            .stream().findFirst()
            .orElseThrow(() -> new ServiceException("No work order yet: the request is not approved."));
    }

    /** One crew member per 50 guests, plus one if any AV was requested. */
    public static int estimateCrew(int attendance, String avEquipment) {
        int crew = (attendance + 49) / 50;
        return crew + (avEquipment == null || avEquipment.isBlank() ? 0 : 1);
    }

    // ------------------------------------------------------------------ helpers

    private Reservation find(int reservationId) {
        return Database.query(RES_SELECT + " WHERE r.reservation_id = ?",
            ReservationService::mapReservation, reservationId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("No such reservation."));
    }

    private Reservation requirePending(int reservationId) {
        Reservation r = find(reservationId);
        if (r.getStatus() != Status.PENDING) {
            throw new ServiceException("This request has already been decided.");
        }
        return r;
    }

    static Reservation mapReservation(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("reservation_id"));
        r.setRequesterId(rs.getInt("requester_id"));
        r.setRoomId(rs.getInt("room_id"));
        r.setEventTitle(rs.getString("event_title"));
        r.setEventType(rs.getString("event_type"));
        r.setAttendance(rs.getInt("attendance"));
        r.setStart(Database.ldt(rs.getTimestamp("start_time")));
        r.setEnd(Database.ldt(rs.getTimestamp("end_time")));
        r.setStatus(Status.fromDb(rs.getString("status")));
        r.setCreatedAt(Database.ldt(rs.getTimestamp("created_at")));
        r.setDecidedAt(Database.ldt(rs.getTimestamp("decided_at")));
        r.setDecisionNote(rs.getString("decision_note"));
        r.setRoomName(rs.getString("room_name"));
        r.setRoomCapacity(rs.getInt("room_capacity"));
        r.setRequesterName(rs.getString("requester_name"));
        r.setOrgName(rs.getString("org_name"));
        return r;
    }

    /** Longest decision note; leaves room for the notification text around it (both columns hold 500). */
    public static final int MAX_NOTE = 400;

    private static String checkNote(String note) {
        String n = trimOrNull(note);
        if (n != null && n.length() > MAX_NOTE) {
            throw new ServiceException("Keep the note to " + MAX_NOTE + " characters (it is " + n.length() + ").");
        }
        return n;
    }

    private static String trimOrNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String blankToDefault(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s.trim();
    }
}
