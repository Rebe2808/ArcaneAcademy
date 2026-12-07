package backend;

public class Jugador extends EntidadJuego {

    private static final long serialVersionUID = 1L;

    // Constantes estáticas (Tema 03.3)
    public static final int EXP_BASE_NIVEL = 100;
    public static final int VIDAS_INICIALES = 3, MAX_VIDAS = 5;

    private int nivel;
    private int exp;
    private int expParaSiguienteNivel;
    private int vidas = VIDAS_INICIALES;
    
    // Arreglo Unidimensional para registro de acciones (Tema 01)
    private String[] historialCombate;
    private int elementosIngresados; // Seguimiento de elementos en arreglo

    /** Constructor sobrecargado: jugador con el nombre por defecto (Tema 03: this(...)). */
    public Jugador() { this("Kai"); }

    public Jugador(String nombre) {
        super(nombre, 100, 20, 10, "jugador.png"); // Llamada a super(...)
        this.nivel = 1;
        this.exp = 0;
        this.expParaSiguienteNivel = EXP_BASE_NIVEL;

        this.historialCombate = new String[10];
        this.elementosIngresados = 0;
    }

    // Agregar registro controlando desbordamiento (Tema 01)
    public void registrarAccion(String accion) {
        if (elementosIngresados < historialCombate.length) {
            historialCombate[elementosIngresados] = accion;
            elementosIngresados++;
        } else {
            // Desplazamiento usando System.arraycopy (Tema 01)
            System.arraycopy(historialCombate, 1, historialCombate, 0, historialCombate.length - 1);
            historialCombate[historialCombate.length - 1] = accion;
        }
    }

    public int curar(int cantidad) {
        if (!estaVivo()) return 0;
        int antes = getHp();
        setHp(antes + Math.min(getMaxHp() - antes, Math.max(0, cantidad)));
        return getHp() - antes;
    }
    @Override public int atacar(EntidadJuego objetivo) {
        int danio = super.atacar(objetivo);
        if (danio > 0) registrarAccion("Ataque: " + danio);
        return danio;
    }
    public void ganarExperiencia(int cantidad) {
        exp += Math.max(0, cantidad);
        while (exp >= expParaSiguienteNivel) {
            exp -= expParaSiguienteNivel; nivel++;
            expParaSiguienteNivel = nivel * EXP_BASE_NIVEL;
        }
    }
    // --- Vidas: el jugador puede caer varias veces antes del "game over" ---
    public int getVidas() { return vidas; }
    public void perderVida() { if (vidas > 0) vidas--; }
    public void ganarVida() { vidas = Math.min(MAX_VIDAS, vidas + 1); }
    /** Reaparece con la salud completa (se usa tras caer en combate). */
    public void revivir() { setHp(getMaxHp()); }
    /** Reinicio completo tras un "game over": conserva inventario y experiencia. */
    public void reiniciarIntento() { vidas = VIDAS_INICIALES; setHp(getMaxHp()); }
    public int getNivel() { return nivel; }
    public int getExp() { return exp; }
    public String[] getHistorialCombate() { return java.util.Arrays.copyOf(historialCombate, elementosIngresados); }
}
