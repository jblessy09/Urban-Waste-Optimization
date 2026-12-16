
public class Truck {

    private String truckId;
    private int driverId;
    private double capacity;
    private double currentLoad;
    private double fuelAvailable;
    private String status;

    public Truck(String truckId, int driverId, double capacity,
                 double currentLoad, double fuelAvailable, String status) {

        this.truckId = truckId;
        this.driverId = driverId;
        this.capacity = capacity;
        this.currentLoad = currentLoad;
        this.fuelAvailable = fuelAvailable;
        this.status = status;
    }

    public String getTruckId() {
        return truckId;
    }

    public int getDriverId() {
        return driverId;
    }

    public double getCapacity() {
        return capacity;
    }

    public double getCurrentLoad() {
        return currentLoad;
    }

    public double getFuelAvailable() {
        return fuelAvailable;
    }

    public String getStatus() {
        return status;
    }

    public double getRemainingCapacity() {
        return capacity - currentLoad;
    }

    public boolean isAvailable() {
        return status.equalsIgnoreCase("AVAILABLE");
    }

    public boolean canCollect(double quantity) {
        return isAvailable() && getRemainingCapacity() >= quantity;
    }
}
