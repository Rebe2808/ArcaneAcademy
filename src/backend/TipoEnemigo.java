package backend;
// ENUM (tipo enumerado): conjunto fijo de constantes. Aquí cada constante es un
// tipo de enemigo y lleva sus propios datos (nombre, hp, atk, def, exp, puntos).
// Concentra el balance del juego en un solo lugar: para hacerlo más fácil o
// difícil solo se cambian los números de abajo.
public enum TipoEnemigo {

    // CONSTANTES DEL ENUM: cada una es un OBJETO único de TipoEnemigo.
    // Los valores entre paréntesis se pasan al constructor de más abajo.
    //            nombre            hp  atk def exp puntos
    SOLDADO      ("Soldado",         18,  8, 0,  10,   80),
    PESADO       ("Pesado blindado", 70,  7, 4,  30,  300),
    BOMBARDERO   ("Bombardero",      16, 38, 0,  12,  120),
    FRANCOTIRADOR("Francotirador",   14, 28, 0,  20,  150),
    KAMIKAZE     ("Kamikaze",         8, 38, 0,   6,   60),
    DRON         ("Dron",            14,  9, 0,  10,  100),
    TORRETA      ("Torreta",         45,  8, 2,  15,  120),
    JEFE         ("TITAN-9",        300, 12, 5, 150, 5000),

    // Enemigos de ArcaneAcademy.
    //                      nombre               hp  atk def exp puntos
    BUG_MORADO             ("Bug Morado",        100, 14, 2, 30, 250),
    LIBRO_ENCANTADO         ("Libro Encantado",    35, 13, 1, 15, 100),
    MURCIELAGO_TINTA        ("Murcielago de Tinta", 25, 12, 0, 10,  80),
    GOLEM_PAPEL            ("Golem de Papel",     65, 18, 4, 25, 180),
    GUARDIAN_BIBLIOTECA     ("Guardian Biblioteca",180, 20, 5, 80, 800);
    // ENCAPSULAMIENTO + final: atributos privados e inmutables
    // (se asignan una vez en el constructor y no cambian).
    private final String nombre;
    private final int hp, atk, def, exp, puntos;

    // CONSTRUCTOR DEL ENUM: siempre es privado de forma implícita.
    // No se puede hacer "new TipoEnemigo(...)"; Java crea las constantes
    // de arriba automáticamente al cargar el enum.
    TipoEnemigo(String nombre, int hp, int atk, int def, int exp, int puntos) {
        this.nombre = nombre; this.hp = hp; this.atk = atk; this.def = def;
        this.exp = exp; this.puntos = puntos;
    }

    // GETTERS: solo lectura, no hay setters porque el balance no debe cambiar en ejecución.
    public String getNombre() { return nombre; }
    public int getHp() { return hp; }
    public int getAtk() { return atk; }
    public int getDef() { return def; }
    public int getExp() { return exp; }
    public int getPuntos() { return puntos; }
}
