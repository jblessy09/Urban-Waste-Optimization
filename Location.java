
public class Location {

    int pointId;
    String locationName;

    public Location(int pointId, String locationName) {
        this.pointId = pointId;
        this.locationName = locationName;
    }

    public int getPointId() {
        return pointId;
    }

    public String getLocationName() {
        return locationName;
    }
}
