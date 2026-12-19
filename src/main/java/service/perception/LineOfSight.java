package service.perception;

import domain.model.BunkerMap;

public final class LineOfSight {
    private LineOfSight() {}

    public static boolean hasLineOfSight(BunkerMap map, double x1, double y1, double x2, double y2, double maxRange) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double distance = Math.hypot(dx, dy);
        if (distance > maxRange) return false;
        if (distance < 0.01) return true;

        int steps = (int) Math.ceil(distance * 6.0);
        double stepX = dx / steps;
        double stepY = dy / steps;

        double cx = x1;
        double cy = y1;
        for (int i = 0; i < steps; i++) {
            cx += stepX;
            cy += stepY;
            if (!map.getTile((int) Math.floor(cx), (int) Math.floor(cy)).isWalkable()) {
                return false;
            }
        }
        return true;
    }
}
