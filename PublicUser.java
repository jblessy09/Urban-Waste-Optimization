import java.sql.*;
import java.util.Scanner;

public class PublicUser extends User {

    PublicUser(int userId, String username, String password, String fullName) {
        super(userId, username, password, fullName, "PUBLIC");
    }

    public void showMenu() {

        Scanner sc = ConsoleUI.sc;
        int choice;

        do {
            ConsoleUI.menu("PUBLIC USER DASHBOARD", "Report Excess Waste", "View Request Status", "Logout");
            choice = ConsoleUI.readInt("Enter choice");

            switch (choice) {
                case 1:
                    reportWaste(sc);
                    break;

                case 2:
                    viewStatus();
                    break;

                case 3:
                    ConsoleUI.ok("Logged out successfully.");
                    break;

                default:
                    ConsoleUI.warn("Invalid choice.");
            }

        } while (choice != 3);
    }

    public void reportWaste(Scanner sc) {

        try {
            Connection con = DBConnection.getConnection();

            ConsoleUI.heading("AVAILABLE AREAS");

            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM areas");

            while (rs.next()) {
                System.out.println(rs.getInt("area_id") + ". " +
                                   rs.getString("area_name"));
            }

            int areaId = ConsoleUI.readInt("Enter Area ID");

            ConsoleUI.heading("PICKUP POINTS");

            PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM pickup_points WHERE area_id = ?"
            );

            ps.setInt(1, areaId);
            rs = ps.executeQuery();

            while (rs.next()) {
                System.out.println(rs.getInt("point_id") + ". " +
                                   rs.getString("point_name"));
            }

            int pointId = ConsoleUI.readInt("Enter Point ID");

PreparedStatement check = con.prepareStatement(
    "SELECT point_id FROM pickup_points WHERE point_id = ? AND area_id = ?"
);

check.setInt(1, pointId);
check.setInt(2, areaId);

ResultSet checkRs = check.executeQuery();

if (!checkRs.next()) {
    ConsoleUI.warn("Invalid Point ID for this Area!");
    con.close();
    return;
}

            double quantity = ConsoleUI.readQuantity("Enter Waste Quantity (kg)");


            String urgency = ConsoleUI.readText("Enter Urgency (LOW/MEDIUM/HIGH)").toUpperCase();

            if (!urgency.matches("LOW|MEDIUM|HIGH")) {
                ConsoleUI.error("Urgency must be LOW, MEDIUM or HIGH. Request not saved.");
                con.close();
                return;
            }

            String sql = "INSERT INTO waste_requests "
                       + "(user_id, area_id, point_id, waste_quantity, urgency) "
                       + "VALUES (?, ?, ?, ?, ?)";

            ps = con.prepareStatement(sql);
            ps.setInt(1, userId);
            ps.setInt(2, areaId);
            ps.setInt(3, pointId);
            ps.setDouble(4, quantity);
            ps.setString(5, urgency);

            ps.executeUpdate();

            ConsoleUI.ok("Waste request submitted successfully!");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public void viewStatus() {

        try {
            Connection con = DBConnection.getConnection();

            String sql = "SELECT * FROM waste_requests WHERE user_id = ?";

            PreparedStatement ps = con.prepareStatement(sql);
            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            ConsoleUI.heading("MY WASTE REQUESTS");

            var rows = new java.util.ArrayList<String[]>();
            while (rs.next()) {
                rows.add(new String[]{"" + rs.getInt("request_id"), "" + rs.getDouble("waste_quantity"), "" + rs.getString("urgency"), "" + rs.getString("status")});
            }
            ConsoleUI.table(rows, "Request ID", "Quantity (kg)", "Urgency", "Status");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}