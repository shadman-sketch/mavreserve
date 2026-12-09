package edu.uta.mavreserve.model;

import java.time.LocalDateTime;

/** A student's RSVP to an event, with check-in (event feed: future work). */
public class Rsvp {
    private final int id;
    private final int eventId;
    private final int userId;
    private final boolean checkedIn;
    private final LocalDateTime checkInTime;

    public Rsvp(int id, int eventId, int userId, boolean checkedIn, LocalDateTime checkInTime) {
        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.checkedIn = checkedIn;
        this.checkInTime = checkInTime;
    }

    public int getId() { return id; }
    public int getEventId() { return eventId; }
    public int getUserId() { return userId; }
    public boolean isCheckedIn() { return checkedIn; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
}
