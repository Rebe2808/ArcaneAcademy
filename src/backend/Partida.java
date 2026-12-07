package backend;

/**
 * Estado completo de una partida (lo que se guarda en archivo o en la base de datos).
 * Agrega (composicion) al Jugador y lleva el progreso por la Torre.
 * Es la unica clase que conecta el modelo con el motor grafico.
 */
import java.util.HashMap;
import java.util.Map;

public class Partida implements java.io.Serializable {
    private static final long serialVersionUID = 2L;

    private final Jugador jugador = new Jugador();
    private int puntaje, bajas, caidas;
    private int checkpoint;              // indice del ultimo punto de control alcanzado
    private boolean completada;
    /** Tema 02: HashMap <clave, valor> con las bajas de cada tipo de enemigo. */
    private final Map<TipoEnemigo, Integer> bajasPorTipo = new HashMap<>();

    public Jugador getJugador() { return jugador; }
    public int getPuntaje() { return puntaje; }
    public int getBajas() { return bajas; }
    public int getCaidas() { return caidas; }
    public int getBajas(TipoEnemigo tipo) { return bajasPorTipo.containsKey(tipo) ? bajasPorTipo.get(tipo) : 0; }
    public int getCheckpoint() { return checkpoint; }
    public boolean isCompletada() { return completada; }

    /** Devuelve this para poder encadenar llamadas (Tema 03: method chaining). */
    public Partida sumarPuntos(int cantidad) { if (cantidad > 0) puntaje = Math.addExact(puntaje, cantidad); return this; }
    public void registrarCaida() { caidas++; jugador.perderVida(); }

    /** Un enemigo murio: el jugador gana experiencia y puntos. */
    public void registrarBaja(Enemigo enemigo) {
        bajas++;
        TipoEnemigo t = enemigo.getTipo();
        bajasPorTipo.put(t, bajasPorTipo.containsKey(t) ? bajasPorTipo.get(t) + 1 : 1);
        enemigo.entregarRecompensa(jugador);
        sumarPuntos(enemigo.getPuntosRecompensa());
    }

    public void guardarCheckpoint(int indice) { if (indice > checkpoint) checkpoint = indice; }
    public void completar() { completada = true; }

    /** "Game over": se vuelve al inicio de la torre. Se conserva la experiencia. */
    public void reiniciarIntento() {
        jugador.reiniciarIntento();
        puntaje = 0; bajas = 0; caidas = 0; checkpoint = 0; bajasPorTipo.clear();
    }

    @Override public String toString() {
        return "Partida{puntaje=" + puntaje + ", bajas=" + bajas + ", checkpoint=" + checkpoint + ", " + jugador + "}";
    }
}
