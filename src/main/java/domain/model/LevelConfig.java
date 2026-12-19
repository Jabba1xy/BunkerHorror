package domain.model;

public record LevelConfig(
        int levelNumber,
        int mapWidth,
        int mapHeight,
        int targetRooms,
        int keyCount,
        int stalkerCount
) {
    public static final int MAX_LEVEL = 10;

    public static LevelConfig forLevel(int level) {
        if (level < 1 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Unsupported level: " + level);
        }

        int step = level - 1;
        int mapWidth = 60 + (step * 6);       // 60 -> 114
        int mapHeight = 45 + (step * 5);      // 45 -> 90
        int targetRooms = 14 + (step * 2);    // 14 -> 32 (always plenty of rooms for 10 keys + 4 stalkers)
        int keyCount = Math.min(10, 3 + step);// 3, 4, 5, 6, 7, 8, 9, 10, 10, 10

        int stalkerCount;
        if (level <= 3) {
            stalkerCount = 1;
        } else if (level <= 6) {
            stalkerCount = 2;
        } else if (level <= 9) {
            stalkerCount = 3;
        } else {
            stalkerCount = 4;
        }

        return new LevelConfig(level, mapWidth, mapHeight, targetRooms, keyCount, stalkerCount);
    }
}
