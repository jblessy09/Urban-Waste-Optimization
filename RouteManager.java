
import java.util.*;

public class RouteManager {

    private Graph graph;

    public RouteManager(Graph graph) {
        this.graph = graph;
    }

    public void loadAndGenerateRoute(int source, int destination) {
        graph.loadRoadsFromDatabase();
        generateRoute(source, destination);
    }

    public Route generateRoute(int source, int destination) {

        List<Integer> path = graph.shortestPath(source, destination);

        if (path.isEmpty()) {
            ConsoleUI.warn("No route available.");
            return null;
        }

        double totalDistance = 0;

        for (int i = 0; i < path.size() - 1; i++) {

            int current = path.get(i);
            int next = path.get(i + 1);

            double shortestEdge = Double.MAX_VALUE;

            for (double[] road : graph.getRoads(current)) {
                if ((int) road[0] == next && road[1] < shortestEdge) {
                    shortestEdge = road[1];
                }
            }

            if (shortestEdge != Double.MAX_VALUE) {
                totalDistance += shortestEdge;
            }
        }

        Route route = new Route(path, totalDistance);
        route.displayRoute();

        return route;
    }
}
