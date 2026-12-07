package backend;

/**
 * Modelo de un enemigo (herencia: Enemigo ES UNA EntidadJuego). No sabe nada de Swing:
 * el motor grafico (frontend.juego.Enemy) lo usa como fuente de verdad de la vida y del dano.
 */
public class Enemigo extends EntidadJuego {
    private static final long serialVersionUID = 1L;
    private final TipoEnemigo tipo;
    private boolean recompensaEntregada;

    public Enemigo(TipoEnemigo tipo) {
        super(tipo.getNombre(), tipo.getHp(), tipo.getAtk(), tipo.getDef(), "procedural");
        this.tipo = tipo;
    }

    /** Metodo fabrica: la unica forma recomendada de crear enemigos. */
    public static Enemigo crear(TipoEnemigo tipo) { return new Enemigo(tipo); }

    /** El jugador recibe la experiencia una sola vez, cuando el enemigo muere. */
    public boolean entregarRecompensa(Jugador jugador) {
        if (estaVivo() || recompensaEntregada) return false;
        recompensaEntregada = true;
        jugador.ganarExperiencia(tipo.getExp());
        return true;
    }

    public TipoEnemigo getTipo() { return tipo; }
    public int getPuntosRecompensa() { return tipo.getPuntos(); }
    public boolean isEsJefeFinal() { return tipo == TipoEnemigo.JEFE; }
}
