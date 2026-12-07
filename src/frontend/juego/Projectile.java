package frontend.juego;

// CLASE CONCRETA (no abstracta): se puede hacer "new Projectile(...)".
// Representa cualquier proyectil del juego: balas del jugador, balas enemigas,
// disparos de francotirador y energía del jefe. En vez de crear una subclase por
// cada tipo, usa el enum Kind para distinguirlos.
public class Projectile {

    // ENUM ANIDADO (clase interna estática): Kind solo existe dentro de Projectile.
    // Se usa desde afuera así: Projectile.Kind.PLAYER.
    public enum Kind { PLAYER, PELLET, ENEMY, SNIPER, ENERGY }

    // ENCAPSULAMIENTO CON "protected": solo son visibles para esta clase, las
    // subclases y las clases del mismo paquete (frontend.juego).
    // Se leen desde afuera con los métodos x(), y(), vx()... de más abajo.
    protected double x, y, vx, vy;      // posición y velocidad
    protected int life;                 // frames de vida restantes
    protected boolean active = true;    // false = el proyectil debe eliminarse
    protected Kind kind = Kind.ENEMY;   // valores por defecto, se pisan en el 2.º constructor
    protected int damage = 8;
    protected boolean friendly;   // true: dañan a enemigos; false: dañan al jugador

    // ATRIBUTOS PÚBLICOS: acceso directo (sin getters), igual que en Actor.
    public boolean wave; public double groundY; public boolean big;
    /** Piso de la torre desde el que disparo un enemigo (-1 = sin limite). Una bala enemiga muere si cambia de piso. */
    public int pisoOrigen = -1;
    protected double px, py;      // posición anterior (para dibujar la estela)

    // SOBRECARGA DE CONSTRUCTORES (1/2): constructor básico con posición,
    // velocidad y tiempo de vida. Guarda la posición anterior igual a la actual.
    public Projectile(double x, double y, double vx, double vy, int life) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.life = life; this.px = x; this.py = y;
    }

    // SOBRECARGA DE CONSTRUCTORES (2/2) + ENCADENAMIENTO: este constructor completo
    // llama con this(...) al básico y luego completa tipo, daño y bando.
    public Projectile(Kind kind, double x, double y, double vx, double vy, int life, int damage, boolean friendly) {
        this(x, y, vx, vy, life); this.kind = kind; this.damage = damage; this.friendly = friendly;
    }

    // Mueve el proyectil. "f" es un factor de tiempo (1 = un frame normal).
    // Primero guarda la posición anterior para poder dibujar la estela.
    public void advance(double f) { px = x; py = y; x += vx * f; y += vy * f; }

    // Resta 1 a la vida (--life antes de comparar); si llega a 0 se desactiva.
    public void tick() { if (--life <= 0) active = false; }

    // Se ejecuta cada frame: si está activo, avanza y descuenta vida.
    // POLIMORFISMO: una subclase podría sobrescribir update() para otro comportamiento.
    // Se separó en advance() y tick() para poder reutilizarlos por separado (REUTILIZACIÓN).
    public void update() { if (!active) return; advance(1); tick(); }

    // GETTERS (ENCAPSULAMIENTO): solo lectura. Se llaman igual que el atributo
    // (x() en vez de getX()), un estilo válido que usa este proyecto.
    public double x() { return x; } public double y() { return y; }
    public double vx() { return vx; } public double vy() { return vy; }
    public Kind kind() { return kind; } public int damage() { return damage; } public boolean friendly() { return friendly; }
    public boolean active() { return active; }

    // Desactiva el proyectil desde afuera (por ejemplo, al chocar con algo).
    public void deactivate() { active = false; }
}
