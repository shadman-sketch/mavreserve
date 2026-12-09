package edu.uta.mavreserve.model;

/**
 * A person who signs in. Role is an attribute of User, not its own class:
 * it is a label that decides which screens and actions the person gets.
 */
public class User {

    public enum Role {
        STUDENT("Student"), OFFICER("Org officer"),
        COORDINATOR("Facility coordinator"), ADMIN("System administrator");

        private final String label;
        Role(String label) { this.label = label; }
        public String label() { return label; }
        public String dbValue() { return name().toLowerCase(); }
        public static Role fromDb(String v) { return valueOf(v.toUpperCase()); }
    }

    private final int id;
    private final Integer orgId;
    private final String orgName;
    private final String email;
    private final String fullName;
    private final String phone;
    private final Role role;
    private final String status;

    public User(int id, Integer orgId, String orgName, String email, String fullName,
                String phone, Role role, String status) {
        this.id = id;
        this.orgId = orgId;
        this.orgName = orgName;
        this.email = email;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.status = status;
    }

    public int getId() { return id; }
    public Integer getOrgId() { return orgId; }
    public String getOrgName() { return orgName; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public Role getRole() { return role; }
    public String getStatus() { return status; }
    public boolean is(Role r) { return role == r; }
}
