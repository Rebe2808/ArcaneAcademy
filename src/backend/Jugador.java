package backend;

// HERENCIA: Jugador "es una" EntidadJuego. Hereda nombre, hp, atk, def, sprite
// y los métodos de combate. Solo agrega lo propio del jugador.
public class Jugador extends EntidadJuego {

    private static final long serialVersionUID = 1L;

    // MIEMBROS ESTÁTICOS: constantes compartidas por toda la clase (Tema 03.3).
    public static final int EXP_BASE_NIVEL = 100;
    public static final int VIDAS_INICIALES = 3, MAX_VIDAS = 5;

    // ENCAPSULAMIENTO: atributos privados, se acceden por métodos públicos.
    private int nivel;
    private int exp;
    private int expParaSiguienteNivel;
    private int vidas = VIDAS_INICIALES;

    // ARREGLO UNIDIMENSIONAL (Tema 01): guarda las últimas 10 acciones.
    private String[] historialCombate;
    private int elementosIngresados; // cuántas posiciones están ocupadas

    // CONSTRUCTOR + super(...): llama al constructor de la clase padre
    // con los valores iniciales del jugador (hp, atk, def, sprite).
    public Jugador(String nombre) {
        super(nombre, 100, 20, 10, "jugador.png");
        this.nivel = 1;
        this.exp = 0;
        this.expParaSiguienteNivel = EXP_BASE_NIVEL;

        this.historialCombate = new String[10];
        this.elementosIngresados = 0;
    }

    // ARREGLOS (Tema 01): si hay espacio agrega al final; si está lleno,
    // desplaza todo una posición con System.arraycopy y agrega al final.
    public void registrarAccion(String accion) {
        if (elementosIngresados < historialCombate.length) {
            historialCombate[elementosIngresados] = accion;
            elementosIngresados++;
        } else {
            System.arraycopy(historialCombate, 1, historialCombate, 0, historialCombate.length - 1);
            historialCombate[historialCombate.length - 1] = accion;
        }
    }

    // Usa getters/setters heredados (getHp, setHp, getMaxHp) porque
    // los atributos del padre son private.
    public int curar(int cantidad) {
        if (!estaVivo()) return 0;
        int antes = getHp();
        setHp(antes + Math.min(getMaxHp() - antes, Math.max(0, cantidad)));
        return getHp() - antes;
    }

    // POLIMORFISMO / SOBRESCRITURA (@Override): redefine atacar() del padre.
    // super.atacar(...) reutiliza la lógica original y aquí solo se
    // agrega el registro en el historial.
    @Override public int atacar(EntidadJuego objetivo) {
        int danio = super.atacar(objetivo);
        if (danio > 0) registrarAccion("Ataque: " + danio);
        return danio;
    }

    // Suma experiencia y sube de nivel mientras alcance la exp requerida.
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

    // GETTERS (ENCAPSULAMIENTO): solo lectura, no hay setters de nivel ni exp.
    public int getNivel() { return nivel; }
    public int getExp() { return exp; }

    // Devuelve una COPIA del arreglo (solo las posiciones usadas),
    // así nadie puede modificar el historial interno desde afuera.
    public String[] getHistorialCombate() { return java.util.Arrays.copyOf(historialCombate, elementosIngresados); }
}
