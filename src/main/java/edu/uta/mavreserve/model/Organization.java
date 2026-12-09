package edu.uta.mavreserve.model;

/** A registered student organization. Officers belong to one. */
public class Organization {
    private final int id;
    private final String name;
    private final String status;

    public Organization(int id, String name, String status) {
        this.id = id;
        this.name = name;
        this.status = status;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
}
