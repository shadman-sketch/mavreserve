package edu.uta.mavreserve.model;

/** A type of equipment (projector, microphones, stage...). Rooms M-N Equipment. */
public class Equipment {
    private final int id;
    private final String name;
    private final String category;

    public Equipment(int id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
}
