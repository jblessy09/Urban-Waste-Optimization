import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CollectionDAO {

    public void addCollection(String truckId, int pointId, double quantity) {

        try {
            Connection con = DBConnection.getConnection();

            String sql = "INSERT INTO collection_records "
                       + "(truck_id, point_id, waste_collected, collection_date) "
                       + "VALUES (?, ?, ?, CURDATE())";

            PreparedStatement ps = con.prepareStatement(sql);

            ps.setString(1, truckId);
            ps.setInt(2, pointId);
            ps.setDouble(3, quantity);

            ps.executeUpdate();

            ConsoleUI.ok("Collection saved successfully!");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public void viewCollections() {

        ConsoleUI.heading("COLLECTION RECORDS");
        try {
            Connection con = DBConnection.getConnection();

            String sql = "SELECT * FROM collection_records";
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            var rows = new java.util.ArrayList<String[]>();
            while (rs.next()) {
                rows.add(new String[]{"" + rs.getInt("record_id"), "" + rs.getString("truck_id"), "" + rs.getInt("point_id"), "" + rs.getDouble("waste_collected"), "" + rs.getDate("collection_date")});
            }
            ConsoleUI.table(rows, "Record", "Truck", "Point", "Waste (kg)", "Date");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}