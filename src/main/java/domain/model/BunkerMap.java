package domain.model;

import domain.enums.TileType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BunkerMap {
    private final int width;
    private final int height;
    private final TileType[][] grid;
    private final List<Room> rooms;
    private final List<HidingSpot> hidingSpots;
    private final List<KeyItem> keys;
    private final List<Trap> traps = new ArrayList<>();
    private final double spawnX;
    private final double spawnY;

    public BunkerMap(int width, int height, TileType[][] grid, List<Room> rooms,
                     List<KeyItem> keys, List<HidingSpot> hidingSpots, double spawnX, double spawnY) {
        this.width = width;
        this.height = height;
        this.grid = grid;
        this.rooms = List.copyOf(rooms);
        this.keys = List.copyOf(keys);
        this.hidingSpots = List.copyOf(hidingSpots);
        this.spawnX = spawnX;
        this.spawnY = spawnY;
    }

    public TileType getTile(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return TileType.VOID;
        }
        return grid[x][y];
    }

    /**
     * Checks if a circular entity at (cx, cy) with given radius overlaps any non-walkable tile.
     */
    public boolean isCircleWalkable(double cx, double cy, double radius) {
        int minTileX = (int) Math.floor(cx - radius);
        int maxTileX = (int) Math.floor(cx + radius);
        int minTileY = (int) Math.floor(cy - radius);
        int maxTileY = (int) Math.floor(cy + radius);

        for (int tx = minTileX; tx <= maxTileX; tx++) {
            for (int ty = minTileY; ty <= maxTileY; ty++) {
                if (!getTile(tx, ty).isWalkable()) {
                    // Closest point on the tile AABB to the circle center
                    double closestX = Math.max(tx, Math.min(cx, tx + 1.0));
                    double closestY = Math.max(ty, Math.min(cy, ty + 1.0));
                    double dx = cx - closestX;
                    double dy = cy - closestY;
                    if ((dx * dx + dy * dy) < (radius * radius)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
    public boolean canPlaceTrapAt(double tx, double ty) {
        if (traps.size() >= config.GameConstants.MAX_ACTIVE_TRAPS) {
            return false;
        }
        // Prevent placing directly on exit gate or overlapping another trap
        if (getTile((int) Math.floor(tx), (int) Math.floor(ty)) == domain.enums.TileType.EXIT_GATE) {
            return false;
        }
        for (Trap existing : traps) {
            if (Math.hypot(existing.getX() - tx, existing.getY() - ty) < 1.5) {
                return false;
            }
        }
        return true;
    }

    public List<HidingSpot> getHidingSpots() {
        return Collections.unmodifiableList(hidingSpots);
    }
    public List<Trap> getTraps() { return Collections.unmodifiableList(traps); }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public List<Room> getRooms() { return rooms; }
    public List<KeyItem> getKeys() { return Collections.unmodifiableList(keys); }
    public double getSpawnX() { return spawnX; }
    public double getSpawnY() { return spawnY; }
    public void addTrap(Trap trap) {
        if (traps.size() < config.GameConstants.MAX_ACTIVE_TRAPS) {
            traps.add(trap);
        }
    }
    public void removeTrap(Trap trap) {
        traps.remove(trap);
    }
}
