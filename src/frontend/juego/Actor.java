package frontend.juego;

import java.awt.Rectangle;

/** Cuerpo físico básico del juego: posición (esquina superior izquierda), velocidad y vida. */
public abstract class Actor {
    public double x, y, vx, vy, prevY;
    public final int w, h;
    public int hp, maxHp;
    public int facing = 1;
    public boolean grounded, hitWall, hitCeiling;
    /** Plataforma sobre la que está apoyado (para ascensores y cintas). */
    public Platform standingOn;
    /** Empuje horizontal heredado de una cinta transportadora. */
    public double conveyor;

    protected Actor(double x, double y, int w, int h, int hp) {
        this.x = x; this.y = y; this.w = w; this.h = h; this.hp = hp; this.maxHp = hp; this.prevY = y;
    }
    public Rectangle rect() { return new Rectangle((int) Math.round(x), (int) Math.round(y), w, h); }
    public double cx() { return x + w / 2.0; }
    public double cy() { return y + h / 2.0; }
    public double feet() { return y + h; }
    public boolean overlaps(double ox, double oy, double ow, double oh) {
        return x < ox + ow && x + w > ox && y < oy + oh && y + h > oy;
    }
}
