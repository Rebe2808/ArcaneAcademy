package frontend.juego;

import backend.Jugador;
import frontend.juego.Sprites.Anim;
import frontend.juego.Sprites.Held;

/** El comando: movimiento fluido (coyote time, salto variable, escaleras), disparo, bombas y golpe. */
public final class Player extends Actor {
    public static final int W = 24, H = 48;
    /** Modelo del backend: la vida, las vidas y el mana viven ahi. El campo hp de Actor es solo una copia para dibujar. */
    private final Jugador modelo;
    public Weapon weapon = Weapon.RIFLE;
    public int ammo = -1, grenades = 3;
    public int invuln, fireCd, grenadeCd, meleeTimer, hurtTimer, coyote, jumpBuf, dropTimer, ladderCd, flash, deadTime, landTimer;
    public boolean climbing, dead, jumpCut;
    public Ladder ladder;
    public double aimLocal, aimWorld;
    public double animTick; public Anim anim = Anim.IDLE; public int frame;
    public boolean meleeDone; public boolean firedRecently; public int fireVisual;
    private double lastVy;

    public Player(Jugador modelo, double cx, double feetY) {
        super(cx - W / 2.0, feetY - H, W, H, modelo.getMaxHp());
        this.modelo = modelo; this.hp = modelo.getHp();
    }
    public Jugador modelo() { return modelo; }
    public int vidas() { return modelo.getVidas(); }
    /** Vuelve a copiar la vida del modelo (cambia al usar items o habilidades). */
    public void sync() { hp = modelo.getHp(); maxHp = modelo.getMaxHp(); }

    public void respawn(double cx, double feetY) {
        x = cx - W / 2.0; y = feetY - H; vx = vy = 0; modelo.revivir(); hp = modelo.getHp(); dead = false; deadTime = 0; invuln = 150;
        climbing = false; hurtTimer = 0; weapon = (weapon == Weapon.RIFLE || ammo <= 0) ? Weapon.RIFLE : weapon;
        if (weapon == Weapon.RIFLE) ammo = -1;
        grenades = Math.max(grenades, 3);
    }
    public Held held() { return switch (weapon) { case RIFLE -> Held.RIFLE; case SMG -> Held.SMG; case SHOTGUN -> Held.SHOTGUN; }; }

    public boolean hurt(MundoJuego w, int dmg, double fromX) {
        if (dead || invuln > 0 || w.godMode) return false;
        modelo.recibirDanioDirecto(dmg); hp = modelo.getHp(); invuln = 55; hurtTimer = 14; flash = 8; climbing = false;
        vx = (cx() < fromX ? -1 : 1) * 3.6; vy = -4.2;
        w.camera().shake(0.35); Sfx.play("hurt");
        for (int i = 0; i < 8; i++) w.addParticle(new Particle(Particle.Type.SPARK, cx(), cy(), (Math.random() - .5) * 5, -Math.random() * 4, 22, 2, 0xFF5030));
        if (!modelo.estaVivo()) die(w, fromX);
        return true;
    }
    public void die(MundoJuego w, double fromX) {
        dead = true; deadTime = 0; climbing = false; vx = (cx() < fromX ? -1 : 1) * 4; vy = -8; w.camera().shake(0.6); Sfx.play("hurt");
        w.onPlayerDeath();
    }
    public void heal(int n) { modelo.curar(n); hp = modelo.getHp(); }

    public void update(MundoJuego w, PlayerController in) {
        if (dead) { deadTime++; vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY); w.phys.move(this, false, false); if (grounded) vx *= 0.8; return; }
        if (invuln > 0) invuln--; if (fireCd > 0) fireCd--; if (grenadeCd > 0) grenadeCd--; if (hurtTimer > 0) hurtTimer--;
        if (ladderCd > 0) ladderCd--; if (dropTimer > 0) dropTimer--; if (flash > 0) flash--; if (fireVisual > 0) fireVisual--; if (landTimer > 0) landTimer--;
        boolean L = in.down("left"), R = in.down("right"), U = in.down("up"), D = in.down("down");
        boolean control = hurtTimer == 0;
        // SALTO: ESPACIO, W o flecha arriba. W/Arriba solo saltan si no hay una escalera que agarrar.
        boolean jumpKey = in.pressed("jump") || (!climbing && in.pressed("up") && w.findLadder(this, true, false) == null);
        boolean jumpHeld = in.down("jump") || (!climbing && in.down("up"));
        if (jumpKey) jumpBuf = 7; else if (jumpBuf > 0) jumpBuf--;
        double dir = control ? (R ? 1 : 0) - (L ? 1 : 0) : 0;

        // ---------------- apuntado
        boolean mouseFire = in.down("mouseFire");
        boolean fireHeld = in.down("fire") || mouseFire;
        double[] sh = Sprites.shoulder(Sprites.PLAYER);
        if (mouseFire || in.pressed("mouseGrenade")) {
            double ang = Math.atan2(w.mouseWy - (feet() + sh[1]), w.mouseWx - cx());
            aimWorld = ang; facing = Math.cos(ang) >= 0 ? 1 : -1;
            aimLocal = facing == 1 ? ang : Math.PI - ang; if (aimLocal > Math.PI) aimLocal -= 2 * Math.PI;
        } else {
            if (dir != 0 && !(fireHeld && false)) facing = (int) dir;
            double a = 0;
            if (in.down("aimUp")) a = -1.05;
            else if (D && fireHeld && !climbing) a = 0.95;
            aimLocal = a; aimWorld = facing == 1 ? a : Math.PI - a;
        }

        // ---------------- escaleras
        if (climbing) {
            double cxL = ladder.centerX();
            x += (cxL - w2() - x) * 0.35;
            double s = 2.7; vy = 0; vx = 0;
            if (U) vy = -s; else if (D) vy = s;
            y += vy;
            if (!U && !D && dir != 0) {   // bajarse de la escalera caminando
                double f = feet();
                if (f <= ladder.top + 14) { y = ladder.top - H; grounded = true; }
                else if (f >= ladder.bottom() - 14) { y = ladder.bottom() - H; grounded = true; }
                else vx = dir * 2.4;
                climbing = false; ladderCd = 8; facing = (int) dir; vy = 0;
            }
            else if (feet() <= ladder.top + 3) { y = ladder.top - H; climbing = false; grounded = true; ladderCd = 6; coyote = 6; }
            else if (feet() >= ladder.bottom() - 1) { y = ladder.bottom() - H; climbing = false; grounded = true; ladderCd = 6; coyote = 6; }
            if (in.pressed("jump")) { climbing = false; vy = -9.5; vx = dir * 3.6; ladderCd = 12; jumpBuf = 0; Sfx.play("jump"); }
            if (!climbing) { vy = Math.min(vy, 0); }
        } else if (ladderCd == 0 && control && (U || D) && !jumpKey) {
            Ladder l = w.findLadder(this, U, D);
            if (l != null) { climbing = true; ladder = l; vx = 0; vy = 0; coyote = 0; if (D) y += 4; }
        }

        if (!climbing) {
            // ---------------- movimiento horizontal
            double speed = 3.9, acc = grounded ? 0.75 : 0.45;
            if (control) {
                if (dir != 0) vx += Math.max(-acc, Math.min(acc, dir * speed - vx));
                else { vx *= grounded ? 0.76 : 0.97; if (Math.abs(vx) < 0.12) vx = 0; }
            }
            // ---------------- salto
            if (grounded) coyote = 6; else if (coyote > 0) coyote--;
            if (control && in.pressed("jump") && D && grounded && standingOn != null && standingOn.oneWay()) { dropTimer = 14; jumpBuf = 0; grounded = false; y += 2; }
            else if (control && jumpBuf > 0 && coyote > 0) {
                vy = -11.9; coyote = 0; jumpBuf = 0; grounded = false; jumpCut = false; Sfx.play("jump");
                for (int i = 0; i < 4; i++) w.addParticle(new Particle(Particle.Type.SMOKE, cx() + (i - 1.5) * 4, feet(), (i - 1.5) * 0.6, -0.2, 18, 2.5, 0xA09890));
            }
            if (!jumpHeld && vy < -4.5 && !jumpCut) { vy *= 0.55; jumpCut = true; }
            vy = Math.min(Physics.MAX_FALL, vy + Physics.GRAVITY);
            lastVy = vy;
            boolean wasGround = grounded;
            w.phys.move(this, dropTimer > 0, true);
            if (grounded && !wasGround && lastVy > 5) {
                landTimer = 6; Sfx.play("land");
                for (int i = 0; i < 5; i++) w.addParticle(new Particle(Particle.Type.SMOKE, cx() + (i - 2) * 5, feet(), (i - 2) * 0.7, -0.15, 20, 3, 0xA89E94));
                if (lastVy > 10) w.camera().shake(0.08);
            }
            if (hitCeiling) jumpCut = true;
        }

        // ---------------- combate
        if (control) {
            if (fireHeld && fireCd <= 0) w.playerShoot(this);
            if ((in.pressed("grenade") || in.pressed("mouseGrenade")) && grenades > 0 && grenadeCd <= 0) w.throwPlayerBomb(this, in.pressed("mouseGrenade"));
            if (in.pressed("melee") && meleeTimer <= 0) { meleeTimer = 18; meleeDone = false; Sfx.play("melee"); }
        }
        if (meleeTimer > 0) {
            meleeTimer--;
            if (!meleeDone && meleeTimer <= 11) { meleeDone = true; w.playerMelee(this); }
        }
        updateAnim(dir);
    }

    private double w2() { return W / 2.0; }

    private void updateAnim(double dir) {
        if (hurtTimer > 0) { anim = Anim.HURT; frame = 0; return; }
        if (meleeTimer > 0) { anim = Anim.MELEE; frame = meleeTimer > 13 ? 0 : meleeTimer > 6 ? 1 : 2; if (frame == 2) frame = 2; return; }
        if (climbing) { anim = Anim.CLIMB; if (Math.abs(vy) > 0.1) animTick += 0.14; frame = (int) animTick % 4; return; }
        if (!grounded) { anim = vy < 0 ? Anim.JUMP : Anim.FALL; frame = 0; return; }
        if (Math.abs(vx) > 0.5) { anim = Anim.RUN; animTick += Math.abs(vx) * 0.062; frame = (int) animTick & 7; }
        else { anim = Anim.IDLE; animTick += 0.025; frame = ((int) animTick) & 1; }
    }
}
