package domain.enums;

public enum TileType {
    VOID(false),
    WALL(false),
    FLOOR(true),
    DOOR(true),
    EXIT_GATE(true);

    private final boolean walkable;

    TileType(boolean walkable) {
        this.walkable = walkable;
    }

    public boolean isWalkable() {
        return walkable;
    }
}
