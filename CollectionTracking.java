import java.util.ArrayList;

public class CollectionTracking {

    ArrayList<String> records = new ArrayList<>();

    public void addRecord(String truckId, String point, double quantity,
                          CollectionStatus status) {

        String record = truckId + " | " + point + " | "
                        + quantity + " kg | " + status;

        records.add(record);

        System.out.println("Collection record added successfully!");
    }

    public void viewRecords() {

        System.out.println("\n--- COLLECTION RECORDS ---");

        for (String record : records) {
            System.out.println(record);
        }
    }
}