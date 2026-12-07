package frontend.juego;

import java.awt.Rectangle;

// ABSTRACCIÓN: clase abstracta, no se puede hacer "new Actor(...)".
// Es la plantilla base de todo lo que tiene cuerpo físico en el juego
// (jugador gráfico, enemigos, etc.). Define posición, velocidad, tamaño y vida.
// Pertenece al frontend (motor gráfico): solo se ocupa de la física y el dibujo,
// mientras que backend guarda las reglas del juego.
public abstract class Actor {

    // ATRIBUTOS PÚBLICOS: aquí NO hay encapsulamiento, se accede directo (actor.x, actor.vx).
    // Es una decisión de rendimiento y simplicidad en el motor del juego,
    // a diferencia de EntidadJuego, que sí usa private + getters/setters.
    // x, y = esquina superior izquierda; vx, vy = velocidad; prevY = posición Y anterior.
    public double x, y, vx, vy, prevY;

    // "final": el tamaño (ancho y alto) se asigna una sola vez y no cambia.
    public final int w, h;
    public int hp, maxHp;

    // Dirección a la que mira: 1 = derecha, -1 = izquierda.
    public int facing = 1;

    // Banderas de colisión: se activan cuando el actor toca suelo, pared o techo.
    public boolean grounded, hitWall, hitCeiling;

    // ASOCIACIÓN: el actor guarda una referencia a la Platform sobre la que está
    // parado (para que se mueva junto con ascensores y cintas).
    /** Plataforma sobre la que está apoyado (para ascensores y cintas). */
    public Platform standingOn;

    /** Empuje horizontal heredado de una cinta transportadora. */
    public double conveyor;

    // CONSTRUCTOR PROTECTED: solo lo pueden llamar las subclases con super(...)
    // (o clases del mismo paquete). Como la clase es abstracta, no tiene sentido
    // que sea público.
    protected Actor(double x, double y, int w, int h, int hp) {
        this.x = x; this.y = y; this.w = w; this.h = h; this.hp = hp; this.maxHp = hp; this.prevY = y;
    }

    // Devuelve un Rectangle (clase de java.awt) con la posición y tamaño del actor.
    // Math.round redondea los double a int. Sirve para detectar colisiones.
    public Rectangle rect() { return new Rectangle((int) Math.round(x), (int) Math.round(y), w, h); }

    // Métodos de consulta: centro en X, centro en Y y posición de los pies.
    // Se divide entre 2.0 (double) para no perder decimales.
    public double cx() { return x + w / 2.0; }
    public double cy() { return y + h / 2.0; }
    public double feet() { return y + h; }

    // Colisión AABB (cajas alineadas a los ejes): devuelve true si este actor
    // se superpone con un rectángulo dado por (ox, oy, ow, oh).
    public boolean overlaps(double ox, double oy, double ow, double oh) {
        return x < ox + ow && x + w > ox && y < oy + oh && y + h > oy;
    }
}
