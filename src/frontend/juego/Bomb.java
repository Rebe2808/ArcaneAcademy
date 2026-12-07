package frontend.juego;

/** Bomba/granada: trayectoria balística, rebotes y cuenta atrás. La lanzan enemigos, el jefe y el jugador. */
public final class Bomb extends Projectile {
    public static final double GRAVITY = 0.22;
    private int fuse;
    private boolean exploded;
    public boolean byPlayer;
    public double radius = 105; public int blast = 45;
    public double spin, vspin;
    public int age;

    public Bomb(double x, double y, double vx, double vy, int fuse) {
        super(x, y, vx, vy, fuse + 180); this.fuse = fuse; this.kind = Kind.ENEMY;
        this.vspin = vx * 0.06;
    }
    @Override public void update() {
        if (!active) return;
        x += vx; y += vy; vy += GRAVITY; spin += vspin; age++;
        if (--fuse <= 0) { exploded = true; active = false; }
    }
    /** Consume un frame de mecha; devuelve true si explota. */
    boolean burn() { if (--fuse <= 0) { exploded = true; active = false; } return exploded; }
    public void detonate() { if (active) { exploded = true; active = false; } }
    public boolean exploded() { return exploded; }
    public int fuse() { return fuse; }
    public static double[] solve(double sx, double sy, double tx, double ty, double frames) {
        double vx = (tx - sx) / frames;
        double vy = (ty - sy - GRAVITY * frames * (frames - 1) / 2.0) / frames;
        return new double[]{vx, vy};
    }
}
