
import java.sql.*;

public class TruckTracker {

    public void updateTruckStatus(String truckId, String status) {

        String sql = "UPDATE trucks SET status = ? WHERE truck_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setString(2, truckId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                ConsoleUI.ok("Truck status updated successfully!");
            } else {
                ConsoleUI.warn("Truck not found.");
            }

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public void displayTruckStatus() {

        String sql = "SELECT truck_id, driver_id, current_load, fuel_available, status FROM trucks";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            ConsoleUI.heading("TRUCK TRACKING");

            var rows = new java.util.ArrayList<String[]>();
            while (rs.next()) {
                rows.add(new String[]{"" + rs.getString("truck_id"), "" + rs.getInt("driver_id"), "" + rs.getDouble("current_load"), "" + rs.getDouble("fuel_available"), "" + rs.getString("status")});
            }
            ConsoleUI.table(rows, "Truck", "Driver", "Load", "Fuel", "Status");

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}
