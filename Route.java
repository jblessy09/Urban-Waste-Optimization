
import java.util.*;

public class Route {

    private List<Integer> locations;
    private double totalDistance;

    public Route(List<Integer> locations, double totalDistance) {
        this.locations = locations;
        this.totalDistance = totalDistance;
    }

    public List<Integer> getLocations() {
        return locations;
    }

    public double getTotalDistance() {
        return totalDistance;
    }

    public void displayRoute() {
        ConsoleUI.heading("OPTIMIZED ROUTE");
        System.out.println("Route: " + locations);
        System.out.printf("Total Distance: %.2f km%n", totalDistance);
    }
}
