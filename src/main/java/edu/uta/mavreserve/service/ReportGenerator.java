package edu.uta.mavreserve.service;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.Reservation.Status;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** FR22: every number here comes from one query over the reservations table. */
public class ReportGenerator {

    /** One room's approved bookings and booked hours. */
    public static final class RoomUsage {
        private final String room;
        private final int capacity;
        private int bookings;
        private double hours;

        RoomUsage(String room, int capacity) {
            this.room = room;
            this.capacity = capacity;
        }

        public String getRoom() { return room; }
        public int getCapacity() { return capacity; }
        public int getBookings() { return bookings; }
        public double getHours() { return hours; }
    }

    public Map<Status, Integer> statusCounts() {
        Map<Status, Integer> counts = new EnumMap<>(Status.class);
        for (Status s : Status.values()) {
            counts.put(s, 0);
        }
        Database.query("SELECT status, COUNT(*) FROM reservations GROUP BY status",
            rs -> counts.put(Status.fromDb(rs.getString(1)), rs.getInt(2)));
        return counts;
    }

    public List<RoomUsage> utilization() {
        Map<String, RoomUsage> byRoom = new LinkedHashMap<>();
        Database.query(
            "SELECT rm.name, rm.capacity, r.start_time, r.end_time FROM rooms rm"
                + " LEFT JOIN reservations r ON r.room_id = rm.room_id AND r.status = 'approved'"
                + " ORDER BY rm.capacity DESC, rm.name",
            rs -> {
                String name = rs.getString(1);
                int capacity = rs.getInt(2);
                RoomUsage u = byRoom.computeIfAbsent(name, n -> new RoomUsage(n, capacity));
                if (rs.getTimestamp(3) != null) {
                    u.bookings++;
                    u.hours += hoursBetween(Database.ldt(rs.getTimestamp(3)), Database.ldt(rs.getTimestamp(4)));
                }
                return u;
            });
        return List.copyOf(byRoom.values());
    }

    /** Average hours from submission to the coordinator's decision (approvals and denials). */
    public OptionalDouble avgTurnaroundHours() {
        return Database.query(
            "SELECT created_at, decided_at FROM reservations WHERE decided_at IS NOT NULL",
            rs -> hoursBetween(Database.ldt(rs.getTimestamp(1)), Database.ldt(rs.getTimestamp(2))))
            .stream().mapToDouble(Double::doubleValue).average();
    }

    static double hoursBetween(LocalDateTime a, LocalDateTime b) {
        return Duration.between(a, b).toMinutes() / 60.0;
    }
}
