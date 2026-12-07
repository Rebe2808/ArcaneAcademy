package frontend.juego;

import java.awt.Color;

/** Armas del jugador. El fusil es infinito; las demás consumen munición. */
public enum Weapon {
    //            nombre       cd  dmg vel  disp  perd munición vida  retroc largo color
    RIFLE   ("FUSIL",         11,  9, 13.0, 0.025, 1,   -1,    70,   0.6, 17, new Color(255, 235, 140)),
    SMG     ("SUBFUSIL",       5,  6, 13.5, 0.075, 1,   90,    60,   0.4, 14, new Color(255, 210, 110)),
    SHOTGUN ("ESCOPETA",      34,  7, 12.0, 0.200, 7,   24,    24,   2.4, 20, new Color(255, 170, 90));

    public final String label;
    public final int cooldown, damage, pellets, maxAmmo, life;
    public final double speed, spread, recoil;
    public final int length;
    public final Color tracer;

    Weapon(String label, int cd, int dmg, double speed, double spread, int pellets, int maxAmmo,
           int life, double recoil, int length, Color tracer) {
        this.label = label; this.cooldown = cd; this.damage = dmg; this.speed = speed; this.spread = spread;
        this.pellets = pellets; this.maxAmmo = maxAmmo; this.life = life; this.recoil = recoil;
        this.length = length; this.tracer = tracer;
    }
    public boolean infinite() { return maxAmmo < 0; }
}
