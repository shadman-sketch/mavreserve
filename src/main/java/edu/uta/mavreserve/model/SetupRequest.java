package edu.uta.mavreserve.model;

/** Layout, furniture, AV and catering needs, captured once with the reservation. */
public class SetupRequest {
    private final int id;
    private final int reservationId;
    private final String layout;
    private final String furniture;
    private final String avEquipment;
    private final String cateringVendor;
    private final String permitDocUrl;
    private final Integer crewEstimate;

    public SetupRequest(int id, int reservationId, String layout, String furniture, String avEquipment,
                        String cateringVendor, String permitDocUrl, Integer crewEstimate) {
        this.id = id;
        this.reservationId = reservationId;
        this.layout = layout;
        this.furniture = furniture;
        this.avEquipment = avEquipment;
        this.cateringVendor = cateringVendor;
        this.permitDocUrl = permitDocUrl;
        this.crewEstimate = crewEstimate;
    }

    public int getId() { return id; }
    public int getReservationId() { return reservationId; }
    public String getLayout() { return layout; }
    public String getFurniture() { return furniture; }
    public String getAvEquipment() { return avEquipment; }
    public String getCateringVendor() { return cateringVendor; }
    public String getPermitDocUrl() { return permitDocUrl; }
    public Integer getCrewEstimate() { return crewEstimate; }
}
