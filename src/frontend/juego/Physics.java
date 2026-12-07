package frontend.juego;

import java.util.List;

/** Colisiones AABB contra plataformas, estructuras destructibles y suelos de paso (one-way). */
public final class Physics {
    public static final double GRAVITY = 0.55, MAX_FALL = 13.5;
    private static final double STEP = 9;
    private final MundoJuego w;
    private double[] sx = new double[0], sy, sw, sh, ox, oy, ow;
    private Platform[] sref = new Platform[0], oref = new Platform[0];
    private Destructible[] dref = new Destructible[0];
    private int ns, no;

    Physics(MundoJuego w) { this.w = w; }

    /** Reconstruye las listas de sólidos (llamar cada frame y tras destruir estructuras). */
    public void rebuild() {
        List<Platform> ps = w.platforms(); List<Destructible> ds = w.destructibles();
        int cap = ps.size() + ds.size() + 4;
        if (sx.length < cap) {
            sx = new double[cap]; sy = new double[cap]; sw = new double[cap]; sh = new double[cap];
            ox = new double[cap]; oy = new double[cap]; ow = new double[cap];
            sref = new Platform[cap]; oref = new Platform[cap]; dref = new Destructible[cap];
        }
        ns = 0; no = 0;
        for (Platform p : ps) {
            if (!p.enabled) continue;
            if (p.oneWay()) { ox[no] = p.x; oy[no] = p.y; ow[no] = p.w; oref[no++] = p; }
            else { sx[ns] = p.x; sy[ns] = p.y; sw[ns] = p.w; sh[ns] = p.h; sref[ns] = p; dref[ns++] = null; }
        }
        for (Destructible d : ds) {
            if (!d.solid()) continue;
            sx[ns] = d.x; sy[ns] = d.y; sw[ns] = d.w; sh[ns] = d.h; sref[ns] = null; dref[ns++] = d;
        }
    }

    private static boolean ov(double ax, double ay, double aw, double ah, double bx, double by, double bw, double bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }
    public boolean overlapSolid(double x, double y, double wd, double ht) {
        for (int i = 0; i < ns; i++) if (ov(x, y, wd, ht, sx[i], sy[i], sw[i], sh[i])) return true;
        return false;
    }
    /** Índice del sólido que contiene el punto, o -1. */
    public int solidIndexAt(double px, double py) {
        for (int i = 0; i < ns; i++) if (px >= sx[i] && px < sx[i] + sw[i] && py >= sy[i] && py < sy[i] + sh[i]) return i;
        return -1;
    }
    public Destructible destructibleAt(int idx) { return idx >= 0 ? dref[idx] : null; }
    public Platform platformAt(int idx) { return idx >= 0 ? sref[idx] : null; }
    public boolean solidAt(double px, double py) { return solidIndexAt(px, py) >= 0; }
    /** Suelo (sólido o de paso) que contiene el punto: lo usa la IA para detectar bordes. */
    public boolean groundAt(double px, double py) {
        if (solidAt(px, py)) return true;
        for (int i = 0; i < no; i++) if (px >= ox[i] && px < ox[i] + ow[i] && py >= oy[i] && py < oy[i] + 10) return true;
        return false;
    }
    /** Altura de la superficie de paso cruzada por un objeto que cae desde y0 hasta y1 en x. NaN si no hay. */
    public double oneWayCross(double px, double y0, double y1) {
        double best = Double.NaN;
        for (int i = 0; i < no; i++)
            if (px >= ox[i] && px <= ox[i] + ow[i] && oy[i] >= y0 - 0.01 && oy[i] <= y1 && (Double.isNaN(best) || oy[i] < best)) best = oy[i];
        return best;
    }
    /** Línea de visión: libre si ningún sólido (no rejilla) cruza el segmento. */
    public boolean los(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1, dy = y2 - y1; int n = (int) Math.ceil(Math.hypot(dx, dy) / 8);
        for (int i = 1; i < n; i++) { double t = i / (double) n; if (solidAt(x1 + dx * t, y1 + dy * t)) return false; }
        return true;
    }

    public void move(Actor a, boolean drop, boolean stepUp) {
        a.hitWall = false; a.hitCeiling = false;
        double dx = a.vx + a.conveyor; a.conveyor = 0;
        if (dx != 0) {
            a.x += dx;
            if (a.x < 0) { a.x = 0; a.hitWall = true; a.vx = 0; }
            if (a.x > MundoJuego.WORLD_WIDTH - a.w) { a.x = MundoJuego.WORLD_WIDTH - a.w; a.hitWall = true; a.vx = 0; }
            for (int i = 0; i < ns; i++) {
                if (!ov(a.x, a.y, a.w, a.h, sx[i], sy[i], sw[i], sh[i])) continue;
                double rise = (a.y + a.h) - sy[i];
                if (stepUp && a.grounded && rise > 0 && rise <= STEP && !overlapSolid(a.x, a.y - rise - 0.5, a.w, a.h)) { a.y -= rise; continue; }
                if (dx > 0) a.x = sx[i] - a.w; else a.x = sx[i] + sw[i];
                a.vx = 0; a.hitWall = true;
            }
        }
        double prevFeet = a.y + a.h; a.prevY = a.y;
        a.y += a.vy; boolean wasGrounded = a.grounded; a.grounded = false; a.standingOn = null;
        for (int i = 0; i < ns; i++) {
            if (!ov(a.x, a.y, a.w, a.h, sx[i], sy[i], sw[i], sh[i])) continue;
            if (a.vy >= 0) { a.y = sy[i] - a.h; a.vy = 0; a.grounded = true; a.standingOn = sref[i]; }
            else { a.y = sy[i] + sh[i]; a.vy = 0; a.hitCeiling = true; }
        }
        if (!drop && a.vy >= 0) {
            for (int i = 0; i < no; i++) {
                double tol = oref[i].lift ? Math.abs(oref[i].dy) + 2 : 0.6;
                if (a.x + a.w > ox[i] + 1 && a.x < ox[i] + ow[i] - 1 && a.y + a.h >= oy[i] && prevFeet <= oy[i] + tol) {
                    a.y = oy[i] - a.h; a.vy = 0; a.grounded = true; a.standingOn = oref[i];
                }
            }
        }
        if (a.grounded && a.standingOn != null && a.standingOn.conveyor != 0) a.conveyor = a.standingOn.conveyor;
        if (a.y < 0) { a.y = 0; if (a.vy < 0) a.vy = 0; }
    }
}
