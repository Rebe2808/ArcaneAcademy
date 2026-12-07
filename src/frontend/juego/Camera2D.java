package frontend.juego;

import java.util.Random;

/** Cámara lateral dinámica: seguimiento suavizado, anticipación (look-ahead), temblor, zoom y bloqueo de arena. */
public final class Camera2D {
    private double x, y;               // esquina superior izquierda (sin temblor)
    private double lookX, lookY;       // desplazamiento de anticipación (suavizado)
    private double zoom = 1, zoomTarget = 1;
    private double trauma;
    private double shakeX, shakeY;
    private boolean snapNext = true;
    private double lockX, lockY, lockW, lockH; private boolean locked;
    private final Random rnd = new Random(7);

    public void follow(double targetX, double targetY, int viewportW, int viewportH, int worldW, int worldH) {
        follow(targetX, targetY, viewportW, viewportH, worldW, worldH, 0, 0);
    }
    /** @param aheadX/aheadY empuje deseado de anticipación (la cámara mira hacia donde apunta/mueve el jugador). */
    public void follow(double targetX, double targetY, double vw, double vh, int worldW, int worldH, double aheadX, double aheadY) {
        lookX += (aheadX - lookX) * 0.05; lookY += (aheadY - lookY) * 0.06;
        double dx = targetX + lookX - vw * 0.5;
        double dy = targetY + lookY - vh * 0.56;
        double minX = 0, maxX = Math.max(0, worldW - vw), minY = 0, maxY = Math.max(0, worldH - vh);
        if (locked) {
            minX = lockX; maxX = lockX + lockW - vw; minY = lockY; maxY = lockY + lockH - vh;
            if (maxX < minX) { minX = maxX = lockX + (lockW - vw) / 2; }
            if (maxY < minY) { minY = maxY = lockY + (lockH - vh) / 2; }
        }
        dx = clamp(dx, minX, maxX); dy = clamp(dy, minY, maxY);
        if (snapNext) { x = dx; y = dy; snapNext = false; }
        else {
            x += (dx - x) * 0.11;
            // la subida/bajada vertical es algo más rápida para no perder de vista los pisos
            double ky = Math.abs(dy - y) > 140 ? 0.16 : 0.09;
            y += (dy - y) * ky;
        }
        x = clamp(x, minX, maxX); y = clamp(y, minY, maxY);
        zoom += (zoomTarget - zoom) * 0.03;
        trauma = Math.max(0, trauma - 0.018);
        double s = trauma * trauma * 22;
        shakeX = (rnd.nextDouble() - 0.5) * 2 * s; shakeY = (rnd.nextDouble() - 0.5) * 2 * s;
    }
    public void shake(double amount) { trauma = Math.min(1, trauma + amount); }
    public void zoomTo(double z) { zoomTarget = z; }
    public void snap() { snapNext = true; }
    public void lock(double lx, double ly, double lw, double lh) { locked = true; lockX = lx; lockY = ly; lockW = lw; lockH = lh; }
    public void unlock() { locked = false; }
    public boolean isLocked() { return locked; }
    private double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
    public double x() { return x + shakeX; }
    public double y() { return y + shakeY; }
    public double baseX() { return x; } public double baseY() { return y; }
    public double zoom() { return zoom; }
    public double trauma() { return trauma; }
}
