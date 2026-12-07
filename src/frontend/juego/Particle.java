package frontend.juego;

/** Partícula visual: chispas, humo, fuego, escombros, casquillos, anillos de onda y vapor. */
public final class Particle {
    public enum Type { SPARK, SMOKE, FIRE, DEBRIS, SHELL, RING, STEAM, FLASH, EMBER }
    public double x, y, vx, vy, rot, vrot, size, grow, gravity = 0.08, drag = 1.0;
    public int life, maxLife, rgb = 0xFFC864;
    public Type type = Type.SPARK;

    public Particle(double x, double y, double vx, double vy, int life) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.life = life; this.maxLife = Math.max(1, life); this.size = 2;
    }
    public Particle(Type t, double x, double y, double vx, double vy, int life, double size, int rgb) {
        this(x, y, vx, vy, life); this.type = t; this.size = size; this.rgb = rgb;
        switch (t) {
            case SMOKE -> { gravity = -0.025; grow = 0.07; drag = 0.97; }
            case STEAM -> { gravity = -0.03; grow = 0.12; drag = 0.96; }
            case FIRE -> { gravity = -0.04; grow = -0.02; drag = 0.95; }
            case DEBRIS -> { gravity = 0.28; vrot = (Math.random() - 0.5) * 0.5; }
            case SHELL -> { gravity = 0.3; vrot = (Math.random() - 0.5) * 0.8; }
            case EMBER -> { gravity = -0.01; drag = 0.98; }
            case RING -> { gravity = 0; grow = 5.5; }
            case FLASH -> { gravity = 0; }
            default -> { }
        }
    }
    public void update() {
        x += vx; y += vy; vx *= drag; vy = vy * drag + gravity; rot += vrot; size = Math.max(0, size + grow);
        life = Math.max(0, life - 1);
    }
    public double x() { return x; } public double y() { return y; } public int life() { return life; }
    public double t() { return 1.0 - life / (double) maxLife; }
}
