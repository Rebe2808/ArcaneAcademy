package frontend.juego;

import backend.Jugador;
import backend.Partida;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mundo del juego "Torre Industrial": estado, física, combate y reglas. El dibujo está en {@link Renderer}
 * y el mapa en {@link LevelBuilder}.
 */
public final class MundoJuego {
    public static final int WORLD_WIDTH = 3600, WORLD_HEIGHT = 5000;
    public static final double VIEW_H = 720;
    public enum State { PLAY, DYING, GAME_OVER, VICTORY }

    /** Resplandor temporal (explosiones, farolas, disparos). */
    public static final class Glow { public double x, y, r; public int rgb, life, max; }

    private final List<Platform> platforms = new ArrayList<>();
    private final List<Ladder> ladders = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Destructible> destructibles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Checkpoint> checkpoints = new ArrayList<>();
    public final List<Pickup> pickups = new ArrayList<>();
    public final List<Decor> decor = new ArrayList<>();
    public final List<Hazard> hazards = new ArrayList<>();
    public final List<Trigger> triggers = new ArrayList<>();
    public final List<Encounter> encounters = new ArrayList<>();
    public final List<Glow> glows = new ArrayList<>();
    private final Camera2D camera = new Camera2D();
    public final Physics phys = new Physics(this);
    public final Random rnd = new Random(11);

    /** Modelo de la partida (backend): puntaje, bajas y el Jugador viven ahi, no en el motor grafico. */
    private final Partida partida;
    /** Mejores puntajes (de menor a mayor), se cargan una sola vez al terminar la partida. */
    public int[] ranking;
    public Player player; public Boss boss; public LevelExit exit; public Checkpoint lastCheckpoint;
    public Rectangle bossTrigger, arena; public Ladder bossLadder;
    public Platform[] bossGates = new Platform[0];
    public double startX, startY;
    public State state = State.PLAY;
    public int time, totalEnemies, dyingTimer, victoryTimer, bannerTime, hintTime, flashRed, bossBanner;
    public String banner = "", hint = "";
    public boolean godMode, bossStarted, bossDefeated, paused;
    public double mouseWx, mouseWy, viewScale = 1; public int viewW = 1200, viewH = 720;
    public int totalDrops;
    public boolean crosshair;
    private final Renderer renderer = new Renderer();
    /** Dibuja el mundo y el HUD en un lienzo de width x height píxeles. */
    public void render(java.awt.Graphics2D g, int width, int height) { renderer.render(g, this, width, height); }

    public MundoJuego(Partida partida) { this.partida = partida; build(); }
    public Partida partida() { return partida; }
    public Jugador jugador() { return partida.getJugador(); }
    public int score() { return partida.getPuntaje(); }
    public int kills() { return partida.getBajas(); }
    public int deaths() { return partida.getCaidas(); }

    private void build() {
        platforms.clear(); ladders.clear(); enemies.clear(); projectiles.clear(); bombs.clear(); destructibles.clear();
        particles.clear(); checkpoints.clear(); pickups.clear(); decor.clear(); hazards.clear(); triggers.clear();
        encounters.clear(); glows.clear();
        ranking = null; state = State.PLAY; time = 0; bossStarted = false; bossDefeated = false; boss = null;
        LevelBuilder.build(this);
        totalEnemies = enemies.size() + 0;
        for (Encounter e : encounters) totalEnemies += e.spawns.size();
        // Si la partida viene de un guardado, se reanuda en el ultimo punto de control alcanzado.
        int idx = Math.max(0, Math.min(partida.getCheckpoint(), checkpoints.size() - 1));
        lastCheckpoint = checkpoints.isEmpty() ? null : checkpoints.get(idx);
        for (int i = 0; i <= idx && i < checkpoints.size(); i++) checkpoints.get(i).activate();
        if (lastCheckpoint != null) { startX = lastCheckpoint.x(); startY = lastCheckpoint.y(); }
        player = new Player(partida.getJugador(), startX, startY);
        camera.unlock(); camera.zoomTo(1); camera.snap();
        phys.rebuild();
        showBanner("MAZMORRAS UNSA · TORRE INDUSTRIAL", 220);
    }
    /** Reinicia la torre completa tras un game over. */
    public void reset() { partida.reiniciarIntento(); build(); }

    // ---------------------------------------------------------------- acceso para el constructor de niveles
    public List<Platform> platforms() { return platforms; } public List<Ladder> ladders() { return ladders; }
    public List<Enemy> enemies() { return enemies; } public List<Projectile> projectiles() { return projectiles; }
    public List<Bomb> bombs() { return bombs; } public List<Destructible> destructibles() { return destructibles; }
    public List<Particle> particles() { return particles; } public List<Checkpoint> checkpoints() { return checkpoints; }
    public Camera2D camera() { return camera; }
    public void showBanner(String s, int frames) { banner = s; bannerTime = frames; }
    public void showHint(String s) { hint = s; hintTime = 280; }
    public void addParticle(Particle p) { if (particles.size() > 2400) particles.subList(0, 300).clear(); particles.add(p); }
    public void addGlow(double x, double y, double r, int rgb, int life) {
        Glow g = new Glow(); g.x = x; g.y = y; g.r = r; g.rgb = rgb; g.life = life; g.max = life; glows.add(g);
    }
    public void setPaused(boolean p) { paused = p; }

    // ---------------------------------------------------------------- bucle principal
    public void update(PlayerController in) {
        if (ranking == null && (state == State.GAME_OVER || state == State.VICTORY))
            ranking = backend.persistencia.AlmacenamientoArchivo.registrarPuntaje(partida.getPuntaje());
        mouseWx = camera.x() + in.mouseX / viewScale; mouseWy = camera.y() + in.mouseY / viewScale;
        if (bannerTime > 0) bannerTime--; if (hintTime > 0) hintTime--; if (flashRed > 0) flashRed--;
        updateParticles();
        if (state == State.GAME_OVER) { in.endFrame(); return; }
        if (state == State.VICTORY) { victoryTimer++; in.endFrame(); return; }
        time++;
        player.sync();
        for (Platform p : platforms) p.updateLift();
        carryActors();
        phys.rebuild();

        if (state == State.DYING) { if (--dyingTimer <= 0) afterDeath(); }
        player.update(this, in);
        updateEncounters(); updateEnemies(); updateBoss();
        updateProjectiles(); updateBombs(); updatePickups();
        sweepDestructibles();
        updateHazards(); updateWorldTriggers();
        updateCamera();
        in.endFrame();
    }

    private void carryActors() {
        for (Platform p : platforms) {
            if (!p.lift || p.dy == 0) continue;
            if (player.standingOn == p && !player.dead) player.y += p.dy;
            for (Enemy e : enemies) if (e.standingOn == p) e.y += p.dy;
            for (Pickup k : pickups) if (k.standingOn == p) k.y += p.dy;
        }
    }

    private void updateCamera() {
        double scale = viewScale * camera.zoom(); double vw = viewW / scale, vh = viewH / scale;
        Player p = player;
        double ax = p.facing * 80 + p.vx * 7, ay = p.climbing ? p.vy * 22 : (p.grounded ? -10 : Math.max(-60, Math.min(90, p.vy * 7)));
        if (camera.isLocked()) { ax = 0; ay = -20; }
        camera.follow(p.cx(), p.cy(), vw, vh, WORLD_WIDTH, WORLD_HEIGHT, ax, ay);
    }

    private void updateParticles() {
        for (int i = particles.size() - 1; i >= 0; i--) { Particle p = particles.get(i); p.update(); if (p.life() <= 0) particles.remove(i); }
        for (int i = glows.size() - 1; i >= 0; i--) if (--glows.get(i).life <= 0) glows.remove(i);
    }

    // ---------------------------------------------------------------- búsquedas
    public Ladder findLadder(Player p, boolean up, boolean down) {
        for (Ladder l : ladders) {
            if (l.sealed) continue;
            double cx = p.cx(), f = p.feet();
            if (!l.canGrab(cx, f)) continue;
            if (up && f > l.top + 10) return l;
            if (down && f < l.bottom() - 24) return l;
        }
        return null;
    }
    public boolean groundAhead(Actor a, int dir) {
        double px = dir > 0 ? a.x + a.w + 5 : a.x - 5;
        return phys.groundAt(px, a.y + a.h + 10);
    }
    public void alertAllies(Enemy src) {
        for (Enemy e : enemies) if (e != src && e.alive() && e.state == Enemy.State.PATROL && Math.abs(e.cx() - src.cx()) < 340 && Math.abs(e.cy() - src.cy()) < 200) e.alertTo(player.cx(), player.cy());
    }
    private void noise(double x, double y, double r) {
        for (Enemy e : enemies) if (e.alive() && e.state == Enemy.State.PATROL && Math.hypot(e.cx() - x, e.cy() - y) < r) e.alertTo(x, y);
    }
    public int countDrones() { int n = 0; for (Enemy e : enemies) if (e.type == Enemy.Type.DRONE && e.alive()) n++; return n; }

    // ---------------------------------------------------------------- jugador: disparo, bombas, golpe
    public void playerShoot(Player p) {
        Weapon wp = p.weapon;
        double[] m = Sprites.muzzle(Sprites.PLAYER, p.held(), p.aimLocal);
        double mx = p.cx() + m[0] * p.facing, my = p.feet() + m[1];
        for (int i = 0; i < wp.pellets; i++) {
            double a = p.aimWorld + (rnd.nextDouble() - 0.5) * 2 * wp.spread;
            double sp = wp.speed * (wp.pellets > 1 ? 0.85 + rnd.nextDouble() * 0.3 : 1);
            projectiles.add(new Projectile(wp.pellets > 1 ? Projectile.Kind.PELLET : Projectile.Kind.PLAYER, mx, my, Math.cos(a) * sp, Math.sin(a) * sp, wp.life, wp.damage, true));
        }
        p.fireCd = wp.cooldown; p.fireVisual = 6;
        if (!wp.infinite() && --p.ammo <= 0) { p.weapon = Weapon.RIFLE; p.ammo = -1; showHint("Sin munición: vuelves al fusil"); }
        addParticle(new Particle(Particle.Type.FLASH, mx, my, 0, 0, 3, wp.pellets > 1 ? 16 : 11, 0xFFE9A0));
        addGlow(mx, my, 70, 0xFFC060, 3);
        addParticle(new Particle(Particle.Type.SHELL, p.cx(), p.feet() - 28, -p.facing * (1 + rnd.nextDouble()), -2 - rnd.nextDouble(), 40, 2.5, 0xE8C050));
        p.vx -= Math.cos(p.aimWorld) * wp.recoil * 0.25; camera.shake(wp.pellets > 1 ? 0.14 : 0.025);
        noise(p.cx(), p.cy(), 520);
        Sfx.play(wp == Weapon.SHOTGUN ? "shotgun" : wp == Weapon.SMG ? "shoot" : "rifle");
    }
    public void throwPlayerBomb(Player p, boolean mouse) {
        double sx = p.cx() + p.facing * 8, sy = p.cy() - 10; double vx, vy;
        if (mouse) {
            double dist = Math.hypot(mouseWx - sx, mouseWy - sy); double fl = Math.max(22, Math.min(58, dist / 8));
            double[] v = Bomb.solve(sx, sy, mouseWx, mouseWy, fl); vx = v[0]; vy = v[1];
        } else { vx = p.facing * 5.4 + p.vx * 0.35; vy = -5.6; if (p.aimLocal < -0.5) { vx = p.facing * 2.6 + p.vx * 0.3; vy = -9.6; } else if (p.aimLocal > 0.5) { vx = p.facing * 3.0; vy = -1.5; } }
        Bomb b = throwBomb(sx, sy, vx, vy, 85, true, null);
        b.radius = 118; b.blast = 75;
        p.grenades--; p.grenadeCd = 24; Sfx.play("throw");
    }
    public Bomb throwBomb(double x, double y, double vx, double vy, int fuse, boolean byPlayer, Object unused) {
        Bomb b = new Bomb(x, y, vx, vy, fuse); b.byPlayer = byPlayer; b.friendly = byPlayer; if (!byPlayer) { b.blast = 38; b.radius = 95; }
        bombs.add(b); if (!byPlayer) Sfx.play("throw"); return b;
    }
    public void playerMelee(Player p) {
        double x0 = p.facing > 0 ? p.cx() : p.cx() - 50, y0 = p.y + 2; Rectangle r = new Rectangle((int) x0, (int) y0, 50, 46);
        boolean hit = false;
        for (Enemy e : enemies) if (e.alive() && e.rect().intersects(r)) { e.hurt(this, 30, p.facing * 7, -3, 0); hit = true; camera.shake(0.1); }
        for (Destructible d : destructibles) if (!d.destroyed() && d.bounds().intersects(r)) { d.hit(34); hit = true; }
        if (boss != null && boss.vulnerable() && r.intersects(boss.rect())) { boss.hurt(this, 22, 2); hit = true; }
        for (Projectile pr : projectiles) if (pr.active() && !pr.friendly() && !pr.wave && r.contains(pr.x(), pr.y())) { pr.deactivate(); sparks(pr.x(), pr.y(), 6, 0xFFF0A0); Sfx.play("ping"); partida.sumarPuntos(5); }
        if (hit) { Sfx.play("hit"); sparks(p.cx() + p.facing * 30, p.cy(), 8, 0xFFFFFF); }
    }
    public void sparks(double x, double y, int n, int rgb) {
        for (int i = 0; i < n; i++) addParticle(new Particle(Particle.Type.SPARK, x, y, (rnd.nextDouble() - .5) * 6, (rnd.nextDouble() - .7) * 5, 14 + rnd.nextInt(10), 2, rgb));
    }

    // ---------------------------------------------------------------- enemigos
    public void enemyShoot(Enemy e, double ang, double speed, int dmg, Projectile.Kind kind, double[] off, String sfx) {
        double mx, my;
        if (e.humanoid()) { mx = e.cx() + off[0] * e.facing; my = e.feet() + off[1]; } else { mx = e.cx() + off[0]; my = e.y + off[1]; }
        Projectile p = new Projectile(kind, mx, my, Math.cos(ang) * speed, Math.sin(ang) * speed, kind == Projectile.Kind.SNIPER ? 120 : 150, dmg, false);
        p.pisoOrigen = piso(my);   // las balas enemigas no atraviesan de un piso a otro
        projectiles.add(p);
        addParticle(new Particle(Particle.Type.FLASH, mx, my, 0, 0, 3, kind == Projectile.Kind.SNIPER ? 18 : 10, 0xFFB070));
        addGlow(mx, my, 55, 0xFF8040, 3);
        if (Math.hypot(e.cx() - player.cx(), e.cy() - player.cy()) < 800) Sfx.play(sfx);
    }
    public void bossShot(double x, double y, double ang, double speed) {
        Projectile p = new Projectile(Projectile.Kind.ENERGY, x, y, Math.cos(ang) * speed, Math.sin(ang) * speed, 170, 12, false); p.big = true;
        projectiles.add(p); addGlow(x, y, 80, 0xFF4030, 4); Sfx.play("heavy");
    }
    public void shockwave(double x, double feetY, int dir) {
        Projectile p = new Projectile(Projectile.Kind.ENERGY, x + dir * 40, feetY - 10, dir * 5.6, 0, 80, 18, false); p.wave = true; p.groundY = feetY; projectiles.add(p);
    }
    public void spawnBossDrone() {
        double x = boss.cx() + (rnd.nextBoolean() ? -420 : 420); x = Math.max(arena.x + 60, Math.min(arena.x + arena.width - 60, x));
        Enemy d = new Enemy(Enemy.Type.DRONE, x, arena.y + 40, 200); d.fromEncounter = true; d.alertTo(player.cx(), player.cy()); enemies.add(d);
        addGlow(x, d.cy(), 90, 0x60C0FF, 14); totalEnemies++;
    }
    public void onEnemyKilled(Enemy e) {
        if (!e.counted) { e.counted = true; partida.registrarBaja(e.modelo()); }   // exp y puntos los decide el backend
        double r = rnd.nextDouble();
        if (r < 0.16) spawnPickup(Pickup.Type.HEALTH, e.cx(), e.cy());
        else if (r < 0.30) spawnPickup(Pickup.Type.AMMO, e.cx(), e.cy());
        else if (r < 0.38) spawnPickup(Pickup.Type.GRENADES, e.cx(), e.cy());
        Sfx.play("hit");
    }
    public void spawnPickup(Pickup.Type t, double cx, double cy) { Pickup k = new Pickup(t, cx, cy); k.vx = (rnd.nextDouble() - .5) * 2; pickups.add(k); }

    private void updateEnemies() {
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            boolean near = Math.abs(e.cx() - player.cx()) < 1500 && Math.abs(e.cy() - player.cy()) < 1100;
            if (near || !e.alive() || e.fromEncounter) e.update(this);
            if (e.remove) enemies.remove(i);
        }
    }

    // ---------------------------------------------------------------- jefe
    private void updateBoss() {
        if (boss == null) return;
        if (!bossStarted && bossTrigger != null && player.rect().intersects(bossTrigger) && !player.dead) {
            bossStarted = true; boss.activate();
            camera.lock(arena.x, arena.y, arena.width, arena.height); camera.zoomTo(0.84);
            if (bossLadder != null) bossLadder.sealed = true;
            for (Platform g : bossGates) g.enabled = true;
            showBanner("¡TITÁN-9!", 200); Sfx.play("roar");
        }
        boss.update(this);
    }
    public void onBossFightStart() { showHint("Dispara al núcleo cuando TITÁN-9 se aturda · las granadas lo dañan siempre"); }
    public void onBossPhase(int phase) {
        showBanner("TITÁN-9 · FASE " + phase, 140); camera.shake(0.7); Sfx.play("roar");
        spawnPickup(Pickup.Type.HEALTH, arena.x + arena.width * 0.5, arena.y + 60);
        spawnPickup(Pickup.Type.GRENADES, arena.x + arena.width * 0.3, arena.y + 60);
        spawnPickup(Pickup.Type.AMMO, arena.x + arena.width * 0.7, arena.y + 60);
    }
    public void onBossDying() { showBanner("¡TITÁN-9 CAE!", 200); for (Projectile p : projectiles) if (!p.friendly()) p.deactivate(); }
    public void onBossDefeated(Boss b) {
        bossDefeated = true; partida.registrarBaja(b.modelo()); exit.unlock();
        for (Platform g : bossGates) g.enabled = false;
        if (bossLadder != null) bossLadder.sealed = false;
        explode(b.cx(), b.cy(), 220, 0, false); camera.shake(1); addGlow(b.cx(), b.cy(), 500, 0xFFFFFF, 26); Sfx.play("boom");
        showBanner("¡VICTORIA! Sube al helicóptero de extracción", 320);
        spawnPickup(Pickup.Type.LIFE, b.cx(), b.cy());
        camera.unlock(); camera.zoomTo(1);
        for (int i = 0; i < 60; i++) addParticle(new Particle(Particle.Type.DEBRIS, b.cx() + rnd.nextGaussian() * 40, b.cy() + rnd.nextGaussian() * 40, rnd.nextGaussian() * 5, -rnd.nextDouble() * 9, 80, 3 + rnd.nextInt(4), 0x5A606C));
        boss = null;
    }

    // ---------------------------------------------------------------- encuentros (salas con compuertas)
    private void updateEncounters() {
        if (player.dead) return;
        for (Encounter en : encounters) {
            if (en.state == 0 && player.rect().intersects(en.trigger)) {
                en.state = 1; en.timer = 0; for (Platform g : en.gates) g.enabled = true;
                showBanner("¡EMBOSCADA! " + en.name, 160); Sfx.play("roar"); camera.shake(0.3);
            }
            if (en.state == 1) {
                en.timer++; boolean allSpawned = true;
                for (Encounter.Spawn s : en.spawns) {
                    if (s.done) continue; allSpawned = false;
                    if (en.timer >= s.delay) {
                        s.done = true; Enemy e = new Enemy(s.type, s.x, s.feetY, 260); e.fromEncounter = true; e.alertTo(player.cx(), player.cy());
                        if (e.state == Enemy.State.PATROL) e.state = Enemy.State.ALERT; enemies.add(e); en.alive.add(e);
                        addGlow(s.x, s.feetY - 24, 90, 0x60C0FF, 12);
                        for (int i = 0; i < 12; i++) addParticle(new Particle(Particle.Type.SPARK, s.x, s.feetY - 24, rnd.nextGaussian() * 3, rnd.nextGaussian() * 3, 18, 2, 0x80E0FF));
                    }
                }
                if (allSpawned) {
                    boolean any = false; for (Enemy e : en.alive) if (e.alive()) { any = true; break; }
                    if (!any) { en.state = 2; for (Platform g : en.gates) g.enabled = false; showBanner("SALA DESPEJADA", 110); Sfx.play("checkpoint"); partida.sumarPuntos(200); }
                }
            }
        }
    }

    // ---------------------------------------------------------------- proyectiles
    private void updateProjectiles() {
        for (int i = projectiles.size() - 1; i >= 0; i--) {
            Projectile p = projectiles.get(i);
            if (p.wave) { stepWave(p); }
            else {
                double sp = Math.max(Math.abs(p.vx), Math.abs(p.vy)); int n = (int) Math.ceil(sp / 4.5);
                for (int s = 0; s < n && p.active(); s++) { p.advance(1.0 / n); hitTest(p); }
                p.tick();
            }
            if (!p.active()) projectiles.remove(i);
        }
    }
    private void stepWave(Projectile p) {
        p.advance(1); p.tick();
        if (time % 2 == 0) addParticle(new Particle(Particle.Type.FIRE, p.x, p.groundY - 4, 0, -1.5, 16, 7, 0xFFA040));
        if (phys.solidAt(p.x + Math.signum(p.vx) * 8, p.groundY - 12)) p.deactivate();
        if (!player.dead && player.overlaps(p.x - 12, p.groundY - 28, 24, 28)) { if (player.hurt(this, p.damage(), p.x - p.vx * 5)) p.deactivate(); }
    }
    private void hitTest(Projectile p) {
        double x = p.x, y = p.y;
        if (x < 0 || x > WORLD_WIDTH || y < -200 || y > WORLD_HEIGHT) { p.deactivate(); return; }
        if (p.pisoOrigen >= 0 && piso(y) != p.pisoOrigen) { sparks(x, y, 3, 0xFFB070); p.deactivate(); return; }
        int si = phys.solidIndexAt(x, y);
        if (si >= 0) {
            Destructible d = phys.destructibleAt(si);
            if (d != null) { d.hit(p.damage()); Sfx.play("crate"); debrisHit(x, y, d); }
            sparks(x, y, 4, 0xFFE9A0); p.deactivate(); return;
        }
        for (Destructible d : destructibles) {
            if (d.kind == Destructible.Kind.BARREL && !d.destroyed() && x >= d.x && x <= d.x + d.w && y >= d.y && y <= d.y + d.h) {
                d.hit(p.damage() + 8); sparks(x, y, 5, 0xFFD070); p.deactivate(); return;
            }
        }
        if (p.friendly()) {
            for (Enemy e : enemies) {
                if (!e.alive()) continue;
                if (x >= e.x - 2 && x <= e.x + e.w + 2 && y >= e.y - 2 && y <= e.y + e.h + 2) {
                    e.hurt(this, p.damage(), Math.signum(p.vx) * 3, -1.5, p.vx);
                    sparks(x, y, 5, 0xFFA060); p.deactivate(); return;
                }
            }
            if (boss != null && boss.vulnerable() && x >= boss.x && x <= boss.x + boss.w && y >= boss.y && y <= boss.y + boss.h) {
                boss.hurt(this, p.damage(), 0); sparks(x, y, 4, boss.exposed ? 0xFF8060 : 0xFFFFFF); p.deactivate();
            }
        } else if (!player.dead) {
            double rad = p.big ? 7 : 2;
            if (player.overlaps(x - rad, y - rad, rad * 2, rad * 2)) { if (player.hurt(this, p.damage(), x - p.vx * 4)) { p.deactivate(); } }
        }
    }
    private void debrisHit(double x, double y, Destructible d) {
        int c = switch (d.kind) { case BRICK -> 0xA05A3C; case STEEL -> 0x8A929E; case METAL_CRATE -> 0x6E7E6A; case HATCH -> 0x707880; default -> 0x9A6A3A; };
        for (int i = 0; i < 3; i++) addParticle(new Particle(Particle.Type.DEBRIS, x, y, (rnd.nextDouble() - .5) * 4, -rnd.nextDouble() * 3, 30, 2 + rnd.nextInt(2), c));
    }

    // ---------------------------------------------------------------- bombas
    private void updateBombs() {
        for (int i = bombs.size() - 1; i >= 0; i--) {
            Bomb b = bombs.get(i); b.age++; b.vy += Bomb.GRAVITY; b.spin += b.vspin;
            double nx = b.x + b.vx;
            if (phys.solidAt(nx + Math.signum(b.vx) * 5, b.y)) { b.vx = -b.vx * 0.45; b.vspin = b.vx * 0.06; } else b.x = nx;
            if (b.x < 5 || b.x > WORLD_WIDTH - 5) { b.vx = -b.vx * 0.5; b.x = Math.max(5, Math.min(WORLD_WIDTH - 5, b.x)); }
            double ny = b.y + b.vy;
            if (b.vy > 0) {
                double surf = Double.NaN;
                int si = phys.solidIndexAt(b.x, ny + 5);
                if (si >= 0) surf = Math.floor(ny + 5) - ((ny + 5) % 1) ;
                double ow = phys.oneWayCross(b.x, b.y + 5, ny + 5);
                boolean landed = false; double sy2 = 0;
                if (si >= 0) { landed = true; Platform pl = phys.platformAt(si); Destructible dd = phys.destructibleAt(si); sy2 = pl != null ? pl.y : dd.y; }
                else if (!Double.isNaN(ow)) { landed = true; sy2 = ow; }
                if (landed) { b.y = sy2 - 5; b.vy = -b.vy * 0.4; b.vx *= 0.72; b.vspin = b.vx * 0.08; if (Math.abs(b.vy) < 1.2) b.vy = 0; } else b.y = ny;
            } else if (phys.solidAt(b.x, ny - 5)) { b.vy = -b.vy * 0.3; } else b.y = ny;
            if (b.y > WORLD_HEIGHT + 50) b.deactivate();
            // contacto
            if (b.age > 6) {
                if (b.byPlayer) { for (Enemy e : enemies) if (e.alive() && e.overlaps(b.x - 5, b.y - 5, 10, 10)) { b.detonate(); break; } if (boss != null && boss.vulnerable() && boss.overlaps(b.x - 5, b.y - 5, 10, 10)) b.detonate(); }
                else if (!player.dead && player.overlaps(b.x - 5, b.y - 5, 10, 10)) b.detonate();
            }
            b.burn();
            if (b.exploded()) { explode(b.x, b.y, b.radius, b.blast, b.byPlayer); bombs.remove(i); }
            else if (!b.active()) bombs.remove(i);
        }
    }

    // ---------------------------------------------------------------- explosiones
    public void explode(double x, double y, double r, int dmg, boolean byPlayer) {
        int nf = (int) (r / 5);
        for (int i = 0; i < nf; i++) { double a = rnd.nextDouble() * Math.PI * 2, s = rnd.nextDouble() * r / 12;
            addParticle(new Particle(Particle.Type.FIRE, x + Math.cos(a) * r * 0.2, y + Math.sin(a) * r * 0.2, Math.cos(a) * s, Math.sin(a) * s - 0.6, 20 + rnd.nextInt(16), 7 + rnd.nextDouble() * r / 12, rnd.nextBoolean() ? 0xFFB030 : 0xFF6A20)); }
        for (int i = 0; i < nf / 2; i++) addParticle(new Particle(Particle.Type.SMOKE, x + rnd.nextGaussian() * r * 0.25, y + rnd.nextGaussian() * r * 0.2, rnd.nextGaussian() * 1.2, -0.8 - rnd.nextDouble(), 50 + rnd.nextInt(40), 8 + rnd.nextDouble() * 8, 0x4A4640));
        for (int i = 0; i < nf; i++) { double a = rnd.nextDouble() * Math.PI * 2, s = 3 + rnd.nextDouble() * r / 9;
            addParticle(new Particle(Particle.Type.SPARK, x, y, Math.cos(a) * s, Math.sin(a) * s - 2, 20 + rnd.nextInt(20), 2, 0xFFE070)); }
        for (int i = 0; i < nf / 2; i++) addParticle(new Particle(Particle.Type.DEBRIS, x, y, rnd.nextGaussian() * r / 16, -rnd.nextDouble() * r / 9, 50, 2 + rnd.nextInt(3), 0x55504C));
        Particle ring = new Particle(Particle.Type.RING, x, y, 0, 0, 14, 6, 0xFFE0A0); ring.grow = r / 12; addParticle(ring);
        addGlow(x, y, r * 2.4, 0xFFA040, 16);
        double dp = Math.hypot(player.cx() - x, player.cy() - y);
        camera.shake(Math.max(0, 0.75 - dp / 1300) * (0.5 + r / 220)); Sfx.play(r >= 110 ? "boom" : "explosion");
        if (dmg <= 0) return;
        for (Destructible d : destructibles) {
            if (d.destroyed()) continue;
            double ddx = Math.max(Math.max(d.x - x, 0), x - (d.x + d.w)), ddy = Math.max(Math.max(d.y - y, 0), y - (d.y + d.h));
            double dist = Math.hypot(ddx, ddy);
            if (dist < r) d.hit((int) (dmg * (1.9 - dist / r * 1.2)) + 8, true);
        }
        for (Enemy e : enemies) {
            if (!e.alive()) continue;
            double dist = Math.hypot(e.cx() - x, e.cy() - y);
            if (dist < r + e.w / 2.0) {
                double k = 1 - 0.6 * Math.min(1, dist / r); double dir = e.cx() >= x ? 1 : -1;
                e.hurt(this, (int) (dmg * k * (byPlayer ? 1.0 : 0.7)), dir * (6 + 5 * k), -4 - 3 * k, 0);
            }
        }
        if (byPlayer && boss != null && boss.vulnerable() && Math.hypot(boss.cx() - x, boss.cy() - y) < r + 55) boss.hurt(this, dmg, 1);
        if (!player.dead && dp < r + 10) {
            double k = 1 - 0.6 * Math.min(1, dp / r);
            if (player.hurt(this, (int) (dmg * k * (byPlayer ? 0.6 : 1.0)), x)) { player.vx = (player.cx() >= x ? 1 : -1) * 5; player.vy = -6; }
        }
        for (Bomb b : bombs) if (b.active() && Math.hypot(b.x - x, b.y - y) < r * 0.6 && b.age > 4) b.detonate();
    }

    // ---------------------------------------------------------------- destructibles
    private void sweepDestructibles() {
        boolean changed = false;
        for (int i = destructibles.size() - 1; i >= 0; i--) {
            Destructible d = destructibles.get(i);
            if (d.flash > 0) d.flash--;
            if (!d.destroyed()) continue;
            changed = true; destructibles.remove(i);
            int c = switch (d.kind) { case BRICK -> 0xA85C3E; case STEEL -> 0x8C96A2; case METAL_CRATE -> 0x6F8068; case HATCH -> 0x6C747E; case BARREL -> 0xB03A2A; default -> 0x9E6C3A; };
            int n = Math.max(6, d.w * d.h / 220);
            for (int k = 0; k < Math.min(n, 18); k++) addParticle(new Particle(Particle.Type.DEBRIS, d.x + rnd.nextDouble() * d.w, d.y + rnd.nextDouble() * d.h, rnd.nextGaussian() * 2.2, -rnd.nextDouble() * 4, 50, 2 + rnd.nextInt(3), c));
            for (int k = 0; k < 3; k++) addParticle(new Particle(Particle.Type.SMOKE, d.cx(), d.cy(), rnd.nextGaussian() * 0.6, -0.6, 30, 5, 0x8C867E));
            if (d.kind == Destructible.Kind.BARREL) explode(d.cx(), d.cy(), 118, 58, true);
            else Sfx.play("crate");
            partida.sumarPuntos(d.kind == Destructible.Kind.BRICK ? 1 : 5);
            if (d.loot > 0) {
                Pickup.Type t = switch (d.loot) { case 2 -> Pickup.Type.HEALTH; case 3 -> Pickup.Type.AMMO; case 4 -> Pickup.Type.GRENADES; case 5 -> Pickup.Type.SMG; case 6 -> Pickup.Type.SHOTGUN;
                    default -> { double r = rnd.nextDouble(); yield r < 0.4 ? Pickup.Type.HEALTH : r < 0.75 ? Pickup.Type.AMMO : Pickup.Type.GRENADES; } };
                spawnPickup(t, d.cx(), d.cy() + d.h / 2.0);
            }
        }
        if (changed) phys.rebuild();
    }

    // ---------------------------------------------------------------- objetos
    private void updatePickups() {
        for (int i = pickups.size() - 1; i >= 0; i--) {
            Pickup k = pickups.get(i); k.age++;
            double d = Math.hypot(player.cx() - k.cx(), player.cy() - k.cy());
            if (!player.dead && d < 90 && k.age > 20) { k.vx += (player.cx() - k.cx()) * 0.012; k.vy -= 0.4; }
            k.vx *= 0.94; k.vy = Math.min(10, k.vy + Physics.GRAVITY * 0.9);
            phys.move(k, false, false);
            if (k.grounded) k.vx *= 0.8;
            if (!player.dead && player.overlaps(k.x, k.y, k.w, k.h) && k.age > 8) { applyPickup(k); pickups.remove(i); continue; }
            if (k.age > 2400) pickups.remove(i);
        }
    }
    private void applyPickup(Pickup k) {
        Player p = player; String msg;
        switch (k.type) {
            case HEALTH -> { p.heal(35); msg = "+35 SALUD"; }
            case AMMO -> { if (p.weapon == Weapon.RIFLE) { p.grenades = Math.min(9, p.grenades + 1); msg = "+1 GRANADA"; } else { p.ammo = Math.min(p.weapon.maxAmmo, p.ammo + p.weapon.maxAmmo / 2); msg = "+MUNICIÓN"; } }
            case GRENADES -> { p.grenades = Math.min(9, p.grenades + 3); msg = "+3 GRANADAS"; }
            case SMG -> { p.ammo = p.weapon == Weapon.SMG ? Math.min(Weapon.SMG.maxAmmo, p.ammo + 60) : Weapon.SMG.maxAmmo; p.weapon = Weapon.SMG; msg = "SUBFUSIL"; }
            case SHOTGUN -> { p.ammo = p.weapon == Weapon.SHOTGUN ? Math.min(Weapon.SHOTGUN.maxAmmo, p.ammo + 12) : Weapon.SHOTGUN.maxAmmo; p.weapon = Weapon.SHOTGUN; msg = "ESCOPETA"; }
            default -> { p.modelo().ganarVida(); msg = "+1 VIDA"; }
        }
        partida.sumarPuntos(10); Sfx.play("pickup"); showHint(msg); hintTime = 90;
        for (int i = 0; i < 8; i++) addParticle(new Particle(Particle.Type.SPARK, k.cx(), k.cy(), rnd.nextGaussian() * 2, rnd.nextGaussian() * 2 - 1, 18, 2, 0x80FFB0));
    }

    private void updateHazards() {
        if (player.dead) return;
        for (Hazard h : hazards) {
            boolean act = h.active(time);
            if (h.type == Hazard.Type.STEAM) {
                if (h.warning(time) && time % 3 == 0) addParticle(new Particle(Particle.Type.STEAM, h.x + h.w / 2.0 + rnd.nextGaussian() * 4, h.y + h.h - 4, rnd.nextGaussian() * 0.4, -1.2, 24, 4, 0xDDE4EA));
                if (act && time % 2 == 0) addParticle(new Particle(Particle.Type.STEAM, h.x + h.w / 2.0 + rnd.nextGaussian() * 8, h.y + h.h - 4, rnd.nextGaussian() * 0.8, -4 - rnd.nextDouble() * 3, 26, 6, 0xF0F4F8));
            } else if (h.type == Hazard.Type.ELECTRIC && act && time % 3 == 0) {
                addParticle(new Particle(Particle.Type.SPARK, h.x + rnd.nextDouble() * h.w, h.y + rnd.nextDouble() * h.h, rnd.nextGaussian() * 2, rnd.nextGaussian() * 2, 8, 2, 0x90E8FF));
            } else if (h.type == Hazard.Type.LAVA && time % 14 == 0) {
                addParticle(new Particle(Particle.Type.EMBER, h.x + rnd.nextDouble() * h.w, h.y, rnd.nextGaussian() * 0.3, -1 - rnd.nextDouble() * 1.5, 40, 2, 0xFF9030));
            }
            if (!act) continue;
            if (player.overlaps(h.x, h.y, h.w, h.h)) {
                if (h.type == Hazard.Type.LAVA) { if (player.hurt(this, 28, player.cx())) { player.vy = -10; } }
                else if (player.hurt(this, h.type == Hazard.Type.STEAM ? 14 : 16, h.x + h.w / 2.0)) { player.vy = -6; }
            }
            if (h.type == Hazard.Type.LAVA) for (Enemy e : enemies) if (e.alive() && e.humanoid() && e.overlaps(h.x, h.y + 4, h.w, h.h)) e.die(this, 0, 0);
        }
    }

    private void updateWorldTriggers() {
        if (player.dead) return;
        Rectangle pr = player.rect();
        for (Trigger t : triggers) if (!t.used && t.area.intersects(pr)) {
            t.used = true;
            if (t.kind == Trigger.Kind.ZONE) showBanner(t.text, 190); else showHint(t.text);
        }
        for (Checkpoint c : checkpoints) {
            if (c.pulse > 0) c.pulse--;
            if (!c.activated() && Math.abs(player.cx() - c.x()) < 46 && Math.abs(player.feet() - c.y()) < 70) {
                c.activate(); lastCheckpoint = c; partida.guardarCheckpoint(c.index); player.heal(40); player.grenades = Math.min(9, player.grenades + 1);
                showBanner("PUNTO DE CONTROL", 110); Sfx.play("checkpoint");
                for (int i = 0; i < 18; i++) addParticle(new Particle(Particle.Type.SPARK, c.x(), c.y() - 40, rnd.nextGaussian() * 2, -rnd.nextDouble() * 4, 30, 2, 0x70FFB0));
            }
        }
        if (exit != null && exit.reached(pr)) { state = State.VICTORY; victoryTimer = 0; Sfx.play("win"); }
    }

    // ---------------------------------------------------------------- muerte y reaparición
    public void onPlayerDeath() {
        if (state != State.PLAY) return;
        state = State.DYING; dyingTimer = 110; partida.registrarCaida(); flashRed = 20;
    }
    private void afterDeath() {
        if (player.vidas() <= 0) { state = State.GAME_OVER; return; }
        // cancelar emboscadas a medias y reiniciar el jefe
        for (Encounter en : encounters) if (en.state == 1) {
            en.state = 0; for (Platform g : en.gates) g.enabled = false;
            for (Enemy e : en.alive) enemies.remove(e);
            en.alive.clear(); for (Encounter.Spawn s : en.spawns) s.done = false;
        }
        if (bossStarted && !bossDefeated) resetBoss();
        enemies.removeIf(e -> e.fromEncounter && e.type == Enemy.Type.DRONE && !e.alive());
        projectiles.clear(); bombs.clear();
        Checkpoint c = lastCheckpoint;
        player.respawn(c.x(), c.y()); state = State.PLAY; camera.snap();
        showBanner("¡A LUCHAR!", 90);
    }
    private void resetBoss() {
        bossStarted = false; camera.unlock(); camera.zoomTo(1);
        for (Platform g : bossGates) g.enabled = false;
        if (bossLadder != null) bossLadder.sealed = false;
        enemies.removeIf(e -> e.type == Enemy.Type.DRONE && e.fromEncounter);
        boss = new Boss(arena.x + arena.width * 0.72, bossFloorY, arena.x + 30, arena.x + arena.width - 30);
    }
    public double bossFloorY;

    public boolean isGameOver() { return state == State.GAME_OVER; }
    public boolean isVictory() { return state == State.VICTORY; }
    public boolean isComplete() { return state == State.VICTORY && victoryTimer > 90; }

    // ---------------------------------------------------------------- pisos de la torre
    /** Cada piso mide 400 px (ver LevelBuilder.Y). Devuelve el numero de piso de una altura del mundo. */
    public static int piso(double y) { return (int) Math.floor((4800 - y) / 400.0 + 0.06); }
    /** Regla de justicia: los enemigos solo ven y disparan al jugador si estan en su MISMO piso. */
    public boolean mismoPiso(Actor a, Actor b) { return piso(a.cy()) == piso(b.cy()); }


}
