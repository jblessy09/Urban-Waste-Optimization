
public class WasteRequest {

    int requestId;
    int userId;
    int areaId;
    int pointId;
    double wasteQuantity;
    String urgency;
    String status;

    public WasteRequest(int userId, int areaId, int pointId,
                        double wasteQuantity, String urgency) {

        this.userId = userId;
        this.areaId = areaId;
        this.pointId = pointId;
        this.wasteQuantity = wasteQuantity;
        this.urgency = urgency;
        this.status = "PENDING";
    }

    public int getRequestId() {
        return requestId;
    }

    public int getPointId() {
        return pointId;
    }

    public double getWasteQuantity() {
        return wasteQuantity;
    }

    public String getUrgency() {
        return urgency;
    }

    public String getStatus() {
        return status;
    }

    public int getPriority() {

        switch (urgency.toUpperCase()) {
            case "HIGH":
                return 1;

            case "MEDIUM":
                return 2;

            case "LOW":
                return 3;

            default:
                return 4;
        }
    }
}
