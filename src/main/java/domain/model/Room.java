package domain.model;

public record Room(int x, int y, int width, int height) {
    public int centerX() { return x + width / 2; }
    public int centerY() { return y + height / 2; }

    public boolean intersects(Room other, int padding) {
        return x - padding < other.x + other.width &&
               x + width + padding > other.x &&
               y - padding < other.y + other.height &&
               y + height + padding > other.y;
    }
}
