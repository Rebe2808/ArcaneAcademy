package frontend.juego;

import java.awt.Rectangle;

/** Estructura u objeto destructible: cajas, barriles explosivos, muros de ladrillo, planchas de acero y escotillas. */
public final class Destructible {
    public enum Kind { CRATE, METAL_CRATE, BARREL, BRICK, STEEL, HATCH }

    public final Kind kind;
    public final int x, y, w, h;
    private int durability;
    public final int maxDurability;
    private boolean destroyed;
    public int flash;       // destello al recibir daño
    public int loot;        // 0 nada, 1 al azar, 2 salud, 3 munición, 4 granadas, 5 subfusil, 6 escopeta
    public int variant;

    public Destructible(int x, int y, int w, int h, int durability) { this(Kind.CRATE, x, y, w, h, durability); }
    public Destructible(Kind kind, int x, int y, int w, int h, int durability) {
        this.kind = kind; this.x = x; this.y = y; this.w = w; this.h = h;
        this.durability = Math.max(1, durability); this.maxDurability = this.durability;
        this.variant = (x * 31 + y * 17) & 7;
    }
    /** Las planchas de acero ignoran las balas normales: solo las explosiones las rompen. */
    public void hit(int damage) { hit(damage, false); }
    public void hit(int damage, boolean explosive) {
        if (destroyed) return;
        int d = Math.max(0, damage);
        if (kind == Kind.STEEL && !explosive) d = d / 10;
        else if (kind == Kind.METAL_CRATE && !explosive) d = d * 2 / 3;
        durability -= d; flash = 4;
        if (durability <= 0) destroyed = true;
    }
    /** ¿Bloquea el paso? Los barriles son decorado golpeable. */
    public boolean solid() { return !destroyed && kind != Kind.BARREL; }
    public Rectangle bounds() { return new Rectangle(x, y, w, h); }
    public int durability() { return durability; }
    public boolean destroyed() { return destroyed; }
    public double ratio() { return durability / (double) maxDurability; }
    public double cx() { return x + w / 2.0; }
    public double cy() { return y + h / 2.0; }
}
