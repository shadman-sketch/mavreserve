package edu.uta.mavreserve.model;

import java.time.LocalDate;

/** A period when a room cannot be booked (maintenance, renovation...). */
public class RoomClosure {
    private final int id;
    private final int roomId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String reason;

    public RoomClosure(int id, int roomId, LocalDate startDate, LocalDate endDate, String reason) {
        this.id = id;
        this.roomId = roomId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reason = reason;
    }

    public int getId() { return id; }
    public int getRoomId() { return roomId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getReason() { return reason; }
}
