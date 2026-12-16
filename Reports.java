import java.sql.*;
import java.util.ArrayList;

public class Reports {

    public void generateReport() {

        ArrayList<Double> quantities = new ArrayList<>();

        try {
            Connection con = DBConnection.getConnection();

            String sql = "SELECT waste_collected FROM collection_records";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                quantities.add(rs.getDouble("waste_collected"));
            }

            double total = quantities.stream()
                                     .mapToDouble(Double::doubleValue)
                                     .sum();

            ConsoleUI.heading("COLLECTION REPORT");
            System.out.println("Total Records: " + quantities.size());
            System.out.println("Total Waste Collected: " + total + " kg");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}