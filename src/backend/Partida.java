package backend;

// COMPOSICIÓN: Partida "tiene un" Jugador (relación "tiene-un", no "es-un").
// El Jugador vive y muere con la Partida: se crea dentro de ella.
// Es la clase que guarda todo el progreso y conecta el modelo con el motor gráfico.
// INTERFAZ: Serializable permite guardar la partida en archivo o base de datos.
public class Partida implements java.io.Serializable {

    // Se subió a 2L porque la estructura de la clase cambió respecto a una versión anterior.
    private static final long serialVersionUID = 2L;

    // COMPOSICIÓN: el jugador se crea aquí mismo con new.
    // "final" = la referencia nunca cambia (siempre es el mismo Jugador),
    // aunque los datos internos del jugador sí se pueden modificar.
    private final Jugador jugador = new Jugador("Kai");

    // ENCAPSULAMIENTO: atributos privados con progreso de la partida.
    private int puntaje, bajas, caidas;
    private int checkpoint;              // índice del último punto de control alcanzado
    private boolean completada;

    // GETTERS (ENCAPSULAMIENTO): solo lectura. No hay setters: el estado
    // solo cambia mediante los métodos de abajo, que tienen sus reglas.
    public Jugador getJugador() { return jugador; }
    public int getPuntaje() { return puntaje; }
    public int getBajas() { return bajas; }
    public int getCaidas() { return caidas; }
    public int getCheckpoint() { return checkpoint; }
    public boolean isCompletada() { return completada; }

    // Solo suma si la cantidad es positiva. Math.addExact lanza una excepción
    // (ArithmeticException) si el int se desborda, en lugar de dar un valor erróneo.
    public void sumarPuntos(int cantidad) { if (cantidad > 0) puntaje = Math.addExact(puntaje, cantidad); }

    // DELEGACIÓN: Partida le pide al Jugador que pierda la vida (jugador.perderVida()).
    public void registrarCaida() { caidas++; jugador.perderVida(); }

    // COLABORACIÓN ENTRE OBJETOS: Partida coordina a Enemigo y Jugador.
    // El enemigo entrega su recompensa al jugador y se suman los puntos.
    // Un enemigo recibe al Jugador como parámetro (asociación).
    public void registrarBaja(Enemigo enemigo) {
        bajas++;
        enemigo.entregarRecompensa(jugador);
        sumarPuntos(enemigo.getPuntosRecompensa());
    }

    // Solo avanza el checkpoint, nunca retrocede.
    public void guardarCheckpoint(int indice) { if (indice > checkpoint) checkpoint = indice; }
    public void completar() { completada = true; }

    // "Game over": reinicia el progreso de la partida y delega el reinicio
    // del jugador a su propio método. La experiencia se conserva.
    public void reiniciarIntento() {
        jugador.reiniciarIntento();
        puntaje = 0; bajas = 0; caidas = 0; checkpoint = 0;
    }
}
