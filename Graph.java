
import java.util.*;

public class Graph {

    private Map<Integer, List<double[]>> roads = new HashMap<>();

    public void addRoad(int source, int destination, double distance) {

        roads.putIfAbsent(source, new ArrayList<>());
        roads.putIfAbsent(destination, new ArrayList<>());

        roads.get(source).add(new double[]{destination, distance});
        roads.get(destination).add(new double[]{source, distance});
    }

    public List<Integer> shortestPath(int start, int end) {

        Map<Integer, Double> distance = new HashMap<>();
        Map<Integer, Integer> previous = new HashMap<>();

        PriorityQueue<double[]> queue =
            new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));

        for (int point : roads.keySet()) {
            distance.put(point, Double.MAX_VALUE);
        }

        distance.put(start, 0.0);
        queue.add(new double[]{start, 0.0});

        while (!queue.isEmpty()) {

            double[] current = queue.poll();

            int point = (int) current[0];
            double currentDistance = current[1];

            if (currentDistance > distance.get(point)) continue;

            if (point == end) break;

            for (double[] road : roads.get(point)) {

                int nextPoint = (int) road[0];
                double newDistance = currentDistance + road[1];

                if (newDistance < distance.get(nextPoint)) {

                    distance.put(nextPoint, newDistance);
                    previous.put(nextPoint, point);

                    queue.add(new double[]{nextPoint, newDistance});
                }
            }
        }

        List<Integer> path = new ArrayList<>();

        if (!distance.containsKey(end) ||
            distance.get(end) == Double.MAX_VALUE) {
            return path;
        }

        for (int point = end; point != start; point = previous.get(point)) {
            path.add(point);
        }

        path.add(start);
        Collections.reverse(path);

        return path;
    }

    public List<double[]> getRoads(int point) {
        return roads.getOrDefault(point, new ArrayList<>());
    }

public void loadRoadsFromDatabase() {

    String sql = "SELECT source_point, destination_point, distance FROM road_edges";

    try (java.sql.Connection con = DBConnection.getConnection();
         java.sql.Statement st = con.createStatement();
         java.sql.ResultSet rs = st.executeQuery(sql)) {

        while (rs.next()) {
            addRoad(
                rs.getInt("source_point"),
                rs.getInt("destination_point"),
                rs.getDouble("distance")
            );
        }

        ConsoleUI.ok("Road network loaded successfully!");

    } catch (Exception e) {
        ConsoleUI.error(e.getMessage());
    }
}

}
