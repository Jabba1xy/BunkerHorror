package domain.model;

public record LevelConfig(
        int levelNumber,
        int mapWidth,
        int mapHeight,
        int targetRooms,
        int keyCount,
        int stalkerCount
) {
    public static final int MAX_LEVEL = 5;

    public static LevelConfig forLevel(int level) {
        return switch (level) {
            case 1 -> new LevelConfig(1, 60, 45, 14, 3, 1);
            case 2 -> new LevelConfig(2, 70, 52, 17, 4, 1);
            case 3 -> new LevelConfig(3, 80, 60, 20, 5, 1);
            case 4 -> new LevelConfig(4, 90, 68, 23, 6, 2);
            case 5 -> new LevelConfig(5, 100, 75, 26, 7, 3);
            default -> throw new IllegalArgumentException("Unsupported level: " + level);
        };
    }
}
