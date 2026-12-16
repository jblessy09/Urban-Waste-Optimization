
public class FuelChecker {

    private static final double FUEL_PER_KM = 0.2;

    public FuelResult checkFuel(Truck truck, double distance) {

        double requiredFuel = distance * FUEL_PER_KM;

        boolean sufficient = truck.getFuelAvailable() >= requiredFuel;

        return new FuelResult(
            sufficient,
            requiredFuel,
            truck.getFuelAvailable()
        );
    }
}
