package edu.uta.mavreserve.model;

import java.time.LocalDateTime;

/** A public event published from an approved reservation (event feed: future work). */
public class Event {
    private final int id;
    private final int reservationId;
    private final LocalDateTime publishedAt;
    private final Integer capacity;

    public Event(int id, int reservationId, LocalDateTime publishedAt, Integer capacity) {
        this.id = id;
        this.reservationId = reservationId;
        this.publishedAt = publishedAt;
        this.capacity = capacity;
    }

    public int getId() { return id; }
    public int getReservationId() { return reservationId; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public Integer getCapacity() { return capacity; }
}
