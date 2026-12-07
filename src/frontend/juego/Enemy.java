package frontend.juego;

import backend.Enemigo;
import backend.TipoEnemigo;
import frontend.juego.Sprites.Anim;
import frontend.juego.Sprites.Held;
import frontend.juego.Sprites.Look;

/** Enemigo con IA: patrulla, alerta, ataque, aturdimiento y derrota. Siete variantes con comportamientos propios. */
public final class Enemy extends Actor {
    /** Cada comportamiento grafico esta ligado a un tipo del backend, que define vida, dano y recompensas. */
    public enum Type {
        GRUNT(TipoEnemigo.SOLDADO), HEAVY(TipoEnemigo.PESADO), BOMBER(TipoEnemigo.BOMBARDERO), SNIPER(TipoEnemigo.FRANCOTIRADOR),
        KAMIKAZE(TipoEnemigo.KAMIKAZE), DRONE(TipoEnemigo.DRON), TURRET(TipoEnemigo.TORRETA);
        public final TipoEnemigo modelo;
        Type(TipoEnemigo m) { modelo = m; }
    }
    public enum State { PATROL, ALERT, ATTACK, HURT, DEFEATED }

    public final Type type;
    /** Fuente de verdad de la vida y del dano. El campo hp de Actor es una copia para dibujar la barra. */
    private final Enemigo modelo;
    public State state = State.PATROL;
    public double minX, maxX, patrolSpeed;
    public int cooldown, burst, burstTimer, stateTime, reaction, hurtTime, lostTime, windup, flash, pause, deadTime, throwAnim, charge, animT;
    public double lastSeenX, lastSeenY, aim, rot, vrot, aimLocal;
    public boolean fromEncounter, remove, counted;
    public double hoverX, hoverY;

    public Enemy(Type t, double cx, double feetY, double range) {
        super(0, 0, dimW(t), dimH(t), t.modelo.getHp());
        this.type = t; this.modelo = Enemigo.crear(t.modelo); this.x = cx - w / 2.0; this.y = feetY - h;
        if (t == Type.DRONE) this.y = feetY - h - 120;
        this.minX = cx - range; this.maxX = cx + range;
        this.patrolSpeed = switch (t) { case HEAVY -> 0.55; case KAMIKAZE -> 1.1; case DRONE -> 0.9; default -> 0.9; };
        this.facing = Math.random() < 0.5 ? -1 : 1;
        this.hoverX = cx; this.hoverY = this.y;
        this.cooldown = 40 + (int) (Math.random() * 60);
        this.reaction = switch (t) { case HEAVY -> 40; case KAMIKAZE -> 12; case SNIPER -> 30; default -> 24; };
    }
    public Enemy(double x, double y, double minX, double maxX, double speed, int hp) {  // compatibilidad con la base
        this(Type.GRUNT, x, y, (maxX - minX) / 2); this.minX = minX; this.maxX = maxX; this.patrolSpeed = Math.abs(speed); modelo.setMaxHp(hp); modelo.setHp(hp); this.hp = hp; this.maxHp = hp;
    }
    static int dimW(Type t) { return switch (t) { case HEAVY -> 34; case DRONE -> 38; case TURRET -> 40; default -> 24; }; }
    static int dimH(Type t) { return switch (t) { case HEAVY -> 58; case DRONE -> 24; case TURRET -> 34; case KAMIKAZE -> 46; default -> 48; }; }
    public Enemigo modelo() { return modelo; }
    /** Dano base de los disparos de este enemigo (viene del backend). */
    private int dano() { return modelo.getAtk(); }
    public Look look() { return switch (type) { case HEAVY -> Sprites.HEAVY; case BOMBER -> Sprites.BOMBER; case SNIPER -> Sprites.SNIPER; case KAMIKAZE -> Sprites.KAMIKAZE; default -> Sprites.GRUNT; }; }
    public Held held() {
        return switch (type) { case HEAVY -> Held.MINIGUN; case BOMBER -> throwAnim > 0 ? Held.BOMB : Held.NONE; case SNIPER -> Held.SNIPER; case KAMIKAZE -> Held.NONE; default -> Held.RIFLE; };
    }
    public boolean humanoid() { return type != Type.DRONE && type != Type.TURRET; }
    public boolean alive() { return state != State.DEFEATED; }
    public double sight() { return switch (type) { case SNIPER -> 900; case TURRET -> 680; case DRONE -> 620; case HEAVY -> 520; default -> 460; }; }

    // ----------------------------------------------------------------- compat
    public void updatePatrol() { }
    public void damage(int amount) { modelo.recibirDanioDirecto(amount); hp = modelo.getHp(); state = hp == 0 ? State.DEFEATED : State.HURT; }
    public double x() { return x; } public double y() { return y; } public int hp() { return hp; }
    public State state() { return state; } public void state(State v) { state = v; }
    public int attackCooldown() { return cooldown; } public void attackCooldown(int v) { cooldown = Math.max(0, v); }

    // ----------------------------------------------------------------- daño
    /** @param srcVx dirección de la bala (para el blindaje frontal del pesado); 0 si es explosión/cuerpo a cuerpo. */
    public void hurt(MundoJuego w, int dmg, double kx, double ky, double srcVx) {
        if (!alive()) return;
        if (type == Type.HEAVY && srcVx != 0 && srcVx * facing < 0) {
            dmg = Math.max(1, dmg / 3); Sfx.play("ping");
            w.addParticle(new Particle(Particle.Type.SPARK, cx() + facing * 14, cy() - 4, facing * 2, -2, 14, 2, 0xFFE890));
        }
        modelo.recibirDanioDirecto(dmg); hp = modelo.getHp(); flash = 5;
        if (!modelo.estaVivo()) { die(w, kx, ky); return; }
        if (type != Type.HEAVY && type != Type.TURRET && dmg >= 8) { state = State.HURT; hurtTime = 9; vx = kx * 0.5; }
        else if (state == State.PATROL) alertTo(w.player.cx(), w.player.cy());
        if (state != State.HURT) alertTo(w.player.cx(), w.player.cy());
        Sfx.play("hit");
    }
    public void die(MundoJuego w, double kx, double ky) {
        if (!alive()) return;
        state = State.DEFEATED; deadTime = 0; modelo.setHp(0); hp = 0;
        w.onEnemyKilled(this);
        switch (type) {
            case KAMIKAZE -> { w.explode(cx(), cy(), 95, dano(), false); remove = true; }
            case TURRET -> { w.explode(cx(), cy(), 70, 20, false); remove = true; }
            case DRONE -> { vx = kx * 0.4; vy = -2; vrot = (Math.random() - .5) * 0.4; }
            default -> { vx = Math.max(-7, Math.min(7, kx)); vy = -6 + Math.min(0, ky); vrot = (vx >= 0 ? 1 : -1) * (0.12 + Math.random() * 0.12); }
        }
    }
    void alertTo(double px, double py) {
        lastSeenX = px; lastSeenY = py;
        if (state == State.PATROL) { state = State.ALERT; stateTime = 0; facing = px >= cx() ? 1 : -1; Sfx.play("alert"); }
    }

    // ----------------------------------------------------------------- IA
    public void update(MundoJuego w) {
        animT++;
        if (flash > 0) flash--;
        if (state == State.DEFEATED) { updateDead(w); return; }
        if (cooldown > 0) cooldown--; if (burstTimer > 0) burstTimer--; if (throwAnim > 0) throwAnim--;
        Player p = w.player;
        double px = p.cx(), py = p.cy() - 4, dx = px - cx(), dy = py - cy();
        double dist = Math.hypot(dx, dy);
        boolean sees = !p.dead && dist < sight() && Math.abs(dy) < 560 && w.mismoPiso(this, p) && w.phys.los(cx(), y + 12, px, py)
                && (state != State.PATROL || Math.signum(dx) == facing || dist < 120 || type == Type.DRONE || type == Type.TURRET);
        if (type == Type.DRONE) { updateDrone(w, sees, px, py, dx, dist); return; }
        if (type == Type.TURRET) { updateTurret(w, sees, px, py, dx, dist); return; }

        if (state == State.HURT) {
            if (--hurtTime <= 0) state = State.ATTACK;
            vx *= 0.8; vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY); w.phys.move(this, false, false); return;
        }
        double move = 0;
        switch (state) {
            case PATROL -> {
                if (pause > 0) pause--;
                else {
                    move = facing * patrolSpeed;
                    if (!w.groundAhead(this, facing) || hitWall || cx() < minX && facing < 0 || cx() > maxX && facing > 0) { facing = -facing; pause = 40 + (int) (Math.random() * 50); move = 0; }
                }
                if (type == Type.SNIPER) move = 0;
                if (sees) { alertTo(px, py); w.alertAllies(this); }
            }
            case ALERT -> {
                stateTime++;
                if (stateTime < reaction) { facing = lastSeenX >= cx() ? 1 : -1; }
                else {
                    if (sees) { state = State.ATTACK; lostTime = 0; }
                    else {
                        double d = lastSeenX - cx();
                        if (Math.abs(d) > 22 && type != Type.SNIPER) { facing = d > 0 ? 1 : -1; if (w.groundAhead(this, facing)) move = facing * patrolSpeed * 1.6; }
                        if (stateTime > reaction + 260) { state = State.PATROL; pause = 30; }
                    }
                }
            }
            case ATTACK -> {
                if (sees) { lastSeenX = px; lastSeenY = py; lostTime = 0; facing = dx >= 0 ? 1 : -1; }
                else if (++lostTime > 100) { state = State.ALERT; stateTime = reaction; }
                move = attack(w, sees, px, py, dx, dy, dist);
            }
            default -> { }
        }
        if (move != 0 && !w.groundAhead(this, move > 0 ? 1 : -1) && state != State.ATTACK) move = 0;
        else if (move != 0 && !w.groundAhead(this, move > 0 ? 1 : -1) && type != Type.KAMIKAZE) move = 0;
        vx = move;
        vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY);
        w.phys.move(this, false, true);
        if (hitWall && type == Type.KAMIKAZE && grounded && state == State.ATTACK) vy = -9.5;
    }

    /** Comportamiento de combate por tipo; devuelve la velocidad horizontal deseada. */
    private double attack(MundoJuego w, boolean sees, double px, double py, double dx, double dy, double dist) {
        double move = 0; double ang = Math.atan2(py - (y + 20), px - cx());
        switch (type) {
            case GRUNT -> {
                if (dist > 320) move = facing * 1.35; else if (dist < 140) move = -facing * 1.0;
                aim = ang; aimLocal = local(ang);
                if (sees && cooldown <= 0) { burst = 3; cooldown = 80 + (int) (Math.random() * 45); }
                if (burst > 0 && burstTimer <= 0 && sees) {
                    double a = ang + (Math.random() - 0.5) * 0.12;
                    w.enemyShoot(this, a, 7.0, dano(), Projectile.Kind.ENEMY, Sprites.muzzle(look(), held(), local(a)), "enemy");
                    burst--; burstTimer = 9;
                }
            }
            case HEAVY -> {
                aim = ang; aimLocal = local(ang);
                if (dist > 280) move = facing * 0.6;
                if (sees && cooldown <= 0 && windup == 0) { windup = 42; }
                if (windup > 0) { windup--; if (windup == 0) { burst = 20; cooldown = 120; } }
                if (burst > 0 && burstTimer <= 0 && sees) {
                    double a = ang + (Math.random() - 0.5) * 0.16;
                    w.enemyShoot(this, a, 7.4, dano(), Projectile.Kind.ENEMY, Sprites.muzzle(look(), held(), local(a)), "heavy");
                    burst--; burstTimer = 4; vx = 0;
                }
                if (burst > 0) move = 0;
            }
            case BOMBER -> {
                aim = -1.0; aimLocal = -1.0;
                if (dist < 200) move = -facing * 1.5; else if (dist > 430) move = facing * 1.4;
                if (sees && cooldown <= 0) {
                    double fl = Math.max(32, Math.min(62, dist / 6.0));
                    double tx = px + w.player.vx * fl * 0.5, ty = py + 14;
                    double sx = cx() + facing * 8, sy = y + 6;
                    double[] v = Bomb.solve(sx, sy, tx, ty, fl);
                    w.throwBomb(sx, sy, v[0], v[1], 60 + (int) fl / 2, false, null);
                    throwAnim = 18; cooldown = 105 + (int) (Math.random() * 40);
                }
            }
            case SNIPER -> {
                aim = ang; aimLocal = local(ang);
                if (sees) {
                    if (cooldown <= 0) {
                        charge++;
                        if (charge >= 70) {
                            double[] m = Sprites.muzzle(look(), held(), local(ang));
                            w.enemyShoot(this, ang, 15, dano(), Projectile.Kind.SNIPER, m, "sniper");
                            charge = 0; cooldown = 120;
                        }
                    }
                } else charge = Math.max(0, charge - 2);
            }
            case KAMIKAZE -> {
                move = facing * 4.3;
                if (Math.abs(dx) < 30 && Math.abs(dy) < 44 || (charge++ > 480)) die(w, 0, 0);
            }
            default -> { }
        }
        return move;
    }
    private double local(double worldAng) {
        double a = facing == 1 ? worldAng : Math.PI - worldAng;
        while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI;
        return Math.max(-1.45, Math.min(1.45, a));
    }

    private void updateDrone(MundoJuego w, boolean sees, double px, double py, double dx, double dist) {
        double t = animT;
        if (state == State.HURT) { if (--hurtTime <= 0) state = State.ATTACK; }
        double tx, ty;
        if (state == State.PATROL) {
            tx = hoverX + Math.sin(t * 0.02) * (maxX - minX) * 0.4; ty = hoverY + Math.sin(t * 0.045) * 14;
            if (sees) { alertTo(px, py); w.alertAllies(this); }
        } else {
            if (sees) { lastSeenX = px; lastSeenY = py; lostTime = 0; state = State.ATTACK; } else if (++lostTime > 160) { state = State.PATROL; }
            tx = lastSeenX + Math.sin(t * 0.03) * 190; ty = lastSeenY - 150 + Math.sin(t * 0.06) * 24;
            if (sees && cooldown <= 0) {
                if (Math.abs(dx) < 44 && w.player.cy() > cy()) {   // bombardeo vertical
                    w.throwBomb(cx(), y + h, vx * 0.6, 0.5, 55, false, null); cooldown = 150;
                } else {
                    for (int i = 0; i < 2; i++) {
                        double a = Math.atan2(py - cy(), px - cx()) + (i - 0.5) * 0.12;
                        w.enemyShoot(this, a, 6.2, dano(), Projectile.Kind.ENEMY, new double[]{Math.cos(a) * 14 * facing * facing, 6 + Math.sin(a) * 14}, "enemy");
                    }
                    cooldown = 95;
                }
            }
        }
        vx += Math.max(-0.12, Math.min(0.12, (tx - cx()) * 0.012 - vx * 0.04)); vy += Math.max(-0.12, Math.min(0.12, (ty - cy()) * 0.012 - vy * 0.04));
        vx = Math.max(-2.6, Math.min(2.6, vx)); vy = Math.max(-2.2, Math.min(2.2, vy));
        x += vx; y += vy; x = Math.max(0, Math.min(MundoJuego.WORLD_WIDTH - w(), x));
        facing = vx >= 0 ? 1 : -1; rot = vx * 0.06;
    }
    private int w() { return w; }

    private void updateTurret(MundoJuego w, boolean sees, double px, double py, double dx, double dist) {
        double ang = Math.atan2(py - (y + 12), px - cx());
        if (sees) { state = State.ATTACK; aim = aim + angDiff(ang, aim) * 0.12; lostTime = 0;
            facing = dx >= 0 ? 1 : -1;
            if (cooldown <= 0) { burst = 4; cooldown = 110; }
            if (burst > 0 && burstTimer <= 0) {
                double a = aim + (Math.random() - .5) * 0.08;
                w.enemyShoot(this, a, 6.8, dano(), Projectile.Kind.ENEMY, new double[]{Math.cos(a) * 24 * 1, 12 + Math.sin(a) * 24}, "enemy"); burst--; burstTimer = 8;
            }
        } else { state = State.PATROL; aim += (-Math.PI / 2 + Math.sin(animT * 0.02) * 0.9 - aim) * 0.04; }
    }
    static double angDiff(double a, double b) { double d = a - b; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI; return d; }

    private void updateDead(MundoJuego w) {
        deadTime++;
        vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY);
        if (type == Type.DRONE) {
            x += vx; y += vy; rot += vrot;
            if (w.phys.overlapSolid(x, y, this.w, h) || deadTime > 120) { w.explode(cx(), cy(), 70, 28, false); remove = true; }
            return;
        }
        w.phys.move(this, false, false);
        if (grounded) { vx *= 0.82; rot += (Math.PI / 2 * (vrot >= 0 ? 1 : -1) - rot) * 0.2; } else rot += vrot;
        if (deadTime > 150) remove = true;
    }
    public Anim animForDraw() {
        if (state == State.HURT) return Anim.HURT;
        if (!grounded) return vy < 0 ? Anim.JUMP : Anim.FALL;
        if (Math.abs(vx) > 0.3) return Anim.RUN;
        return Anim.IDLE;
    }
}
