package service.generation;

import domain.enums.TileType;
import domain.model.*;

import java.util.*;

public class BunkerGenerator {
    private final Random random;

    public BunkerGenerator(Random random) {
        this.random = random;
    }

    public BunkerMap generate(LevelConfig config) {
        int width = config.mapWidth();
        int height = config.mapHeight();
        int targetRooms = config.targetRooms();
        int keyCount = config.keyCount();

        TileType[][] grid = new TileType[width][height];
        for (int x = 0; x < width; x++) {
            Arrays.fill(grid[x], TileType.VOID);
        }

        List<Room> rooms = new ArrayList<>();
        int attempts = 0;

        while (rooms.size() < targetRooms && attempts < 800) { // Increased attempts for larger maps
            attempts++;
            int rw = random.nextInt(5, 10);
            int rh = random.nextInt(5, 10);
            int rx = random.nextInt(2, width - rw - 2);
            int ry = random.nextInt(2, height - rh - 2);

            Room candidate = new Room(rx, ry, rw, rh);
            boolean overlaps = rooms.stream().anyMatch(r -> r.intersects(candidate, 2));
            if (!overlaps) {
                carveRoom(grid, candidate);
                if (!rooms.isEmpty()) {
                    Room prev = rooms.get(rooms.size() - 1);
                    carveCorridor(grid, prev.centerX(), prev.centerY(), candidate.centerX(), candidate.centerY());
                }
                rooms.add(candidate);
            }
        }

        // Extra loop corridors so players can outmaneuver multiple stalkers
        for (int i = 0; i < rooms.size() / 3; i++) {
            Room a = rooms.get(random.nextInt(rooms.size()));
            Room b = rooms.get(random.nextInt(rooms.size()));
            if (a != b) {
                carveCorridor(grid, a.centerX(), a.centerY(), b.centerX(), b.centerY());
            }
        }

        buildWalls(grid, width, height);

        Room spawnRoom = rooms.get(0);
        grid[spawnRoom.x() + 1][spawnRoom.y() + 1] = TileType.EXIT_GATE;

        List<Room> candidateKeyRooms = new ArrayList<>(rooms.subList(1, rooms.size()));
        Collections.shuffle(candidateKeyRooms, random);

        List<KeyItem> keys = new ArrayList<>();
        for (int i = 0; i < Math.min(keyCount, candidateKeyRooms.size()); i++) {
            Room keyRoom = candidateKeyRooms.get(i);
            keys.add(new KeyItem("Keycard #" + (i + 1), keyRoom.centerX() + 0.5, keyRoom.centerY() + 0.5));
        }

        // Place hiding wardrobes flush against a wall in ~30% of extra rooms
        List<HidingSpot> hidingSpots = new ArrayList<>();
        for (int i = keyCount; i < candidateKeyRooms.size(); i++) {
            if (random.nextDouble() < 0.3) {
                Room room = candidateKeyRooms.get(i);
                findWallAnchoredSpot(grid, room).ifPresent(hidingSpots::add);
            }
        }
        return new BunkerMap(width, height, grid, rooms, keys, hidingSpots, spawnRoom.centerX() + 0.5, spawnRoom.centerY() + 0.5);
    }

    private void carveRoom(TileType[][] grid, Room room) {
        for (int x = room.x(); x < room.x() + room.width(); x++) {
            for (int y = room.y(); y < room.y() + room.height(); y++) {
                grid[x][y] = TileType.FLOOR;
            }
        }
    }

    private void carveCorridor(TileType[][] grid, int x1, int y1, int x2, int y2) {
        int x = x1, y = y1;
        while (x != x2) {
            grid[x][y] = TileType.FLOOR;
            x += Integer.compare(x2, x);
        }
        while (y != y2) {
            grid[x][y] = TileType.FLOOR;
            y += Integer.compare(y2, y);
        }
    }
    private void buildWalls(TileType[][] grid, int width, int height) {
        for (int x = 1; x < width - 1; x++) {
            for (int y = 1; y < height - 1; y++) {
                if (grid[x][y] == TileType.VOID && hasWalkableNeighbor(grid, x, y)) {
                    grid[x][y] = TileType.WALL;
                }
            }
        }
    }
    private boolean hasWalkableNeighbor(TileType[][] grid, int cx, int cy) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (grid[cx + dx][cy + dy].isWalkable()) return true;
            }
        }
        return false;
    }
    private Optional<HidingSpot> findWallAnchoredSpot(TileType[][] grid, Room room) {
        List<int[]> validTiles = new ArrayList<>();

        for (int tx = room.x(); tx < room.x() + room.width(); tx++) {
            for (int ty = room.y(); ty < room.y() + room.height(); ty++) {
                if (grid[tx][ty] != TileType.FLOOR) continue;

                // Must touch at least one solid WALL on N/S/E/W (so it isn't floating in the middle or in a doorway)
                boolean touchesNorthWall = grid[tx][ty - 1] == TileType.WALL;
                boolean touchesSouthWall = grid[tx][ty + 1] == TileType.WALL;
                boolean touchesWestWall  = grid[tx - 1][ty] == TileType.WALL;
                boolean touchesEastWall  = grid[tx + 1][ty] == TileType.WALL;

                if (touchesNorthWall || touchesSouthWall || touchesWestWall || touchesEastWall) {
                    validTiles.add(new int[]{tx, ty});
                }
            }
        }
        if (validTiles.isEmpty()) {
            return Optional.empty();
        }

        int[] chosen = validTiles.get(random.nextInt(validTiles.size()));
        int tx = chosen[0];
        int ty = chosen[1];

        // Nudge slightly toward the wall it touches so the sprite sits right against the wall face
        double offsetX = 0.5;
        double offsetY = 0.5;
        if (grid[tx][ty - 1] == TileType.WALL) offsetY = 0.35;      // Flush against top wall
        else if (grid[tx][ty + 1] == TileType.WALL) offsetY = 0.65; // Flush against bottom wall
        else if (grid[tx - 1][ty] == TileType.WALL) offsetX = 0.35; // Flush against left wall
        else if (grid[tx + 1][ty] == TileType.WALL) offsetX = 0.65; // Flush against right wall

        return Optional.of(new HidingSpot(tx + offsetX, ty + offsetY));
    }
}
