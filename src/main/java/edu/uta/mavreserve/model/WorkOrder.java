package edu.uta.mavreserve.model;

import java.time.LocalDateTime;

/** The setup crew's sheet, generated when a reservation is approved. */
public class WorkOrder {
    private final int id;
    private final int reservationId;
    private final String crewAssigned;
    private final String avTech;
    private final String buildingManager;
    private final LocalDateTime generatedAt;

    public WorkOrder(int id, int reservationId, String crewAssigned, String avTech,
                     String buildingManager, LocalDateTime generatedAt) {
        this.id = id;
        this.reservationId = reservationId;
        this.crewAssigned = crewAssigned;
        this.avTech = avTech;
        this.buildingManager = buildingManager;
        this.generatedAt = generatedAt;
    }

    public int getId() { return id; }
    public int getReservationId() { return reservationId; }
    public String getCrewAssigned() { return crewAssigned; }
    public String getAvTech() { return avTech; }
    public String getBuildingManager() { return buildingManager; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
}
