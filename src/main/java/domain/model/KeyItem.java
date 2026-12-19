package domain.model;

public class KeyItem {
    private final String name;
    private final double x;
    private final double y;
    private boolean collected;

    public KeyItem(String name, double x, double y) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.collected = false;
    }

    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isCollected() { return collected; }
    public void collect() { this.collected = true; }
}
