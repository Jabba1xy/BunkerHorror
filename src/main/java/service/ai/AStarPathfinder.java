package service.ai;

import domain.model.BunkerMap;
import domain.model.GridPoint;

import java.util.*;

public class AStarPathfinder {

    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    private static class Node {
        final GridPoint point;
        final Node parent;
        final double g;
        final double f;

        Node(GridPoint point, Node parent, double g, double f) {
            this.point = point;
            this.parent = parent;
            this.g = g;
            this.f = f;
        }
    }

    public List<GridPoint> findPath(BunkerMap map, GridPoint start, GridPoint goal) {
        if (start.equals(goal) || !map.getTile(goal.x(), goal.y()).isWalkable()) {
            return List.of();
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        Map<GridPoint, Double> bestG = new HashMap<>();

        openSet.add(new Node(start, null, 0.0, heuristic(start, goal)));
        bestG.put(start, 0.0);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();

            if (current.point.equals(goal)) {
                return reconstructPath(current);
            }

            if (current.g > bestG.getOrDefault(current.point, Double.POSITIVE_INFINITY)) {
                continue;
            }

            for (int[] dir : DIRS) {
                int nx = current.point.x() + dir[0];
                int ny = current.point.y() + dir[1];
                if (!map.getTile(nx, ny).isWalkable()) continue;

                GridPoint neighbor = new GridPoint(nx, ny);
                double tentativeG = current.g + 1.0;

                if (tentativeG < bestG.getOrDefault(neighbor, Double.POSITIVE_INFINITY)) {
                    bestG.put(neighbor, tentativeG);
                    double f = tentativeG + heuristic(neighbor, goal);
                    openSet.add(new Node(neighbor, current, tentativeG, f));
                }
            }
        }
        return List.of();
    }

    private double heuristic(GridPoint a, GridPoint b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private List<GridPoint> reconstructPath(Node goalNode) {
        LinkedList<GridPoint> path = new LinkedList<>();
        Node curr = goalNode;
        while (curr.parent != null) { // Exclude starting tile
            path.addFirst(curr.point);
            curr = curr.parent;
        }
        return path;
    }
}
