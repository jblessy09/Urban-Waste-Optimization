
import java.util.*;

public class Allocation {

    public Truck allocateTruck(List<Truck> trucks, WasteRequest request) {

        Truck selectedTruck = null;
        double minimumRemainingCapacity = Double.MAX_VALUE;

        for (Truck truck : trucks) {

            if (truck.canCollect(request.wasteQuantity)) {

                double remaining = truck.getRemainingCapacity()
                                      - request.wasteQuantity;

                if (remaining < minimumRemainingCapacity) {
                    minimumRemainingCapacity = remaining;
                    selectedTruck = truck;
                }
            }
        }

        return selectedTruck;
    }

    public Map<Truck, Double> redistributeWaste(
            List<Truck> trucks, double wasteQuantity) {

        Map<Truck, Double> distribution = new LinkedHashMap<>();
        double remainingWaste = wasteQuantity;

        for (Truck truck : trucks) {

            if (truck.isAvailable()
                    && truck.getRemainingCapacity() > 0) {

                double assignedQuantity = Math.min(
                    truck.getRemainingCapacity(),
                    remainingWaste
                );

                distribution.put(truck, assignedQuantity);
                remainingWaste -= assignedQuantity;

                if (remainingWaste <= 0) {
                    break;
                }
            }
        }

        if (remainingWaste > 0) {
            ConsoleUI.warn("Insufficient total truck capacity.");
            distribution.clear();
        }

        return distribution;
    }
}
