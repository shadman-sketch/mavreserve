package edu.uta.mavreserve.model;

import java.time.LocalDateTime;

/** An in-app message to one user (new request, approved, denied). */
public class Notification {
    private final int id;
    private final int userId;
    private final String type;
    private final String channel;
    private final String message;
    private final LocalDateTime sentAt;

    public Notification(int id, int userId, String type, String channel, String message, LocalDateTime sentAt) {
        this.id = id;
        this.userId = userId;
        this.type = type;
        this.channel = channel;
        this.message = message;
        this.sentAt = sentAt;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getType() { return type; }
    public String getChannel() { return channel; }
    public String getMessage() { return message; }
    public LocalDateTime getSentAt() { return sentAt; }
}
