package domain.model;

import domain.enums.TileType;

import java.util.Collections;
import java.util.List;

public class BunkerMap {
    private final int width;
    private final int height;
    private final TileType[][] grid;
    private final List<Room> rooms;
    private final List<KeyItem> keys;
    private final double spawnX;
    private final double spawnY;

    public BunkerMap(int width, int height, TileType[][] grid, List<Room> rooms,
                     List<KeyItem> keys, double spawnX, double spawnY) {
        this.width = width;
        this.height = height;
        this.grid = grid;
        this.rooms = List.copyOf(rooms);
        this.keys = List.copyOf(keys);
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

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public List<Room> getRooms() { return rooms; }
    public List<KeyItem> getKeys() { return Collections.unmodifiableList(keys); }
    public double getSpawnX() { return spawnX; }
    public double getSpawnY() { return spawnY; }
}
