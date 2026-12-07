package frontend.juego;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Sala de combate: al entrar se cierran las compuertas y llegan oleadas; al vencerlas se abren. */
public final class Encounter {
    public static final class Spawn {
        public final Enemy.Type type; public final double x, feetY; public final int delay; public boolean done;
        public Spawn(Enemy.Type t, double x, double feetY, int delay) { type = t; this.x = x; this.feetY = feetY; this.delay = delay; }
    }
    public final Rectangle trigger; public final String name;
    public final List<Spawn> spawns = new ArrayList<>(); public final List<Platform> gates = new ArrayList<>();
    public final List<Enemy> alive = new ArrayList<>();
    public int state, timer; // 0 inactivo, 1 activo, 2 completado
    public Encounter(int x, int y, int w, int h, String name) { trigger = new Rectangle(x, y, w, h); this.name = name; }
    public Encounter spawn(Enemy.Type t, double x, double feetY, int delay) { spawns.add(new Spawn(t, x, feetY, delay)); return this; }
    public Encounter gate(Platform p) { gates.add(p); return this; }
}
