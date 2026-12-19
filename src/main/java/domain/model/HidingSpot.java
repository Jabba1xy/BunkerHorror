package domain.model;

public class HidingSpot {
    private final double x;
    private final double y;
    private boolean occupied;

    public HidingSpot(double x, double y) {
        this.x = x;
        this.y = y;
        this.occupied = false;
    }

    public double getX() { return x; }
    public double getY() { return y; }

    public void setOccupied(boolean occupied) { this.occupied = occupied; }
}
