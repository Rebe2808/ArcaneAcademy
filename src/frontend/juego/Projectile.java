package frontend.juego;

/** Proyectil: balas del jugador, balas enemigas, disparos de francotirador y energía del jefe. */
public class Projectile {
    public enum Kind { PLAYER, PELLET, ENEMY, SNIPER, ENERGY }
    protected double x, y, vx, vy;
    protected int life;
    protected boolean active = true;
    protected Kind kind = Kind.ENEMY;
    protected int damage = 8;
    protected boolean friendly;   // true: dañan a enemigos; false: dañan al jugador
    public boolean wave; public double groundY; public boolean big;
    /** Piso de la torre desde el que disparo un enemigo (-1 = sin limite). Una bala enemiga muere si cambia de piso. */
    public int pisoOrigen = -1;
    protected double px, py;      // posición anterior (para dibujar la estela)

    public Projectile(double x, double y, double vx, double vy, int life) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.life = life; this.px = x; this.py = y;
    }
    public Projectile(Kind kind, double x, double y, double vx, double vy, int life, int damage, boolean friendly) {
        this(x, y, vx, vy, life); this.kind = kind; this.damage = damage; this.friendly = friendly;
    }
    public void advance(double f) { px = x; py = y; x += vx * f; y += vy * f; }
    public void tick() { if (--life <= 0) active = false; }
    public void update() { if (!active) return; advance(1); tick(); }
    public double x() { return x; } public double y() { return y; }
    public double vx() { return vx; } public double vy() { return vy; }
    public Kind kind() { return kind; } public int damage() { return damage; } public boolean friendly() { return friendly; }
    public boolean active() { return active; }
    public void deactivate() { active = false; }
}
