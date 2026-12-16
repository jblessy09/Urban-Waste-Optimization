
import java.sql.*;
import java.util.*;

public class RequestQueue {

    private PriorityQueue<WasteRequest> requests;

    public RequestQueue() {
        requests = new PriorityQueue<>(
            Comparator.comparingInt(WasteRequest::getPriority)
        );
    }

    public void addRequest(WasteRequest request) {
        requests.add(request);
    }

    public WasteRequest getNextRequest() {
        return requests.poll();
    }

    public boolean isEmpty() {
        return requests.isEmpty();
    }

    public int getRequestCount() {
        return requests.size();
    }

    public void loadPendingRequests() {

        String sql = "SELECT * FROM waste_requests WHERE status='PENDING'";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {

                WasteRequest request = new WasteRequest(
                    rs.getInt("user_id"),
                    rs.getInt("area_id"),
                    rs.getInt("point_id"),
                    rs.getDouble("waste_quantity"),
                    rs.getString("urgency")
                );

                addRequest(request);
            }

            System.out.println("Pending requests loaded: " + getRequestCount());

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public void displayPriorityOrder() {

        PriorityQueue<WasteRequest> temp = new PriorityQueue<>(requests);

        ConsoleUI.heading("WASTE REQUEST PRIORITY QUEUE");

        var rows = new java.util.ArrayList<String[]>();
            while (!temp.isEmpty()) {
                WasteRequest request = temp.poll(); rows.add(new String[]{request.urgency, "" + request.wasteQuantity, "" + request.pointId});
            }
            ConsoleUI.table(rows, "Priority", "Quantity (kg)", "Point");
    }
}
