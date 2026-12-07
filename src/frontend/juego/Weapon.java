package frontend.juego;

import java.awt.Color;

// ENUM (tipo enumerado): conjunto fijo de constantes. Cada constante es un arma
// (RIFLE, SMG, SHOTGUN) y lleva sus propios datos de balance.
// Igual que TipoEnemigo en el backend: todo el balance de las armas queda en un solo lugar.
public enum Weapon {

    // CONSTANTES DEL ENUM: cada una es un OBJETO único de Weapon.
    // Los valores entre paréntesis se pasan al constructor de más abajo.
    // new Color(r, g, b): CREACIÓN DE OBJETOS dentro de la constante (color de la estela).
    //            nombre       cd  dmg vel  disp  perd munición vida  retroc largo color
    RIFLE   ("FUSIL",         11,  9, 13.0, 0.025, 1,   -1,    70,   0.6, 17, new Color(255, 235, 140)),
    SMG     ("SUBFUSIL",       5,  6, 13.5, 0.075, 1,   90,    60,   0.4, 14, new Color(255, 210, 110)),
    SHOTGUN ("ESCOPETA",      34,  7, 12.0, 0.200, 7,   24,    24,   2.4, 20, new Color(255, 170, 90));  // ; obligatorio al terminar las constantes

    // ATRIBUTOS PÚBLICOS + final: aquí NO se usa encapsulamiento con getters.
    // Como son "final" (inmutables), es seguro dejarlos públicos: nadie puede
    // modificarlos, solo leerlos (Weapon.SMG.damage).
    public final String label;
    public final int cooldown, damage, pellets, maxAmmo, life;   // cooldown = frames entre disparos, pellets = balas por disparo
    public final double speed, spread, recoil;                   // spread = dispersión, recoil = retroceso
    public final int length;
    public final Color tracer;

    // CONSTRUCTOR DEL ENUM: siempre es privado de forma implícita.
    // No se puede hacer "new Weapon(...)"; Java crea las 3 constantes al cargar el enum.
    // "this." distingue el atributo del parámetro (cd -> cooldown, dmg -> damage).
    Weapon(String label, int cd, int dmg, double speed, double spread, int pellets, int maxAmmo,
           int life, double recoil, int length, Color tracer) {
        this.label = label; this.cooldown = cd; this.damage = dmg; this.speed = speed; this.spread = spread;
        this.pellets = pellets; this.maxAmmo = maxAmmo; this.life = life; this.recoil = recoil;
        this.length = length; this.tracer = tracer;
    }

    // Método de consulta: el fusil tiene maxAmmo = -1, que significa munición infinita.
    public boolean infinite() { return maxAmmo < 0; }
}
