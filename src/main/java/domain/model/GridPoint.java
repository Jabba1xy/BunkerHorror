package domain.model;

public record GridPoint(int x, int y) {
    public double centerX() { return x + 0.5; }
    public double centerY() { return y + 0.5; }
}
