package backend;

// HERENCIA: Enemigo "es una" EntidadJuego. Hereda nombre, hp, atk, def, sprite
// y los métodos de combate (atacar, recibirDanio, estaVivo...).
// Solo agrega lo propio del enemigo: su tipo y la recompensa.
// No sabe nada de Swing: es solo el modelo (separación de lógica y gráficos).
public class Enemigo extends EntidadJuego {
    private static final long serialVersionUID = 1L;

    // ENCAPSULAMIENTO: atributos privados.
    // "final" en tipo: se asigna una sola vez en el constructor y nunca cambia.
    private final TipoEnemigo tipo;
    private boolean recompensaEntregada; // evita dar la experiencia dos veces

    // CONSTRUCTOR + super(...): toma los stats desde el TipoEnemigo (un enum)
    // y se los pasa al constructor de la clase padre.
    public Enemigo(TipoEnemigo tipo) {
        super(tipo.getNombre(), tipo.getHp(), tipo.getAtk(), tipo.getDef(), "procedural");
        this.tipo = tipo;
    }

    // MÉTODO ESTÁTICO FÁBRICA (Factory Method): pertenece a la clase, no a un objeto.
    // Se usa así: Enemigo.crear(TipoEnemigo.JEFE) sin hacer new directamente.
    public static Enemigo crear(TipoEnemigo tipo) { return new Enemigo(tipo); }

    // ASOCIACIÓN / COLABORACIÓN entre objetos: Enemigo recibe un Jugador
    // y le llama ganarExperiencia(). Solo entrega la recompensa si ya murió
    // y si no se había entregado antes (devuelve true solo la primera vez).
    public boolean entregarRecompensa(Jugador jugador) {
        if (estaVivo() || recompensaEntregada) return false;
        recompensaEntregada = true;
        jugador.ganarExperiencia(tipo.getExp());
        return true;
    }

    // GETTERS (ENCAPSULAMIENTO): solo lectura.
    public TipoEnemigo getTipo() { return tipo; }
    public int getPuntosRecompensa() { return tipo.getPuntos(); }

    // Compara con == porque TipoEnemigo es un enum (cada constante es única).
    public boolean isEsJefeFinal() { return tipo == TipoEnemigo.JEFE; }
}
