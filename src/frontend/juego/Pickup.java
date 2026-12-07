package frontend.juego;

/** Objeto recogible: salud, munición, granadas, armas y vidas. */
public final class Pickup extends Actor {
    public enum Type { HEALTH, AMMO, GRENADES, SMG, SHOTGUN, LIFE }
    public final Type type;
    public int age;
    public Pickup(Type type, double cx, double y) {
        super(cx - 11, y - 22, 22, 22, 1);
        this.type = type;
        this.vy = -4; this.vx = 0;
    }
}
