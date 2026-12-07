package frontend.juego;

import backend.Enemigo;
import backend.TipoEnemigo;

/** TITÁN-9: mecha colosal de la azotea. Tres fases; su núcleo solo es vulnerable tras aturdirse. */
public final class Boss extends Actor {
    public enum State { DORMANT, INTRO, IDLE, BARRAGE, MORTAR, SLAM_WIND, SLAM_AIR, STUN, CHARGE_WIND, CHARGE, DYING, DEAD }
    public static final int W = 124, H = 150;
    /** Modelo del backend (TipoEnemigo.JEFE): define la vida del jefe. */
    private final Enemigo modelo = Enemigo.crear(TipoEnemigo.JEFE);

    public State state = State.DORMANT;
    public int timer, cd, flash, phase = 1, shots, lastAttack = -1, droneCd, animT, deathBlasts;
    public double arenaMin, arenaMax, cannonAng = 0, legPhase;
    public boolean exposed;

    public Boss(double cx, double feetY, double arenaMin, double arenaMax) {
        super(cx - W / 2.0, feetY - H, W, H, TipoEnemigo.JEFE.getHp());
        this.arenaMin = arenaMin; this.arenaMax = arenaMax; this.facing = -1;
    }
    public boolean active() { return state != State.DORMANT && state != State.DEAD; }
    public boolean vulnerable() { return state != State.DORMANT && state != State.DYING && state != State.DEAD && state != State.INTRO; }
    public void activate() { if (state == State.DORMANT) { state = State.INTRO; timer = 150; } }
    public double ratio() { return hp / (double) maxHp; }
    public Enemigo modelo() { return modelo; }

    /** @param kind 0 bala, 1 explosión, 2 cuerpo a cuerpo */
    public void hurt(MundoJuego w, int dmg, int kind) {
        if (!vulnerable()) return;
        double f = kind == 0 ? (exposed ? 1.7 : 0.33) : kind == 1 ? (exposed ? 1.2 : 0.8) : 0.9;
        int d = Math.max(1, (int) Math.round(dmg * f));
        modelo.recibirDanioDirecto(d); hp = modelo.getHp(); flash = kind == 0 && !exposed ? 0 : 2;
        if (kind == 0 && !exposed) { Sfx.play("ping"); }
        else Sfx.play("hit");
        if (!modelo.estaVivo()) { state = State.DYING; timer = 200; exposed = true; w.camera().shake(1); Sfx.play("roar"); w.onBossDying(); }
        else {
            int np = ratio() > 0.66 ? 1 : ratio() > 0.33 ? 2 : 3;
            if (np != phase) { phase = np; w.onBossPhase(np); }
        }
    }

    public void update(MundoJuego w) {
        animT++; if (flash > 0) flash--; if (cd > 0) cd--; if (droneCd > 0) droneCd--;
        Player p = w.player;
        double dx = p.cx() - cx();
        vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY);
        switch (state) {
            case DORMANT, DEAD -> { return; }
            case INTRO -> {
                vx = 0; timer--; w.camera().shake(0.03);
                if (timer % 25 == 0) { w.addGlow(cx(), y + 40, 180, 0xFF4020, 18); Sfx.play("roar"); }
                if (timer <= 0) { state = State.IDLE; timer = 50; w.onBossFightStart(); }
            }
            case IDLE -> {
                facing = dx >= 0 ? 1 : -1; exposed = false;
                double want = Math.abs(dx) > 260 ? 1 : Math.abs(dx) < 140 ? -0.5 : 0;
                vx = want * facing * (0.9 + phase * 0.25);
                legPhase += Math.abs(vx) * 0.08;
                if (--timer <= 0) chooseAttack(w, dx);
            }
            case BARRAGE -> {
                vx = 0; facing = dx >= 0 ? 1 : -1;
                double a = Math.atan2(p.cy() - (y + 50), p.cx() - cx());
                cannonAng += Enemy.angDiff(a, cannonAng) * 0.2;
                if (timer % (phase == 3 ? 6 : 8) == 0) {
                    int n = phase == 3 ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        double aa = cannonAng + (i - (n - 1) / 2.0) * 0.22 + (Math.random() - .5) * 0.06;
                        w.bossShot(cx() + facing * 52, y + 52, aa, 6.6);
                    }
                }
                if (--timer <= 0) { state = State.IDLE; timer = 55 - phase * 8; }
            }
            case MORTAR -> {
                vx = 0; facing = dx >= 0 ? 1 : -1;
                if (timer % 16 == 0 && shots > 0) {
                    double tx = p.cx() + (Math.random() - .5) * 160 + p.vx * 18, ty = p.feet();
                    double[] v = Bomb.solve(cx() - facing * 20, y + 8, tx, ty, 62);
                    w.throwBomb(cx() - facing * 20, y + 8, v[0], v[1], 66, false, null);
                    shots--; Sfx.play("throw");
                    w.addParticle(new Particle(Particle.Type.SMOKE, cx() - facing * 20, y + 6, 0, -1.2, 26, 5, 0x707070));
                }
                if (--timer <= 0) { state = State.IDLE; timer = 60 - phase * 8; }
            }
            case SLAM_WIND -> {
                vx = 0; facing = dx >= 0 ? 1 : -1;
                if (--timer <= 0) { state = State.SLAM_AIR; vy = -16.5; vx = Math.max(-6.5, Math.min(6.5, dx / 42)); grounded = false; Sfx.play("jump"); }
            }
            case SLAM_AIR -> {
                if (grounded && vy >= 0 && timer++ > 4) {
                    w.camera().shake(0.9); Sfx.play("boom");
                    w.shockwave(cx(), feet(), 1); w.shockwave(cx(), feet(), -1);
                    w.explode(cx(), feet() - 6, 130, 22, false);
                    state = State.STUN; timer = 150; exposed = true; vx = 0;
                }
            }
            case STUN -> {
                vx = 0; exposed = true;
                if (animT % 5 == 0) w.addParticle(new Particle(Particle.Type.SPARK, cx() + (Math.random() - .5) * 40, y + 60, (Math.random() - .5) * 3, -Math.random() * 3, 20, 2, 0x80E0FF));
                if (animT % 9 == 0) w.addParticle(new Particle(Particle.Type.SMOKE, cx() + (Math.random() - .5) * 60, y + 20, 0, -1, 40, 5, 0x606060));
                if (--timer <= 0) { exposed = false; state = State.IDLE; timer = 35; }
            }
            case CHARGE_WIND -> {
                vx = 0; facing = dx >= 0 ? 1 : -1;
                if (timer % 6 == 0) w.addParticle(new Particle(Particle.Type.SPARK, cx() - facing * 40, feet(), -facing * 2, -2, 14, 2, 0xFFA040));
                if (--timer <= 0) { state = State.CHARGE; timer = 110; }
            }
            case CHARGE -> {
                vx = facing * 7.2; legPhase += 0.5;
                if (timer % 3 == 0) w.addParticle(new Particle(Particle.Type.SMOKE, cx() - facing * 50, feet() - 4, -facing, -0.4, 22, 4, 0x909090));
                boolean wall = (facing > 0 && cx() + W / 2.0 >= arenaMax - 4) || (facing < 0 && cx() - W / 2.0 <= arenaMin + 4) || hitWall;
                if (wall || --timer <= 0) {
                    if (wall) { w.camera().shake(0.9); Sfx.play("boom"); w.explode(cx() + facing * 60, y + 70, 120, 26, false); state = State.STUN; timer = 160; exposed = true; vx = 0; }
                    else { state = State.IDLE; timer = 30; vx = 0; }
                }
            }
            case DYING -> {
                vx = 0; timer--; w.camera().shake(0.25); exposed = true;
                if (timer % 7 == 0) {
                    double bx = cx() + (Math.random() - .5) * W, by = y + Math.random() * H;
                    w.explode(bx, by, 60, 0, false); deathBlasts++; w.addGlow(bx, by, 150, 0xFFA030, 16);
                }
                if (timer <= 0) { state = State.DEAD; w.onBossDefeated(this); }
            }
        }
        // contacto
        if (!p.dead && (state == State.IDLE || state == State.CHARGE || state == State.SLAM_AIR) && p.overlaps(x + 16, y + 20, w2() - 32, h - 20)) {
            p.hurt(w, state == State.CHARGE ? 30 : 18, cx());
            p.vy = -7; p.vx = (p.cx() < cx() ? -1 : 1) * 6;
        }
        w.phys.move(this, false, false);
        // límites de la arena
        if (cx() < arenaMin + W / 2.0) x = arenaMin;
        if (cx() > arenaMax - W / 2.0) x = arenaMax - W;
    }
    private int w2() { return W; }

    private void chooseAttack(MundoJuego w, double dx) {
        // fase 1: barrage / mortero; fase 2 añade salto; fase 3 añade embestida
        int[] pool = phase == 1 ? new int[]{0, 1} : phase == 2 ? new int[]{0, 1, 2, 2} : new int[]{0, 1, 2, 3, 3};
        int pick; int guard = 0;
        do { pick = pool[(int) (Math.random() * pool.length)]; } while (pick == lastAttack && guard++ < 6);
        lastAttack = pick;
        switch (pick) {
            case 0 -> { state = State.BARRAGE; timer = 70 + phase * 10; }
            case 1 -> { state = State.MORTAR; timer = 16 * (3 + phase) + 20; shots = 3 + phase; }
            case 2 -> { state = State.SLAM_WIND; timer = 38; }
            default -> { state = State.CHARGE_WIND; timer = 46; }
        }
        if (phase >= 2 && droneCd <= 0 && w.countDrones() < 2) { w.spawnBossDrone(); droneCd = 520; }
    }
}
