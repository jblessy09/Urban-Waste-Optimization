import java.sql.*;
import java.util.*;

public class Driver extends User {

    Driver(int userId, String username, String password, String fullName) {
        super(userId, username, password, fullName, "DRIVER");
    }

    public void showMenu() {
        StaffCoordination staff = new StaffCoordination();
        int choice;

        do {
            ConsoleUI.menu("DRIVER DASHBOARD",
                    "View Assigned Route",
                    "Update Collection",
                    "Request Assistance",
                    "View / Accept Assistance Requests",
                    "Complete Accepted Assistance",
                    "Send Message",
                    "View Messages",
                    "Logout");
            choice = ConsoleUI.readInt("Enter choice");

            switch (choice) {
                case 1:
                    viewAssignedRoute();
                    break;
                case 2:
                    CollectionDAO dao = new CollectionDAO();
                    String truckId = ConsoleUI.readText("Enter Truck ID");
                    int pointId = ConsoleUI.readInt("Enter Pickup Point ID");
                    double quantity = ConsoleUI.readQuantity("Enter Waste Collected (kg)");
                    dao.addCollection(truckId, pointId, quantity);
                    break;
                case 3:
                    requestAssistance();
                    break;
                case 4:
                    viewAndAcceptAssistanceRequests();
                    break;
                case 5:
                    completeAcceptedAssistance();
                    break;
                case 6:
                    int receiverId = ConsoleUI.readInt("Enter receiver User ID");
                    String message = ConsoleUI.readText("Enter message");
                    staff.sendMessage(userId, receiverId, message);
                    break;
                case 7:
                    staff.viewMessages(userId);
                    break;
                case 8:
                    ConsoleUI.ok("Logged out successfully.");
                    break;
                default:
                    ConsoleUI.warn("Invalid choice.");
            }
        } while (choice != 8);
    }

    private void requestAssistance() {
        double quantity = ConsoleUI.readQuantity("Enter Waste Quantity Requiring Assistance (kg)");
        int pickupPoint = ConsoleUI.readInt("Enter Pickup Point ID for Assistance");

        String sql = "INSERT INTO assistance_requests "
                + "(requesting_truck, waste_quantity, status, requesting_point) "
                + "SELECT truck_id, ?, 'PENDING', ? FROM trucks WHERE driver_id = ?";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                ConsoleUI.error("Database connection unavailable.");
                return;
            }
            if (!pickupPointExists(con, pickupPoint)) {
                ConsoleUI.warn("That pickup point does not exist. Check pickup_points and try again.");
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setDouble(1, quantity);
                ps.setInt(2, pickupPoint);
                ps.setInt(3, userId);
                if (ps.executeUpdate() > 0) {
                    ConsoleUI.ok("Assistance request submitted. It is now visible to other drivers.");
                } else {
                    ConsoleUI.warn("No truck is assigned to this driver.");
                }
            }
        } catch (SQLException e) {
            ConsoleUI.error("Could not submit assistance request: " + e.getMessage());
            ConsoleUI.info("If this is the first run, execute assistance_enhancements.sql in MySQL Workbench.");
        }
    }

    private void viewAndAcceptAssistanceRequests() {
        String sql = "SELECT ar.assistance_id, ar.requesting_truck, u.full_name AS requester, "
                + "ar.waste_quantity, ar.requesting_point, pp.point_name, ar.created_at "
                + "FROM assistance_requests ar "
                + "JOIN trucks rt ON rt.truck_id = ar.requesting_truck "
                + "JOIN users u ON u.user_id = rt.driver_id "
                + "LEFT JOIN pickup_points pp ON pp.point_id = ar.requesting_point "
                + "WHERE ar.status = 'PENDING' AND ar.requesting_point IS NOT NULL AND rt.driver_id <> ? "
                + "ORDER BY ar.created_at, ar.assistance_id";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                ConsoleUI.error("Database connection unavailable.");
                return;
            }
            String capacitySql = "SELECT truck_id, capacity - current_load AS available_capacity "
                    + "FROM trucks WHERE driver_id = ?";
            try (PreparedStatement capacityPs = con.prepareStatement(capacitySql)) {
                capacityPs.setInt(1, userId);
                try (ResultSet capacityRs = capacityPs.executeQuery()) {
                    if (!capacityRs.next()) {
                        ConsoleUI.warn("No truck is assigned to your driver account.");
                        return;
                    }
                    System.out.printf(Locale.US, "Your truck: %s | Available capacity: %.2f kg%n",
                            capacityRs.getString("truck_id"), capacityRs.getDouble("available_capacity"));
                }
            }

            List<Integer> ids = new ArrayList<>();
            List<String[]> rows = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getInt("assistance_id"));
                        rows.add(new String[]{String.valueOf(rs.getInt("assistance_id")),
                                rs.getString("requesting_truck"), rs.getString("requester"),
                                String.valueOf(rs.getDouble("waste_quantity")),
                                String.valueOf(rs.getInt("requesting_point")),
                                rs.getString("point_name") == null ? "Unknown" : rs.getString("point_name"),
                                String.valueOf(rs.getTimestamp("created_at"))});
                    }
                }
            }

            ConsoleUI.heading("OPEN ASSISTANCE REQUESTS");
            ConsoleUI.table(rows, "Request", "From Truck", "Requested By", "Waste kg", "Point ID", "Pickup Point", "Created");
            if (ids.isEmpty()) return;

            int selectedId = ConsoleUI.readInt("Enter Request ID to accept (0 to go back)");
            if (selectedId == 0) return;
            if (!ids.contains(selectedId)) {
                ConsoleUI.warn("Select a request ID from the displayed list.");
                return;
            }
            acceptAssistanceRequest(selectedId);
        } catch (SQLException e) {
            ConsoleUI.error("Unable to load assistance requests: " + e.getMessage());
            ConsoleUI.info("Run assistance_enhancements.sql before using this feature.");
        }
    }

    private void acceptAssistanceRequest(int requestId) {
        Graph graph = new Graph();
        graph.loadRoadsFromDatabase();

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                ConsoleUI.error("Database connection unavailable.");
                return;
            }
            con.setAutoCommit(false);
            try {
                String requestSql = "SELECT requesting_truck, waste_quantity, requesting_point, status "
                        + "FROM assistance_requests WHERE assistance_id = ? FOR UPDATE";
                String requestingTruck;
                double quantity;
                int destination;
                try (PreparedStatement ps = con.prepareStatement(requestSql)) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"PENDING".equalsIgnoreCase(rs.getString("status"))) {
                            throw new SQLException("This request has already been accepted or is no longer pending.");
                        }
                        requestingTruck = rs.getString("requesting_truck");
                        quantity = rs.getDouble("waste_quantity");
                        destination = rs.getInt("requesting_point");
                        if (rs.wasNull()) throw new SQLException("The request has no pickup point. Ask the requester to submit it again.");
                    }
                }

                String truckSql = "SELECT truck_id, capacity, current_load FROM trucks WHERE driver_id = ? FOR UPDATE";
                String assistingTruck;
                double remainingCapacity;
                try (PreparedStatement ps = con.prepareStatement(truckSql)) {
                    ps.setInt(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("No truck is assigned to your driver account.");
                        assistingTruck = rs.getString("truck_id");
                        remainingCapacity = rs.getDouble("capacity") - rs.getDouble("current_load");
                    }
                }
                if (assistingTruck.equals(requestingTruck)) throw new SQLException("You cannot accept your own truck's request.");
                if (remainingCapacity + 0.000001 < quantity) {
                    throw new SQLException(String.format(Locale.US,
                            "Insufficient capacity. Required: %.2f kg; available: %.2f kg.", quantity, remainingCapacity));
                }

                int source = getTruckCurrentPoint(con, assistingTruck);
                if (source < 0) throw new SQLException("Could not determine your truck's starting point from its area or active route.");
                List<Integer> path = graph.shortestPath(source, destination);
                if (path.isEmpty()) throw new SQLException("No road route exists between your truck's location and the assistance pickup point.");
                double distance = calculatePathDistance(graph, path);

                String routeSql = "INSERT INTO truck_routes (truck_id, source_point, destination_point, distance, status) "
                        + "VALUES (?, ?, ?, ?, 'ASSIGNED')";
                int routeId;
                try (PreparedStatement ps = con.prepareStatement(routeSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, assistingTruck);
                    ps.setInt(2, source);
                    ps.setInt(3, destination);
                    ps.setDouble(4, distance);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Could not save the assistance route.");
                        routeId = keys.getInt(1);
                    }
                }

                String updateTruck = "UPDATE trucks SET current_load = current_load + ?, status = 'BUSY' "
                        + "WHERE truck_id = ? AND capacity - current_load >= ?";
                try (PreparedStatement ps = con.prepareStatement(updateTruck)) {
                    ps.setDouble(1, quantity);
                    ps.setString(2, assistingTruck);
                    ps.setDouble(3, quantity);
                    if (ps.executeUpdate() != 1) throw new SQLException("Truck capacity changed. Please refresh and try again.");
                }

                String updateRequest = "UPDATE assistance_requests SET status = 'ACCEPTED', assigned_truck = ?, "
                        + "accepted_by_truck = ?, accepted_by_driver = ?, route_distance = ?, route_id = ? "
                        + "WHERE assistance_id = ? AND status = 'PENDING'";
                try (PreparedStatement ps = con.prepareStatement(updateRequest)) {
                    ps.setString(1, assistingTruck);
                    ps.setString(2, assistingTruck);
                    ps.setInt(3, userId);
                    ps.setDouble(4, distance);
                    ps.setInt(5, routeId);
                    ps.setInt(6, requestId);
                    if (ps.executeUpdate() != 1) throw new SQLException("Another driver accepted this request first.");
                }

                con.commit();
                ConsoleUI.heading("ASSISTANCE ACCEPTED - SHORTEST ROUTE");
                System.out.println("Request ID       : " + requestId);
                System.out.println("Your Truck       : " + assistingTruck);
                System.out.println("Pickup Point     : " + destination);
                System.out.println("Reserved Waste   : " + quantity + " kg");
                System.out.println("Shortest Route   : " + path);
                System.out.printf(Locale.US, "Route Distance   : %.2f km%n", distance);
                ConsoleUI.ok("Request accepted. The route is saved under your assigned truck.");
            } catch (Exception e) {
                con.rollback();
                ConsoleUI.error("Could not accept assistance: " + e.getMessage());
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ConsoleUI.error("Database error while accepting assistance: " + e.getMessage());
        }
    }

    private void completeAcceptedAssistance() {
        String sql = "SELECT assistance_id, requesting_truck, waste_quantity, requesting_point, route_id "
                + "FROM assistance_requests WHERE accepted_by_driver = ? AND status = 'ACCEPTED' ORDER BY assistance_id";
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                ConsoleUI.error("Database connection unavailable.");
                return;
            }
            List<Integer> ids = new ArrayList<>();
            List<String[]> rows = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getInt("assistance_id"));
                        rows.add(new String[]{String.valueOf(rs.getInt("assistance_id")), rs.getString("requesting_truck"),
                                String.valueOf(rs.getDouble("waste_quantity")), String.valueOf(rs.getInt("requesting_point")),
                                String.valueOf(rs.getInt("route_id"))});
                    }
                }
            }
            ConsoleUI.heading("ACCEPTED ASSISTANCE TASKS");
            ConsoleUI.table(rows, "Request", "From Truck", "Waste kg", "Pickup Point", "Route ID");
            if (ids.isEmpty()) return;
            int requestId = ConsoleUI.readInt("Enter Request ID completed (0 to go back)");
            if (requestId == 0) return;
            if (!ids.contains(requestId)) {
                ConsoleUI.warn("Select a request ID from the displayed list.");
                return;
            }

            con.setAutoCommit(false);
            try {
                int routeId;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT route_id FROM assistance_requests WHERE assistance_id = ? AND accepted_by_driver = ? AND status = 'ACCEPTED' FOR UPDATE")) {
                    ps.setInt(1, requestId);
                    ps.setInt(2, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("This task is no longer assigned to you.");
                        routeId = rs.getInt("route_id");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE assistance_requests SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP WHERE assistance_id = ? AND status = 'ACCEPTED'")) {
                    ps.setInt(1, requestId);
                    if (ps.executeUpdate() != 1) throw new SQLException("Could not complete assistance request.");
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE truck_routes SET status = 'COMPLETED' WHERE route_id = ?")) {
                    ps.setInt(1, routeId);
                    ps.executeUpdate();
                }
                con.commit();
                ConsoleUI.ok("Assistance task marked as completed.");
                ConsoleUI.info("Collected waste remains included in your truck's current load.");
            } catch (Exception e) {
                con.rollback();
                ConsoleUI.error("Could not complete task: " + e.getMessage());
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ConsoleUI.error("Unable to retrieve accepted assistance tasks: " + e.getMessage());
        }
    }

    private int getTruckCurrentPoint(Connection con, String truckId) throws SQLException {
        String activeRoute = "SELECT destination_point FROM truck_routes WHERE truck_id = ? AND status = 'IN_PROGRESS' ORDER BY route_id DESC LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(activeRoute)) {
            ps.setString(1, truckId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String areaPoint = "SELECT MIN(p.point_id) FROM pickup_points p JOIN trucks t ON t.area_id = p.area_id "
                + "WHERE t.truck_id = ? AND p.point_id IN (SELECT source_point FROM road_edges UNION SELECT destination_point FROM road_edges)";
        try (PreparedStatement ps = con.prepareStatement(areaPoint)) {
            ps.setString(1, truckId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getObject(1) != null) return rs.getInt(1);
            }
        }
        return -1;
    }

    private double calculatePathDistance(Graph graph, List<Integer> path) throws SQLException {
        double total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            double shortestEdge = Double.MAX_VALUE;
            for (double[] road : graph.getRoads(path.get(i))) {
                if ((int) road[0] == path.get(i + 1)) shortestEdge = Math.min(shortestEdge, road[1]);
            }
            if (shortestEdge == Double.MAX_VALUE) throw new SQLException("A road segment is missing from the loaded graph.");
            total += shortestEdge;
        }
        return total;
    }

    private boolean pickupPointExists(Connection con, int pointId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM pickup_points WHERE point_id = ?")) {
            ps.setInt(1, pointId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Displays routes belonging only to the truck assigned to this driver. */
    private void viewAssignedRoute() {
        Graph graph = new Graph();
        graph.loadRoadsFromDatabase();
        String sql = "SELECT t.truck_id, tr.route_id, tr.source_point, tr.destination_point, tr.distance, tr.status "
                + "FROM trucks t INNER JOIN truck_routes tr ON tr.truck_id = t.truck_id "
                + "WHERE t.driver_id = ? ORDER BY tr.route_id DESC";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) { ConsoleUI.error("Database connection unavailable."); return; }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean found = false;
                    Map<Integer, String> pointNames = loadPointNames(con);
                    while (rs.next()) {
                        found = true;
                        int source = rs.getInt("source_point");
                        int destination = rs.getInt("destination_point");
                        List<Integer> path = graph.shortestPath(source, destination);
                        ConsoleUI.heading("ASSIGNED ROUTE");
                        System.out.println("| Driver Name      : " + fullName);
                        System.out.println("| Driver ID        : " + userId);
                        System.out.println("| Truck ID         : " + rs.getString("truck_id"));
                        System.out.println("| Starting Point   : " + pointNames.getOrDefault(source, "Point " + source));
                        System.out.println("| Destination      : " + pointNames.getOrDefault(destination, "Point " + destination));
                        System.out.println("| Route            : " + formatRoute(path, pointNames));
                        System.out.printf(Locale.US, "| Total Distance   : %.2f km%n", rs.getDouble("distance"));
                        System.out.println("| Route Status     : " + rs.getString("status"));
                        System.out.println("| Route Record ID  : " + rs.getInt("route_id"));
                        ConsoleUI.line();
                    }
                    if (!found) ConsoleUI.info("No route is currently assigned to your truck.");
                }
            }
        } catch (Exception e) {
            ConsoleUI.error("Unable to retrieve assigned route: " + e.getMessage());
        }
    }

    private Map<Integer, String> loadPointNames(Connection con) throws SQLException {
        Map<Integer, String> names = new HashMap<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT point_id, point_name FROM pickup_points")) {
            while (rs.next()) names.put(rs.getInt("point_id"), rs.getString("point_name"));
        }
        return names;
    }

    private String formatRoute(List<Integer> path, Map<Integer, String> pointNames) {
        if (path == null || path.isEmpty()) return "Route path unavailable in the current road network";
        List<String> labels = new ArrayList<>();
        for (int pointId : path) labels.add(pointNames.getOrDefault(pointId, "Point " + pointId));
        return String.join(" -> ", labels);
    }
}
