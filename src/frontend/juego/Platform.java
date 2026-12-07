package frontend.juego;

import java.awt.Rectangle;

/** Geometría sólida o de paso (one-way). Puede ser una cinta transportadora, una compuerta o un ascensor. */
public final class Platform {
    public enum Style { CONCRETE, GRATING, CONTAINER_RED, CONTAINER_BLUE, CONTAINER_GREEN, BEAM, ROOF, CONVEYOR, LIFT, GATE, STEEL, BASIN, WALL }

    public double x, y;
    public final int w, h;
    private final boolean oneWay;
    public Style style = Style.GRATING;
    public double conveyor;       // velocidad de la cinta (px/frame)
    public boolean enabled = true; // las compuertas se activan/desactivan
    // Ascensor
    public boolean lift; public double minY, maxY, liftSpeed = 1.4, dy; public int pause;
    public int variant;

    public Platform(int x, int y, int width, int height, boolean oneWay) {
        this.x = x; this.y = y; this.w = width; this.h = height; this.oneWay = oneWay;
    }
    public Platform style(Style s) { this.style = s; return this; }
    public Platform conveyor(double speed) { this.conveyor = speed; this.style = Style.CONVEYOR; return this; }
    public Platform lift(double minY, double maxY) { this.lift = true; this.minY = minY; this.maxY = maxY; this.style = Style.LIFT; return this; }
    public Platform disabled() { this.enabled = false; return this; }

    public Rectangle bounds() { return new Rectangle((int) x, (int) y, w, h); }
    public boolean oneWay() { return oneWay; }
    public int top() { return (int) Math.round(y); }

    /** Mueve el ascensor: sube y baja entre minY y maxY con una pausa en cada extremo. */
    public void updateLift() {
        dy = 0;
        if (!lift) return;
        if (pause > 0) { pause--; return; }
        double target = liftSpeed;
        double ny = y + (variant == 0 ? -target : target);
        if (ny <= minY) { ny = minY; variant = 1; pause = 70; }
        else if (ny >= maxY) { ny = maxY; variant = 0; pause = 70; }
        dy = ny - y; y = ny;
    }
}
