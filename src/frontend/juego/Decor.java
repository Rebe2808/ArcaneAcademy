package frontend.juego;

/** Decorado sin colisión: fondos de edificio, ventanas, tuberías, lámparas, chimeneas, rótulos. */
public final class Decor {
    public enum Type { ROOM, WINDOW, PIPE_H, PIPE_V, LAMP, COLUMN, TANK, CHIMNEY, SIGN, VENT, GEAR, CHAIN, LAVAFALL, CRANE, STAIRS, RAIL, PILE, HELIPAD }
    public final Type type; public final int x, y, w, h, variant; public final String text;
    public final boolean front;
    public Decor(Type t, int x, int y, int w, int h, int variant) { this(t, x, y, w, h, variant, null, false); }
    public Decor(Type t, int x, int y, int w, int h, int variant, String text, boolean front) {
        this.type = t; this.x = x; this.y = y; this.w = w; this.h = h; this.variant = variant; this.text = text; this.front = front;
    }
}
