package edu.uta.mavreserve.model;

import java.time.LocalDateTime;

/**
 * The hub of the model: who asked for which room, when, and where the request stands.
 * The display fields (room name, requester name, org name) are filled by joins.
 */
public class Reservation {

    public enum Status {
        PENDING, APPROVED, DENIED, CANCELLED;
        public String dbValue() { return name().toLowerCase(); }
        public String label() { return name().charAt(0) + name().substring(1).toLowerCase(); }
        public static Status fromDb(String v) { return valueOf(v.toUpperCase()); }
    }

    private int id;
    private int requesterId;
    private int roomId;
    private String eventTitle;
    private String eventType;
    private int attendance;
    private LocalDateTime start;
    private LocalDateTime end;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime decidedAt;
    private String decisionNote;

    // Display fields from joins
    private String roomName;
    private int roomCapacity;
    private String requesterName;
    private String orgName;
    private boolean hasConflict;
    private boolean roomClosed;

    public String ref() { return String.format("RSV-%d-%04d", createdAt.getYear(), id); }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getRequesterId() { return requesterId; }
    public void setRequesterId(int v) { this.requesterId = v; }
    public int getRoomId() { return roomId; }
    public void setRoomId(int v) { this.roomId = v; }
    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String v) { this.eventTitle = v; }
    public String getEventType() { return eventType; }
    public void setEventType(String v) { this.eventType = v; }
    public int getAttendance() { return attendance; }
    public void setAttendance(int v) { this.attendance = v; }
    public LocalDateTime getStart() { return start; }
    public void setStart(LocalDateTime v) { this.start = v; }
    public LocalDateTime getEnd() { return end; }
    public void setEnd(LocalDateTime v) { this.end = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { this.status = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime v) { this.decidedAt = v; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String v) { this.decisionNote = v; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String v) { this.roomName = v; }
    public int getRoomCapacity() { return roomCapacity; }
    public void setRoomCapacity(int v) { this.roomCapacity = v; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String v) { this.requesterName = v; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String v) { this.orgName = v; }
    public boolean hasConflict() { return hasConflict; }
    /** True when the requested room is closed for this time (set by ReservationService.listFor). */
    public boolean roomClosed() { return roomClosed; }
    public void setRoomClosed(boolean roomClosed) { this.roomClosed = roomClosed; }
    public void setHasConflict(boolean v) { this.hasConflict = v; }
}
