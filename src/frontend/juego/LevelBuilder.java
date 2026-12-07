package frontend.juego;

import frontend.juego.Destructible.Kind;
import frontend.juego.Enemy.Type;
import frontend.juego.Platform.Style;
import java.awt.Rectangle;

/**
 * Diseño del nivel único "Torre Industrial". Una torre de 11 niveles que se escala en zigzag:
 * <pre>
 *  T10  Azotea · TITÁN-9 (jefe)          y = 800
 *  T9-T7 Chimeneas (exterior, francotiradores y drones)
 *  T6-T4 Fundición (cintas, lava, electricidad, torretas)
 *  T3-T1 Almacenes (estantes, emboscada, vapor)
 *  T0   Patio de carga (inicio)           y = 4800
 * </pre>
 * Cada piso mide 400 px. Se sube por escaleras (extremos), ascensores de carga y atajos de andamios.
 */
final class LevelBuilder {
    private static MundoJuego W;
    static int Y(int t) { return 4800 - 400 * t; }

    static void build(MundoJuego w) {
        W = w;
        yard();
        tier1(); tier2(); tier3(); tier4(); tier5(); tier6(); tier7(); tier8(); tier9();
        arena();
        zones();
    }

    // ------------------------------------------------------------------ utilidades
    private static Platform floor(int x1, int x2, int y) { Platform p = new Platform(x1, y, x2 - x1, 14, true).style(Style.GRATING); W.platforms().add(p); return p; }
    private static Platform solid(int x, int y, int w, int h, Style s) { Platform p = new Platform(x, y, w, h, false).style(s); W.platforms().add(p); return p; }
    private static Platform beam(int x, int y, int w) { Platform p = new Platform(x, y, w, 12, true).style(Style.BEAM); W.platforms().add(p); return p; }
    private static Platform conveyor(int x1, int x2, int y, double speed) { Platform p = new Platform(x1, y, x2 - x1, 14, true).conveyor(speed); W.platforms().add(p); return p; }
    private static Ladder ladder(int x, int topY, int botY) { Ladder l = new Ladder(x, topY, 30, botY - topY); W.ladders().add(l); return l; }
    private static void bricks(int x, int floorY, int cols, int rows) {
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) W.destructibles().add(new Destructible(Kind.BRICK, x + c * 40, floorY - (r + 1) * 40, 40, 40, 34));
    }
    private static void steel(int x, int floorY, int cols, int rows) {
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) W.destructibles().add(new Destructible(Kind.STEEL, x + c * 40, floorY - (r + 1) * 40, 40, 40, 150));
    }
    private static Destructible crate(int x, int floorY, int loot) {
        Destructible d = new Destructible(Kind.CRATE, x, floorY - 40, 40, 40, 22); d.loot = loot; W.destructibles().add(d); return d;
    }
    private static void crateStack(int x, int floorY, int n, int loot) { for (int i = 0; i < n; i++) crate(x, floorY - i * 40, i == 0 ? loot : 0); }
    private static void metal(int x, int floorY, int loot) { Destructible d = new Destructible(Kind.METAL_CRATE, x, floorY - 44, 44, 44, 70); d.loot = loot; W.destructibles().add(d); }
    private static void barrel(int x, int floorY) { W.destructibles().add(new Destructible(Kind.BARREL, x, floorY - 38, 28, 38, 12)); }
    private static void en(Type t, int x, int floorY) { en(t, x, floorY, t == Type.SNIPER || t == Type.TURRET ? 0 : t == Type.DRONE ? 260 : 170); }
    private static void en(Type t, int x, int floorY, int range) { W.enemies().add(new Enemy(t, x, floorY, range)); }
    private static void pick(Pickup.Type t, int x, int floorY) { W.pickups.add(new Pickup(t, x, floorY)); }
    private static void cp(int x, int y) { W.checkpoints().add(new Checkpoint(x, y, W.checkpoints().size())); }
    private static void d(Decor.Type t, int x, int y, int w, int h, int v) { W.decor.add(new Decor(t, x, y, w, h, v)); }
    private static void dfront(Decor.Type t, int x, int y, int w, int h, int v) { W.decor.add(new Decor(t, x, y, w, h, v, null, true)); }
    private static void sign(String s, int x, int y, int w) { W.decor.add(new Decor(Decor.Type.SIGN, x, y, w, 34, 0, s, false)); }
    private static void hint(int x, int y, int w, int h, String s) { W.triggers.add(new Trigger(Trigger.Kind.HINT, x, y, w, h, s)); }
    private static void hazard(Hazard.Type t, int x, int y, int w, int h, int period, int off) { W.hazards.add(new Hazard(t, x, y, w, h, period, off)); }

    /** Escalones de andamio en zigzag para subir de yFrom (suelo bajo) a yTo (suelo alto) sin escalera. */
    private static void stairs(int xs, int dir, int yFrom, int yTo) {
        int n = (int) Math.ceil((yFrom - yTo) / 100.0) - 1;
        for (int i = 0; i < n; i++) beam(dir > 0 ? xs + (i % 2 == 0 ? 0 : 150) : xs - (i % 2 == 0 ? 0 : 150) - 110, yFrom - 100 * (i + 1), 110);
    }
    /** Pozo de lava: hueco de ancho gw con cubeta sólida y lava (el suelo se parte con floor() antes/después). */
    private static void lava(int x, int y, int gw) {
        solid(x - 8, y + 44, gw + 16, 26, Style.BASIN);
        hazard(Hazard.Type.LAVA, x, y + 10, gw, 34, 1, 0);
        d(Decor.Type.LAVAFALL, x, y + 8, gw, 40, 0);
    }
    /** Encuentro con compuertas: solo para que la sala quede entre dos muros. */
    private static Encounter encounter(int x1, int x2, int y, String name) {
        Encounter e = new Encounter(x1 + 160, y - 70, x2 - x1 - 320, 70, name);
        Platform a = solid(x1, y - 372, 24, 372, Style.GATE).disabled(), b = solid(x2 - 24, y - 372, 24, 372, Style.GATE).disabled();
        e.gate(a).gate(b); W.encounters.add(e); return e;
    }

    /** Decoración común de un piso: fondo de sala, columnas, lámparas, tuberías, ventanas. */
    private static void decorTier(int t) {
        int y = Y(t); int zone = t <= 3 ? 0 : t <= 6 ? 1 : 2;
        if (zone < 2) d(Decor.Type.ROOM, 0, y - 386, MundoJuego.WORLD_WIDTH, 386, zone * 2 + (t % 2));
        for (int x = 160; x < 3600; x += 440) d(Decor.Type.COLUMN, x, y - 386, 30, 386, zone);
        for (int x = 330; x < 3600; x += 520) d(Decor.Type.LAMP, x, y - 346, 40, 20, zone);
        d(Decor.Type.PIPE_H, 0, y - 372, 3600, 12, zone + t);
        if (zone == 0) for (int x = 560; x < 3200; x += 640) d(Decor.Type.WINDOW, x + (t % 2) * 120, y - 300, 120, 110, t);
        if (zone == 1) for (int x = 700; x < 3300; x += 780) d(Decor.Type.GEAR, x + (t % 2) * 200, y - 230, 140, 140, t);
        for (int x = 420 + t * 60; x < 3500; x += 900) d(Decor.Type.VENT, x, y - 120, 60, 50, t);
        // barandillas delanteras
        dfront(Decor.Type.RAIL, 40, y - 34, 3520, 34, zone);
    }

    // ------------------------------------------------------------------ T0 · PATIO DE CARGA (y = 4800)
    private static void yard() {
        int y = Y(0);
        solid(0, y, MundoJuego.WORLD_WIDTH, 200, Style.CONCRETE);
        W.startX = 120; W.startY = y;
        cp(120, y); cp(2250, y);
        // soportes bajo el primer piso y decoración del patio
        for (int x = 80; x < 3600; x += 420) d(Decor.Type.COLUMN, x, Y(1) + 14, 36, 386, 3);
        for (int x = 250; x < 3600; x += 600) d(Decor.Type.LAMP, x, Y(1) + 30, 44, 20, 3);
        d(Decor.Type.CRANE, 600, y - 640, 900, 260, 0); d(Decor.Type.CRANE, 2300, y - 600, 800, 240, 1);
        d(Decor.Type.TANK, 1950, y - 150, 120, 150, 0); d(Decor.Type.TANK, 3050, y - 180, 140, 180, 1);
        d(Decor.Type.PILE, 300, y - 120, 200, 120, 0); d(Decor.Type.PILE, 2750, y - 100, 220, 100, 1);
        sign("PATIO DE CARGA · UNSA-3", 180, y - 330, 300);
        dfront(Decor.Type.RAIL, 20, y - 30, 3560, 30, 3);
        // contenedores sólidos: escalones y plataformas
        solid(520, y - 64, 150, 64, Style.CONTAINER_RED);
        solid(670, y - 64, 150, 64, Style.CONTAINER_BLUE); solid(745, y - 128, 150, 64, Style.CONTAINER_GREEN);
        solid(1950, y - 64, 160, 64, Style.CONTAINER_BLUE); solid(2110, y - 64, 150, 64, Style.CONTAINER_RED); solid(2040, y - 128, 150, 64, Style.CONTAINER_GREEN);
        solid(2800, y - 64, 150, 64, Style.CONTAINER_GREEN); solid(2950, y - 64, 150, 64, Style.CONTAINER_RED);
        // torre de vigía (francotirador)
        solid(2520, y - 230, 150, 14, Style.BEAM); d(Decor.Type.COLUMN, 2540, y - 216, 14, 216, 3); d(Decor.Type.COLUMN, 2636, y - 216, 14, 216, 3);
        beam(2400, y - 110, 100); beam(2470, y - 170, 80);
        // muro de ladrillo que cierra el camino + andamios para rodearlo por arriba
        bricks(1480, y, 3, 9);
        stairs(1180, 1, y, Y(1));
        d(Decor.Type.PILE, 1130, y - 80, 100, 80, 0);
        // cobertura
        crateStack(380, y, 2, 0); crate(960, y, 3); crateStack(1060, y, 2, 0); barrel(1120, y); barrel(1380, y);
        crate(1700, y, 0); crateStack(1760, y, 3, 0); barrel(1900, y); crate(2380, y, 2); crateStack(2600, y, 2, 0); barrel(2700, y);
        metal(2000 - 330, y, 5);   // subfusil en caja metálica
        crate(3200, y, 4); barrel(3260, y); barrel(3290, y);
        // enemigos
        en(Type.GRUNT, 760, y - 128); en(Type.GRUNT, 1000, y); en(Type.BOMBER, 1250, y);
        en(Type.GRUNT, 1750, y); en(Type.KAMIKAZE, 1980, y); en(Type.GRUNT, 2200, y - 64);
        en(Type.SNIPER, 2595, y - 230); en(Type.GRUNT, 2850, y - 64); en(Type.BOMBER, 3000, y - 64);
        en(Type.KAMIKAZE, 3150, y); en(Type.GRUNT, 3250, y);
        pick(Pickup.Type.GRENADES, 1380, y); pick(Pickup.Type.HEALTH, 2300, y); pick(Pickup.Type.GRENADES, 3100, y);
        // escalera al primer piso
        ladder(3340, Y(1), y);
        hint(60, y - 80, 500, 80, "A/D mover · ESPACIO / W / ↑ saltar · J disparar · K granada · L golpe");
        hint(1040, y - 80, 300, 80, "Los muros de ladrillo se rompen a tiros o con granadas — o rodéalos por los andamios");
        hint(3180, y - 80, 140, 80, "W/S para trepar escaleras · S+ESPACIO para bajar de una plataforma");
    }

    // ------------------------------------------------------------------ T1 · ALMACÉN A (y = 4400, hacia la izquierda)
    private static void tier1() {
        int t = 1, y = Y(t);
        decorTier(t); floor(0, 3600, y);
        sign("ALMACÉN A · ZONA DE CARGA", 2500, y - 330, 380);
        crateStack(2920, y, 2, 0); crate(2600, y, 0); crate(2650, y, 2); barrel(2400, y); crateStack(2100, y, 3, 0); barrel(1850, y); crate(1300, y, 3); crateStack(1000, y, 2, 0); barrel(700, y); crate(560, y, 0);
        // pasarela superior (camino alternativo) con escaleras de estante a ambos lados
        int up = y - 215; beam(1960, up, 640); stairs(2640, -1, y, up); stairs(1900, 1, y, up);   // sube por ambos extremos
        beam(1700, y - 105, 130);
        pick(Pickup.Type.AMMO, 2280, up); metal(2330, up, 6);
        // nido de francotirador y muro de acero
        beam(1180, y - 215, 260); beam(1100, y - 105, 100); beam(1460, y - 105, 100);
        steel(840, y, 2, 4);
        beam(950, y - 100, 90); beam(850, y - 190, 110); beam(770, y - 100, 80);   // pasarela sobre el muro de acero: nunca hay bloqueo sin granadas
        en(Type.GRUNT, 3000, y); en(Type.GRUNT, 2780, y); en(Type.BOMBER, 2500, y); en(Type.KAMIKAZE, 2220, y);
        en(Type.GRUNT, 2260, up); en(Type.GRUNT, 1900, y); en(Type.SNIPER, 1300, y - 215); en(Type.GRUNT, 1200, y);
        en(Type.BOMBER, 640, y); en(Type.GRUNT, 460, y); en(Type.KAMIKAZE, 380, y);
        pick(Pickup.Type.HEALTH, 3200, y); pick(Pickup.Type.GRENADES, 1500, y);
        pick(Pickup.Type.HEALTH, 480, y);
        hint(930, y - 80, 260, 80, "El acero resiste las balas: rómpelo con granadas (K) o barriles explosivos");
        ladder(230, Y(2), y);
    }

    // ------------------------------------------------------------------ T2 · ALMACÉN B (y = 4000, hacia la derecha)
    private static void tier2() {
        int t = 2, y = Y(t);
        decorTier(t); floor(0, 3600, y);
        sign("ALMACÉN B · FRÍO", 400, y - 330, 300);
        cp(260, y);
        crateStack(560, y, 2, 0); barrel(800, y); crate(900, y, 2); crateStack(1060, y, 3, 0);
        pick(Pickup.Type.GRENADES, 1180, y);
        // sala de emboscada
        Encounter e = encounter(1320, 2080, y, "SALA DE EMBARQUE");
        e.spawn(Type.GRUNT, 1400, y, 20).spawn(Type.GRUNT, 2000, y, 60).spawn(Type.BOMBER, 1450, y, 140).spawn(Type.KAMIKAZE, 2000, y, 220).spawn(Type.GRUNT, 1700, y, 300);
        beam(1500, y - 105, 200); beam(1750, y - 210, 200); beam(1350, y - 210, 150);
        crate(1680, y, 0); barrel(1900, y); barrel(1560, y);
        // vapor y ascensor
        hazard(Hazard.Type.STEAM, 2260, y - 150, 50, 150, 220, 0); hazard(Hazard.Type.STEAM, 2480, y - 150, 50, 150, 220, 110);
        d(Decor.Type.VENT, 2260, y - 16, 50, 16, 9); d(Decor.Type.VENT, 2480, y - 16, 50, 16, 9);
        Platform lift = new Platform(2790, y, 120, 14, true).lift(Y(3), y); lift.variant = 0; W.platforms().add(lift);
        d(Decor.Type.RAIL, 2780, Y(3), 140, 400, 5);
        hint(2700, y - 80, 220, 80, "Ascensor de carga: sube a su plataforma y espera. Atajo al piso superior");
        crateStack(3050, y, 2, 0); metal(3140, y, 6); barrel(3250, y);
        en(Type.GRUNT, 700, y); en(Type.GRUNT, 1000, y); en(Type.HEAVY, 2150, y); // pesado justo tras la sala
        en(Type.BOMBER, 2600, y); en(Type.GRUNT, 2900, y); en(Type.GRUNT, 3200, y); en(Type.KAMIKAZE, 2750, y);
        pick(Pickup.Type.HEALTH, 2150, y); pick(Pickup.Type.AMMO, 3300, y);
        hint(2080, y - 80, 200, 80, "El PESADO tiene blindaje frontal: flanquéalo, golpéalo o usa granadas");
        ladder(3340, Y(3), y);
    }

    // ------------------------------------------------------------------ T3 · ALMACÉN C (y = 3600, hacia la izquierda)
    private static void tier3() {
        int t = 3, y = Y(t);
        decorTier(t); floor(0, 3600, y);
        cp(3300, y);
        sign("ALMACÉN C · ARCHIVO", 2300, y - 330, 340);
        crateStack(3000, y, 2, 0); barrel(2850, y); crate(2700, y, 0); crateStack(2250, y, 3, 0); barrel(1700, y); crate(1550, y, 3); crateStack(1000, y, 2, 0); barrel(850, y); crate(400, y, 2);
        // pasarela con enemigos arriba
        int up = y - 215; beam(2100, up, 560); stairs(2740, -1, y, up); stairs(2040, 1, y, up);
        en(Type.DRONE, 2900, y); en(Type.GRUNT, 2400, up); en(Type.GRUNT, 2200, up);
        en(Type.GRUNT, 3000, y); en(Type.BOMBER, 2650, y); en(Type.KAMIKAZE, 2050, y); en(Type.HEAVY, 1800, y);
        en(Type.GRUNT, 1400, y); en(Type.SNIPER, 1250, y - 105); beam(1180, y - 105, 160);
        en(Type.DRONE, 1000, y); en(Type.GRUNT, 780, y); en(Type.BOMBER, 600, y); en(Type.GRUNT, 420, y);
        hazard(Hazard.Type.STEAM, 1900, y - 150, 50, 150, 240, 60); d(Decor.Type.VENT, 1900, y - 16, 50, 16, 9);
        pick(Pickup.Type.HEALTH, 3150, y); pick(Pickup.Type.GRENADES, 1650, y); pick(Pickup.Type.HEALTH, 500, y);
        // puerta de seguridad destructible hacia el exterior (botín)
        bricks(640, y, 2, 4); pick(Pickup.Type.SHOTGUN, 700, y);
        ladder(230, Y(4), y);
    }

    // ------------------------------------------------------------------ T4 · FUNDICIÓN A (y = 3200, hacia la derecha)
    private static void tier4() {
        int t = 4, y = Y(t);
        decorTier(t);
        floor(0, 760, y); conveyor(760, 1160, y, -1.5); floor(1160, 1700, y); lava(1700, y, 140); floor(1840, 2500, y); conveyor(2500, 2900, y, 1.6); floor(2900, 3600, y);
        beam(1740, y - 70, 60);  // piedra de ayuda sobre la lava
        sign("FUNDICIÓN · COLADA 1", 300, y - 330, 340);
        cp(260, y);
        crateStack(480, y, 2, 0); barrel(580, y); crate(1300, y, 0); crateStack(1450, y, 2, 0); barrel(1620, y); crate(2050, y, 2); barrel(2180, y); crateStack(2300, y, 3, 0); barrel(3000, y); crate(3100, y, 3);
        int up = y - 215; beam(900, up, 560); stairs(1520, -1, y, up); stairs(840, 1, y, up);   // pasarela sobre la cinta
        en(Type.GRUNT, 500, y); en(Type.GRUNT, 700, y); en(Type.HEAVY, 1000, y); en(Type.DRONE, 1200, y); en(Type.SNIPER, 1250, up);
        en(Type.BOMBER, 1450, y); en(Type.KAMIKAZE, 1620, y); en(Type.GRUNT, 2000, y); en(Type.TURRET, 2250, y - 215); beam(2180, y - 215, 160);
        stairs(2760, -1, y, y - 215 + 0); en(Type.HEAVY, 2700, y); en(Type.KAMIKAZE, 2950, y); en(Type.GRUNT, 3100, y); en(Type.BOMBER, 3250, y);
        pick(Pickup.Type.HEALTH, 700, y); pick(Pickup.Type.GRENADES, 1560, y); pick(Pickup.Type.AMMO, 2000, up == 0 ? y : y); pick(Pickup.Type.HEALTH, 3200, y);
        hint(1560, y - 80, 140, 80, "¡Lava! Salta el foso — los barriles también explotan");
        hint(700, y - 80, 100, 80, "Las cintas transportadoras empujan: úsalas a tu favor");
        // atajo: andamios al piso superior hacia el medio
        stairs(1900, 1, y, Y(5));
        ladder(3340, Y(5), y);
    }

    // ------------------------------------------------------------------ T5 · FUNDICIÓN B (y = 2800, hacia la izquierda)
    private static void tier5() {
        int t = 5, y = Y(t);
        decorTier(t);
        floor(0, 3600, y);
        cp(3300, y);
        sign("FUNDICIÓN · COLADA 2", 2500, y - 330, 340);
        // arcos eléctricos y vapor
        hazard(Hazard.Type.ELECTRIC, 2780, y - 78, 100, 78, 260, 0); d(Decor.Type.COLUMN, 2770, y - 90, 12, 90, 4); d(Decor.Type.COLUMN, 2870, y - 90, 12, 90, 4);
        hazard(Hazard.Type.STEAM, 1100, y - 160, 50, 160, 230, 40); d(Decor.Type.VENT, 1100, y - 16, 50, 16, 9);
        crateStack(3100, y, 2, 0); barrel(3020, y); crate(2700, y, 3); crateStack(2400, y, 2, 0); barrel(2300, y); crate(1800, y, 2); crateStack(1500, y, 3, 0); barrel(1400, y); crate(900, y, 0); barrel(800, y); metal(600, y, 5);
        // sala de emboscada pesada
        Encounter e = encounter(1960, 2640, y, "COLADA DE ACERO");
        e.spawn(Type.HEAVY, 2050, y, 20).spawn(Type.KAMIKAZE, 2580, y, 90).spawn(Type.KAMIKAZE, 2560, y, 130).spawn(Type.GRUNT, 2060, y, 200).spawn(Type.BOMBER, 2540, y, 260);
        beam(2150, y - 105, 180); beam(2330, y - 210, 180);
        // ascensor al piso superior
        Platform lift = new Platform(1830, y, 120, 14, true).lift(Y(6), y); W.platforms().add(lift); d(Decor.Type.RAIL, 1820, Y(6), 140, 400, 5);
        en(Type.TURRET, 3000, y - 105); beam(2940, y - 105, 130);
        en(Type.GRUNT, 3150, y); en(Type.DRONE, 2900, y); en(Type.GRUNT, 1700, y); en(Type.SNIPER, 1500, y - 215); beam(1440, y - 215, 180); beam(1380, y - 105, 100);
        en(Type.HEAVY, 1250, y); en(Type.KAMIKAZE, 900, y); en(Type.GRUNT, 750, y); en(Type.BOMBER, 560, y); en(Type.TURRET, 400, y - 105); beam(340, y - 105, 130);
        pick(Pickup.Type.HEALTH, 3250, y); pick(Pickup.Type.HEALTH, 2700, y); pick(Pickup.Type.GRENADES, 1600, y); pick(Pickup.Type.AMMO, 650, y);
        ladder(230, Y(6), y);
    }

    // ------------------------------------------------------------------ T6 · FUNDICIÓN C (y = 2400, hacia la derecha)
    private static void tier6() {
        int t = 6, y = Y(t);
        decorTier(t);
        floor(0, 900, y); lava(900, y, 130); floor(1030, 1700, y); conveyor(1700, 2100, y, 1.7); floor(2100, 2600, y); lava(2600, y, 140); floor(2740, 3600, y);
        beam(940, y - 70, 50); beam(2640, y - 70, 50);
        cp(260, y);
        sign("FUNDICIÓN · HORNO PRINCIPAL", 400, y - 330, 420);
        hazard(Hazard.Type.ELECTRIC, 1300, y - 78, 100, 78, 240, 30); d(Decor.Type.COLUMN, 1290, y - 90, 12, 90, 4); d(Decor.Type.COLUMN, 1390, y - 90, 12, 90, 4);
        hazard(Hazard.Type.STEAM, 2250, y - 160, 50, 160, 220, 0); d(Decor.Type.VENT, 2250, y - 16, 50, 16, 9);
        crateStack(480, y, 2, 0); barrel(700, y); crate(1100, y, 2); crateStack(1550, y, 2, 0); barrel(1650, y); metal(2400, y, 4); crateStack(2900, y, 3, 0); barrel(3000, y); crate(3200, y, 3);
        int up = y - 215; beam(1100, up, 480); stairs(1640, -1, y, up); stairs(1040, 1, y, up);
        en(Type.GRUNT, 500, y); en(Type.BOMBER, 700, y); en(Type.KAMIKAZE, 850, y); en(Type.DRONE, 1100, y); en(Type.SNIPER, 1450, up);
        en(Type.HEAVY, 1250, y); en(Type.GRUNT, 1900, y); en(Type.TURRET, 2200, y - 105); beam(2150, y - 105, 130); en(Type.HEAVY, 2400, y);
        en(Type.BOMBER, 2900, y); en(Type.KAMIKAZE, 3050, y); en(Type.DRONE, 3200, y); en(Type.GRUNT, 3300, y);
        pick(Pickup.Type.HEALTH, 400, y); pick(Pickup.Type.GRENADES, 1000, y); pick(Pickup.Type.HEALTH, 2350, y); pick(Pickup.Type.AMMO, 3100, y);
        ladder(3340, Y(7), y);
    }

    // ------------------------------------------------------------------ T7 · CHIMENEAS A (y = 2000, exterior, hacia la izquierda)
    private static void tier7() {
        int t = 7, y = Y(t);
        decorTier(t);
        floor(0, 3600, y);
        cp(3300, y);
        d(Decor.Type.CHIMNEY, 2300, y - 700, 160, 700, 0); d(Decor.Type.CHIMNEY, 700, y - 640, 140, 640, 1);
        sign("CHIMENEAS · SECTOR NORTE", 3000, y - 300, 380);
        crateStack(3100, y, 2, 0); barrel(2950, y); crate(2800, y, 3); crateStack(2500, y, 2, 0); barrel(2000, y); crate(1850, y, 2); crateStack(1500, y, 3, 0); crate(1000, y, 0); barrel(900, y); crateStack(500, y, 2, 0);
        int up = y - 215; beam(2000, up, 700); stairs(2740, -1, y, up); stairs(1940, 1, y, up);
        hazard(Hazard.Type.STEAM, 1300, y - 170, 50, 170, 200, 0); d(Decor.Type.VENT, 1300, y - 16, 50, 16, 9);
        hazard(Hazard.Type.STEAM, 1700, y - 170, 50, 170, 200, 100); d(Decor.Type.VENT, 1700, y - 16, 50, 16, 9);
        en(Type.SNIPER, 3150, up); beam(3060, up, 200); stairs(3040, 1, y, up);
        en(Type.DRONE, 2900, y); en(Type.GRUNT, 2650, y); en(Type.BOMBER, 2350, up); en(Type.GRUNT, 2200, up); en(Type.SNIPER, 2050, up);
        en(Type.GRUNT, 1900, y); en(Type.HEAVY, 1500, y); en(Type.DRONE, 1200, y); en(Type.GRUNT, 1000, y); en(Type.SNIPER, 800, y - 215); beam(740, y - 215, 180); beam(680, y - 105, 100);
        en(Type.KAMIKAZE, 600, y); en(Type.GRUNT, 450, y);
        pick(Pickup.Type.HEALTH, 3200, y); pick(Pickup.Type.GRENADES, 2700, y); pick(Pickup.Type.HEALTH, 1650, y); pick(Pickup.Type.AMMO, 400, y);
        ladder(230, Y(8), y);
    }

    // ------------------------------------------------------------------ T8 · CHIMENEAS B (y = 1600, hacia la derecha)
    private static void tier8() {
        int t = 8, y = Y(t);
        decorTier(t);
        floor(0, 3600, y);
        cp(260, y);
        d(Decor.Type.CHIMNEY, 1600, y - 700, 180, 700, 2);
        sign("CHIMENEAS · SECTOR SUR", 400, y - 300, 340);
        crateStack(540, y, 2, 0); barrel(660, y); crate(800, y, 2); crateStack(1000, y, 3, 0); barrel(1100, y);
        // emboscada aérea
        Encounter e = encounter(1280, 2060, y, "TORRE DE CONTROL");
        e.spawn(Type.DRONE, 1500, y, 20).spawn(Type.DRONE, 1900, y, 50).spawn(Type.SNIPER, 1340, y - 215, 100).spawn(Type.GRUNT, 1990, y, 160).spawn(Type.HEAVY, 1400, y, 260).spawn(Type.KAMIKAZE, 1990, y, 320);
        beam(1420, y - 105, 180); beam(1620, y - 215, 200); beam(1760, y - 105, 160); beam(1320, y - 215, 100);
        crate(1700, y, 0); barrel(1580, y); barrel(1850, y);
        Platform lift = new Platform(2220, y, 120, 14, true).lift(Y(9), y); W.platforms().add(lift); d(Decor.Type.RAIL, 2210, Y(9), 140, 400, 5);
        hazard(Hazard.Type.STEAM, 2480, y - 160, 50, 160, 210, 0); d(Decor.Type.VENT, 2480, y - 16, 50, 16, 9);
        crateStack(2700, y, 2, 0); metal(2800, y, 6); barrel(2950, y); crate(3150, y, 2);
        en(Type.GRUNT, 550, y); en(Type.SNIPER, 800, y - 105); beam(740, y - 105, 130); en(Type.BOMBER, 1050, y);
        en(Type.TURRET, 2620, y - 215); beam(2560, y - 215, 140); stairs(2550, 1, y, y - 215); en(Type.GRUNT, 2750, y); en(Type.HEAVY, 2900, y); en(Type.DRONE, 3000, y); en(Type.BOMBER, 3150, y); en(Type.KAMIKAZE, 3250, y);
        pick(Pickup.Type.HEALTH, 700, y); pick(Pickup.Type.GRENADES, 1100, y); pick(Pickup.Type.HEALTH, 2150, y); pick(Pickup.Type.AMMO, 2850, y); pick(Pickup.Type.GRENADES, 3200, y);
        ladder(3340, Y(9), y);
    }

    // ------------------------------------------------------------------ T9 · CUMBRE (y = 1200, hacia la izquierda, escalera al jefe en x = 1000)
    private static void tier9() {
        int t = 9, y = Y(t);
        decorTier(t);
        floor(0, 3600, y);
        cp(3300, y);
        sign("CUMBRE · ÚLTIMO TRAMO", 2800, y - 300, 380);
        crateStack(3100, y, 2, 0); barrel(2980, y); crate(2750, y, 2); crateStack(2500, y, 3, 0); barrel(2380, y); metal(2150, y, 4); crateStack(1800, y, 2, 0); barrel(1650, y); crate(1450, y, 3);
        int up = y - 215; beam(2250, up, 480); stairs(2770, -1, y, up); stairs(2190, 1, y, up);
        hazard(Hazard.Type.ELECTRIC, 1900, y - 78, 100, 78, 220, 0); d(Decor.Type.COLUMN, 1890, y - 90, 12, 90, 4); d(Decor.Type.COLUMN, 1990, y - 90, 12, 90, 4);
        hazard(Hazard.Type.STEAM, 1500, y - 170, 50, 170, 200, 30); d(Decor.Type.VENT, 1500, y - 16, 50, 16, 9);
        en(Type.SNIPER, 3200, y); en(Type.GRUNT, 3050, y); en(Type.HEAVY, 2850, y); en(Type.DRONE, 2700, y); en(Type.SNIPER, 2400, up); en(Type.BOMBER, 2300, up);
        en(Type.KAMIKAZE, 2150, y); en(Type.GRUNT, 2050, y); en(Type.HEAVY, 1700, y); en(Type.DRONE, 1400, y); en(Type.TURRET, 1250, y - 105); beam(1190, y - 105, 130);
        en(Type.GRUNT, 1100, y); en(Type.BOMBER, 1500, y - 0);
        pick(Pickup.Type.HEALTH, 3250, y); pick(Pickup.Type.GRENADES, 2650, y); pick(Pickup.Type.HEALTH, 1950, y); pick(Pickup.Type.AMMO, 1350, y); pick(Pickup.Type.HEALTH, 1150, y);
        hint(1100, y - 80, 180, 80, "Más adelante: TITÁN-9. Reúne salud y granadas antes de subir");
        ladder(1000, Y(10), y);
    }

    // ------------------------------------------------------------------ T10 · AZOTEA (jefe) y = 800
    private static void arena() {
        int y = Y(10); int ax = 900, aw = 2000;
        solid(ax, y, aw, 36, Style.ROOF);
        solid(ax - 30, y - 600, 30, 640, Style.STEEL); solid(ax + aw, y - 600, 30, 640, Style.STEEL);
        d(Decor.Type.COLUMN, ax + 40, y + 36, 40, 364, 3); d(Decor.Type.COLUMN, ax + aw - 80, y + 36, 40, 364, 3);
        for (int x = ax + 300; x < ax + aw - 200; x += 420) d(Decor.Type.COLUMN, x, y + 36, 30, 364, 3);
        beam(1250, y - 112, 280); beam(2270, y - 112, 280); beam(1700, y - 224, 300);
        d(Decor.Type.HELIPAD, 2640, y - 6, 240, 8, 0);
        d(Decor.Type.LAMP, 1100, y - 400, 40, 20, 3); d(Decor.Type.LAMP, 2000, y - 400, 40, 20, 3); d(Decor.Type.LAMP, 2700, y - 400, 40, 20, 3);
        dfront(Decor.Type.RAIL, ax, y - 34, aw, 34, 3);
        sign("AZOTEA · HELIPUERTO DE EXTRACCIÓN", 1500, y - 330, 560);
        W.exit = new LevelExit(2680, y - 100, 150, 100);
        crate(1100, y, 2); metal(1200, y, 6); barrel(1060, y);
        cp(1100, y);
        W.arena = new Rectangle(ax, y - 560, aw, 600);
        W.bossFloorY = y;
        W.boss = new Boss(2300, y, ax + 30, ax + aw - 30);
        W.bossTrigger = new Rectangle(1330, y - 600, 1570, 640);
        W.bossLadder = W.ladders().get(W.ladders().size() - 1);
        W.bossGates = new Platform[0];
        // pilares laterales que ocultan munición (destruibles) para el combate
        bricks(ax + 60, y, 1, 2); bricks(ax + aw - 100, y, 1, 2);
    }

    private static void zones() {
        int W0 = MundoJuego.WORLD_WIDTH;
        z(0, Y(1) + 14, W0, 386, "ZONA 1 · PATIO DE CARGA");
        z(0, Y(3) - 386, W0, 386 * 3 - 0, "ZONA 2 · ALMACENES");
        z(0, Y(6) - 386, W0, 386 * 3, "ZONA 3 · FUNDICIÓN");
        z(0, Y(9) - 386, W0, 386 * 3, "ZONA 4 · CHIMENEAS");
        W.triggers.add(new Trigger(Trigger.Kind.ZONE, 880, Y(10) - 560, 700, 600, "AZOTEA · ¡PREPÁRATE!"));
    }
    private static void z(int x, int y, int w, int h, String s) { W.triggers.add(new Trigger(Trigger.Kind.ZONE, x, y, w, h, s)); }
}
