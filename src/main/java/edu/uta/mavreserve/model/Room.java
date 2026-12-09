package edu.uta.mavreserve.model;

import java.util.List;

/** A bookable University Center room and the equipment installed in it. */
public class Room {
    private final int id;
    private final String name;
    private final String building;
    private final int capacity;
    private final int leadTimeDays;
    private final boolean active;
    private final List<String> equipment;

    public Room(int id, String name, String building, int capacity, int leadTimeDays,
                boolean active, List<String> equipment) {
        this.id = id;
        this.name = name;
        this.building = building;
        this.capacity = capacity;
        this.leadTimeDays = leadTimeDays;
        this.active = active;
        this.equipment = List.copyOf(equipment);
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getBuilding() { return building; }
    public int getCapacity() { return capacity; }
    public int getLeadTimeDays() { return leadTimeDays; }
    public boolean isActive() { return active; }
    public List<String> getEquipment() { return equipment; }

    @Override public String toString() { return name + " (capacity " + capacity + ")"; }
}
