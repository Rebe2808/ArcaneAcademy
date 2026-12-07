package frontend.juego;

import java.awt.Rectangle;

public final class Ladder {
    public final int x, top, w, h; public boolean sealed;
    public Ladder(int x, int top, int width, int height) { this.x = x; this.top = top; this.w = width; this.h = height; }
    public Rectangle bounds() { return new Rectangle(x, top, w, h); }
    public boolean overlaps(Rectangle actor) { return bounds().intersects(actor); }
    public int bottom() { return top + h; }
    public double centerX() { return x + w / 2.0; }
    /** ¿Puede agarrarse un actor con ese centro y pies? (admite estar justo sobre el borde superior). */
    public boolean canGrab(double cx, double feetY) {
        return cx >= x - 4 && cx <= x + w + 4 && feetY >= top - 6 && feetY <= top + h + 30;
    }
}
