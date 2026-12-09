package edu.uta.mavreserve.service;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.Reservation;
import edu.uta.mavreserve.model.Reservation.Status;
import edu.uta.mavreserve.model.Room;
import edu.uta.mavreserve.model.RoomClosure;

import java.sql.Date;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * FR11: the single source of truth for "is this room free?".
 *
 * Two bookings overlap when each one starts before the other ends:
 *     existing.start < new.end  AND  existing.end > new.start
 * So back-to-back bookings (one ends at 2:00, the next starts at 2:00) do not overlap.
 * Search, submit, the queue's conflict flag and approval all use this one rule.
 *
 * Booking policy: only an APPROVED booking holds a room. A pending request does not hold it;
 * overlapping pending requests compete, the queue flags them, and the coordinator approves one.
 * Closures always block. Search, submit, approval and the alternate-room list all apply this.
 */
public class ConflictChecker {

    /** Bookings shown on a room's day and flagged as competing in the queue. */
    public static final Set<Status> HELD = EnumSet.of(Status.PENDING, Status.APPROVED);
    /** Bookings that actually hold a room. Policy: only an approved booking does; pending requests compete. */
    public static final Set<Status> HOLDS_ROOM = EnumSet.of(Status.APPROVED);

    /** Reservations in this room, in the given statuses, that overlap [start, end). */
    public List<Reservation> checkConflict(int roomId, LocalDateTime start, LocalDateTime end,
                                           Set<Status> statuses, Integer excludeId) {
        String marks = statuses.stream().map(s -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(roomId);
        statuses.forEach(s -> args.add(s.dbValue()));
        args.add(Database.ts(end));
        args.add(Database.ts(start));
        args.add(excludeId == null ? -1 : excludeId);
        return Database.query(
            ReservationService.RES_SELECT
                + " WHERE r.room_id = ? AND r.status IN (" + marks + ")"
                + " AND r.start_time < ? AND r.end_time > ? AND r.reservation_id <> ?"
                + " ORDER BY r.start_time",
            ReservationService::mapReservation, args.toArray());
    }

    /** A closure (maintenance etc.) covering any day of the window, if there is one. */
    public Optional<RoomClosure> closure(int roomId, LocalDateTime start, LocalDateTime end) {
        return Database.query(
            "SELECT * FROM room_closures WHERE room_id = ? AND start_date <= ? AND end_date >= ?",
            rs -> new RoomClosure(rs.getInt("closure_id"), rs.getInt("room_id"),
                rs.getDate("start_date").toLocalDate(), rs.getDate("end_date").toLocalDate(),
                rs.getString("reason")),
            roomId, Date.valueOf(end.toLocalDate()), Date.valueOf(start.toLocalDate()))
            .stream().findFirst();
    }

    /** Other active rooms that fit the headcount, are open, and have no approved booking in the window. */
    public List<Room> findAlternates(Reservation r, List<Room> allRooms) {
        return allRooms.stream()
            .filter(room -> room.getId() != r.getRoomId())
            .filter(room -> room.getCapacity() >= r.getAttendance())
            .filter(room -> checkConflict(room.getId(), r.getStart(), r.getEnd(), HOLDS_ROOM, null).isEmpty())
            .filter(room -> closure(room.getId(), r.getStart(), r.getEnd()).isEmpty())
            .sorted((a, b) -> Integer.compare(a.getCapacity(), b.getCapacity()))
            .collect(Collectors.toList());
    }
}
