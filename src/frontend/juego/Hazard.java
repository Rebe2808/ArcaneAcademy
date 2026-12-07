package frontend.juego;

/** Peligros ambientales: lava, chorros de vapor y arcos eléctricos. */
public final class Hazard {
    public enum Type { LAVA, STEAM, ELECTRIC }
    public final Type type;
    public final int x, y, w, h;
    private final int period, offset;
    public Hazard(Type type, int x, int y, int w, int h, int period, int offset) {
        this.type = type; this.x = x; this.y = y; this.w = w; this.h = h; this.period = Math.max(1, period); this.offset = offset;
    }
    private int phase(int t) { return (t + offset) % period; }
    /** Fase de aviso (siseo/chispas) antes de activarse. */
    public boolean warning(int t) {
        if (type == Type.LAVA) return false;
        int p = phase(t); return p >= period - 90 && p < period - 40;
    }
    public boolean active(int t) {
        if (type == Type.LAVA) return true;
        int p = phase(t); return p >= period - 40;
    }
}
