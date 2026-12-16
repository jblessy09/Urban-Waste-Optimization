
import java.sql.*;
import java.util.*;

public class Dispatcher {

    private Allocation allocation = new Allocation();
    private FuelChecker fuelChecker = new FuelChecker();

    // SINGLE TRUCK ALLOCATION
    public Truck assignTruck(List<Truck> trucks,
                             WasteRequest request,
                             double distance) {

        Truck selectedTruck = null;
        double minimumRemainingCapacity = Double.MAX_VALUE;

        for (Truck truck : trucks) {

            if (truck.canCollect(request.wasteQuantity)) {

                FuelResult result =
                    fuelChecker.checkFuel(truck, distance);

                if (result.isSufficientFuel()) {

                    double remaining =
                        truck.getRemainingCapacity()
                        - request.wasteQuantity;

                    if (remaining < minimumRemainingCapacity) {
                        minimumRemainingCapacity = remaining;
                        selectedTruck = truck;
                    }
                }
            }
        }

        if (selectedTruck == null) {
            ConsoleUI.warn("No suitable truck with sufficient fuel available.");
            return null;
        }

        System.out.println(
            "Truck Assigned: " + selectedTruck.getTruckId()
        );

        return selectedTruck;
    }

    // AUTOMATIC WASTE REQUEST ALLOCATION
    public void assignPendingRequest() {

        Graph graph = new Graph();
        graph.loadRoadsFromDatabase();

        String requestSQL =
            "SELECT * FROM waste_requests WHERE status='PENDING' " +
            "ORDER BY FIELD(urgency,'HIGH','MEDIUM','LOW'), " +
            "request_id LIMIT 1";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement requestPS =
                 con.prepareStatement(requestSQL);
             ResultSet requestRS = requestPS.executeQuery()) {

            if (!requestRS.next()) {
                ConsoleUI.warn("No pending waste requests.");
                return;
            }

            int requestId = requestRS.getInt("request_id");
            int destination = requestRS.getInt("point_id");
            double quantity = requestRS.getDouble("waste_quantity");

            ConsoleUI.heading("PENDING WASTE REQUEST");
            System.out.println("Request ID: " + requestId);
            System.out.println("Waste Quantity: " + quantity + " kg");
            System.out.println(
                "Priority: " + requestRS.getString("urgency")
            );

            String truckSQL =
                "SELECT * FROM trucks WHERE status='AVAILABLE'";

            Truck selectedTruck = null;
            int selectedSource = -1;
            double selectedDistance = 0;
            double minimumRemaining = Double.MAX_VALUE;

            try (PreparedStatement truckPS =
                     con.prepareStatement(truckSQL);
                 ResultSet truckRS = truckPS.executeQuery()) {

                while (truckRS.next()) {

                    Truck truck = new Truck(
                        truckRS.getString("truck_id"),
                        truckRS.getInt("driver_id"),
                        truckRS.getDouble("capacity"),
                        truckRS.getDouble("current_load"),
                        truckRS.getDouble("fuel_available"),
                        truckRS.getString("status")
                    );

                    if (!truck.canCollect(quantity)) {
                        continue;
                    }

                    int source = getStartingPoint(
                        con, truck.getTruckId()
                    );

                    if (source == -1) {
                        continue;
                    }

                    List<Integer> path =
                        graph.shortestPath(source, destination);

                    if (path.isEmpty()) {
                        continue;
                    }

                    double distance =
                        calculateDistance(graph, path);

                    FuelResult fuel =
                        fuelChecker.checkFuel(truck, distance);

                    if (fuel.isSufficientFuel()) {

                        double remaining =
                            truck.getRemainingCapacity() - quantity;

                        if (remaining < minimumRemaining) {
                            minimumRemaining = remaining;
                            selectedTruck = truck;
                            selectedSource = source;
                            selectedDistance = distance;
                        }
                    }
                }
            }

            // MULTI-TRUCK REDISTRIBUTION
            if (selectedTruck == null) {

                System.out.println(
                    "\nTrying multi-truck redistribution..."
                );

                List<Truck> suitableTrucks = new ArrayList<>();

                String availableSQL =
                    "SELECT * FROM trucks WHERE status='AVAILABLE'";

                try (PreparedStatement ps =
                         con.prepareStatement(availableSQL);
                     ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        Truck truck = new Truck(
                            rs.getString("truck_id"),
                            rs.getInt("driver_id"),
                            rs.getDouble("capacity"),
                            rs.getDouble("current_load"),
                            rs.getDouble("fuel_available"),
                            rs.getString("status")
                        );

                        double distance = getFeasibleDistance(
                            con, graph, truck, destination
                        );

                        if (distance >= 0) {
                            suitableTrucks.add(truck);
                        }
                    }
                }

                Map<Truck, Double> distribution =
                    allocation.redistributeWaste(
                        suitableTrucks, quantity
                    );

                if (distribution.isEmpty()) {
                    ConsoleUI.warn("No suitable combination of trucks available.");
                    return;
                }

                saveRedistribution(
                    con, requestId, destination, distribution, graph
                );

                return;
            }

            // SAVE SINGLE TRUCK ALLOCATION
            con.setAutoCommit(false);

            try {

                String routeSQL =
                    "INSERT INTO truck_routes " +
                    "(truck_id, source_point, destination_point, distance) " +
                    "VALUES (?, ?, ?, ?)";

                try (PreparedStatement routePS =
                         con.prepareStatement(routeSQL)) {

                    routePS.setString(
                        1, selectedTruck.getTruckId()
                    );
                    routePS.setInt(2, selectedSource);
                    routePS.setInt(3, destination);
                    routePS.setDouble(4, selectedDistance);

                    routePS.executeUpdate();
                }

                String updateTruckSQL =
                    "UPDATE trucks SET status='BUSY', " +
                    "current_load=current_load+? " +
                    "WHERE truck_id=? AND status='AVAILABLE' " +
                    "AND capacity-current_load>=?";

                try (PreparedStatement ps =
                         con.prepareStatement(updateTruckSQL)) {

                    ps.setDouble(1, quantity);
                    ps.setString(2, selectedTruck.getTruckId());
                    ps.setDouble(3, quantity);

                    if (ps.executeUpdate() == 0) {
                        throw new SQLException(
                            "Truck capacity or status changed."
                        );
                    }
                }

                updateRequestStatus(con, requestId);

                con.commit();

                ConsoleUI.heading("AUTOMATIC ALLOCATION SUCCESSFUL");
                System.out.println(
                    "Assigned Truck: " + selectedTruck.getTruckId()
                );
                System.out.println("Starting Point: " + selectedSource);
                System.out.println("Destination: " + destination);
                System.out.printf(
                    "Distance: %.2f km%n", selectedDistance
                );
                System.out.println(
                    "Waste Assigned: " + quantity + " kg"
                );

            } catch (Exception e) {

                con.rollback();
                ConsoleUI.error(
                    "Allocation failed: " + e.getMessage()
                );

            } finally {
                con.setAutoCommit(true);
            }

        } catch (Exception e) {
            ConsoleUI.error("Error: " + e.getMessage());
        }
    }

    // GET TRUCK STARTING POINT
    private int getStartingPoint(
            Connection con, String truckId) throws SQLException {

        String sql =
            "SELECT MIN(p.point_id) FROM pickup_points p " +
            "WHERE p.area_id=(SELECT area_id FROM trucks " +
            "WHERE truck_id=?) " +
            "AND p.point_id IN (SELECT source_point FROM road_edges " +
            "UNION SELECT destination_point FROM road_edges)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, truckId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next() && rs.getObject(1) != null) {
                    return rs.getInt(1);
                }
            }
        }

        return -1;
    }

    // CALCULATE ROUTE DISTANCE
    private double calculateDistance(
            Graph graph, List<Integer> path) {

        double distance = 0;

        for (int i = 0; i < path.size() - 1; i++) {

            int current = path.get(i);
            int next = path.get(i + 1);
            double shortestEdge = Double.MAX_VALUE;

            for (double[] road : graph.getRoads(current)) {

                if ((int) road[0] == next &&
                    road[1] < shortestEdge) {

                    shortestEdge = road[1];
                }
            }

            if (shortestEdge == Double.MAX_VALUE) {
                return -1;
            }

            distance += shortestEdge;
        }

        return distance;
    }

    // CHECK ROUTE AND FUEL
    private double getFeasibleDistance(
            Connection con,
            Graph graph,
            Truck truck,
            int destination) throws SQLException {

        int source = getStartingPoint(
            con, truck.getTruckId()
        );

        if (source == -1) {
            return -1;
        }

        List<Integer> path =
            graph.shortestPath(source, destination);

        if (path.isEmpty()) {
            return -1;
        }

        double distance = calculateDistance(graph, path);

        if (distance < 0) {
            return -1;
        }

        FuelResult fuel =
            fuelChecker.checkFuel(truck, distance);

        return fuel.isSufficientFuel() ? distance : -1;
    }

    // UPDATE REQUEST STATUS
    private void updateRequestStatus(
            Connection con, int requestId) throws SQLException {

        String sql =
            "UPDATE waste_requests SET status='ASSIGNED' " +
            "WHERE request_id=? AND status='PENDING'";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, requestId);

            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "Request was already assigned."
                );
            }
        }
    }

    // SAVE MULTI-TRUCK REDISTRIBUTION
    private void saveRedistribution(
            Connection con,
            int requestId,
            int destination,
            Map<Truck, Double> distribution,
            Graph graph) throws SQLException {

        con.setAutoCommit(false);

        try {

            for (Map.Entry<Truck, Double> entry :
                    distribution.entrySet()) {

                Truck truck = entry.getKey();
                double quantity = entry.getValue();

                double distance = getFeasibleDistance(
                    con, graph, truck, destination
                );

                if (distance < 0) {
                    throw new SQLException(
                        "Invalid route or insufficient fuel for "
                        + truck.getTruckId()
                    );
                }

                int source = getStartingPoint(
                    con, truck.getTruckId()
                );

                if (source == -1) {
                    throw new SQLException(
                        "Truck starting point not found."
                    );
                }

                String routeSQL =
                    "INSERT INTO truck_routes " +
                    "(truck_id, source_point, destination_point, distance) " +
                    "VALUES (?, ?, ?, ?)";

                try (PreparedStatement ps =
                         con.prepareStatement(routeSQL)) {

                    ps.setString(1, truck.getTruckId());
                    ps.setInt(2, source);
                    ps.setInt(3, destination);
                    ps.setDouble(4, distance);

                    ps.executeUpdate();
                }

                String truckSQL =
                    "UPDATE trucks SET current_load=current_load+?, " +
                    "status='BUSY' WHERE truck_id=? " +
                    "AND status='AVAILABLE' " +
                    "AND capacity-current_load>=?";

                try (PreparedStatement ps =
                         con.prepareStatement(truckSQL)) {

                    ps.setDouble(1, quantity);
                    ps.setString(2, truck.getTruckId());
                    ps.setDouble(3, quantity);

                    if (ps.executeUpdate() == 0) {
                        throw new SQLException(
                            "Truck capacity or status changed."
                        );
                    }
                }
            }

            updateRequestStatus(con, requestId);

            con.commit();

            ConsoleUI.heading("REDISTRIBUTION SUCCESSFUL");

            for (Map.Entry<Truck, Double> entry :
                    distribution.entrySet()) {

                System.out.println(
                    "Truck: " + entry.getKey().getTruckId()
                    + " | Waste: " + entry.getValue() + " kg"
                );
            }

        } catch (Exception e) {

            con.rollback();
            throw new SQLException(
                "Redistribution failed: " + e.getMessage(), e
            );

        } finally {
            con.setAutoCommit(true);
        }
    }
}
