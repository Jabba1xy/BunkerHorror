package domain.model;

public class Trap {
    private final double x;
    private final double y;
    private boolean triggered;

    public Trap(double x, double y) {
        this.x = x;
        this.y = y;
        this.triggered = false;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isTriggered() { return triggered; }
    public void trigger() { this.triggered = true; }
}
