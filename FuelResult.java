
public class FuelResult {

    private boolean sufficientFuel;
    private double requiredFuel;
    private double availableFuel;

    public FuelResult(boolean sufficientFuel,
                      double requiredFuel,
                      double availableFuel) {

        this.sufficientFuel = sufficientFuel;
        this.requiredFuel = requiredFuel;
        this.availableFuel = availableFuel;
    }

    public boolean isSufficientFuel() {
        return sufficientFuel;
    }

    public double getRequiredFuel() {
        return requiredFuel;
    }

    public double getAvailableFuel() {
        return availableFuel;
    }
}
