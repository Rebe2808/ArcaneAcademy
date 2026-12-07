package frontend.juego;

public final class Checkpoint {
    private final double x, y; private boolean activated;
    public final int index; public int pulse;
    public Checkpoint(double x, double y) { this(x, y, 0); }
    public Checkpoint(double x, double y, int index) { this.x = x; this.y = y; this.index = index; }
    public void activate() { activated = true; pulse = 60; }
    public boolean activated() { return activated; }
    public double x() { return x; } public double y() { return y; }
}
