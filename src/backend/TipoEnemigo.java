package backend;

/**
 * Catalogo de enemigos de la Torre. Cada constante concentra las estadisticas de balance
 * (vida, dano y recompensas) en UN solo lugar: para hacer el juego mas facil o dificil
 * basta con cambiar estos numeros.
 */
public enum TipoEnemigo {
    //            nombre            hp  atk def exp puntos
    SOLDADO      ("Soldado",         18,  8, 0,  10,   80),
    PESADO       ("Pesado blindado", 70,  7, 4,  30,  300),
    BOMBARDERO   ("Bombardero",      16, 38, 0,  12,  120),
    FRANCOTIRADOR("Francotirador",   14, 28, 0,  20,  150),
    KAMIKAZE     ("Kamikaze",         8, 38, 0,   6,   60),
    DRON         ("Dron",            14,  9, 0,  10,  100),
    TORRETA      ("Torreta",         45,  8, 2,  15,  120),
    JEFE         ("TITAN-9",        300, 12, 5, 150, 5000);

    private final String nombre;
    private final int hp, atk, def, exp, puntos;

    TipoEnemigo(String nombre, int hp, int atk, int def, int exp, int puntos) {
        this.nombre = nombre; this.hp = hp; this.atk = atk; this.def = def;
        this.exp = exp; this.puntos = puntos;
    }
    public String getNombre() { return nombre; }
    public int getHp() { return hp; }
    public int getAtk() { return atk; }
    public int getDef() { return def; }
    public int getExp() { return exp; }
    public int getPuntos() { return puntos; }
}
